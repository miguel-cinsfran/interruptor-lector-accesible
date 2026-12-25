package com.miguelcinsfran.interruptorlector

object Teclas {
    const val VOLUMEN_ARRIBA = 24
    const val VOLUMEN_ABAJO = 25
    // Android pide un segundo; hay apretones reales, hechos a propósito, que duran menos de 900 ms.
    const val DURACION_MS = 600L
}

object DecisionFin {
    const val SILENCIO_MS = 400L
    fun finPorSilencio(cumplido: Boolean, desdeUltimaRepeticionMs: Long): Boolean =
        cumplido && desdeUltimaRepeticionMs >= SILENCIO_MS
}

data class RespuestaTecla(
    val consumir: Boolean = false,
    val inicio: Boolean = false,
    val formado: Boolean = false,
    val cumplirEn: Long? = null,
    val cancelar: Boolean = false,
    val sueltoTodo: Boolean = false,
    val reiniciado: Boolean = false,
)

class Gesto {
    private val abajadas = mutableSetOf<Int>()
    private val consumidas = mutableSetOf<Int>()
    private var tiempoPrimera = 0L
    private var formado = false
    private var cumplido = false
    private var cancelado = false

    fun evento(
        codigo: Int,
        abajo: Boolean,
        tiempo: Long,
        repeticion: Boolean = false,
    ): RespuestaTecla {
        if (repeticion || (codigo != Teclas.VOLUMEN_ARRIBA && codigo != Teclas.VOLUMEN_ABAJO)) {
            return RespuestaTecla()
        }
        if (abajadas.isNotEmpty() && tiempo - tiempoPrimera > Volumen.TOPE_MS) {
            reiniciar()
            return if (abajo) alBajar(codigo, tiempo).copy(reiniciado = true)
            else RespuestaTecla(reiniciado = true)
        }
        return if (abajo) alBajar(codigo, tiempo) else alSoltar(codigo)
    }

    fun cumplir(): Boolean {
        if (!formado || cumplido || abajadas.size != 2) return false
        cumplido = true
        return true
    }

    fun reiniciar() {
        abajadas.clear()
        consumidas.clear()
        tiempoPrimera = 0L
        formado = false
        cumplido = false
        cancelado = false
    }

    private fun alBajar(codigo: Int, tiempo: Long): RespuestaTecla {
        val reiniciado = cumplido || codigo in abajadas
        if (reiniciado) reiniciar()
        val esPrimera = abajadas.isEmpty()
        abajadas.add(codigo)
        if (esPrimera) {
            tiempoPrimera = tiempo
            return RespuestaTecla(inicio = true, reiniciado = reiniciado)
        }
        // La segunda vale aunque llegue tarde, y también si una se resbaló y vuelve.
        val retomado = cancelado
        cancelado = false
        formado = true
        consumidas.add(codigo)
        return RespuestaTecla(
            consumir = true, inicio = retomado, formado = true,
            cumplirEn = tiempo + Teclas.DURACION_MS,
        )
    }

    private fun alSoltar(codigo: Int): RespuestaTecla {
        if (!abajadas.remove(codigo)) return RespuestaTecla()
        val consumir = consumidas.remove(codigo)
        val cancelar = formado && !cumplido
        if (cancelar) {
            cancelado = true
            formado = false
        }
        val sueltoTodo = abajadas.isEmpty()
        if (sueltoTodo) reiniciar()
        return RespuestaTecla(consumir = consumir, cancelar = cancelar, sueltoTodo = sueltoTodo)
    }
}
