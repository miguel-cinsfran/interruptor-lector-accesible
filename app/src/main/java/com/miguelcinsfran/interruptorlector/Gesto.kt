package com.miguelcinsfran.interruptorlector

object Teclas {
    const val VOLUMEN_ARRIBA = 24
    const val VOLUMEN_ABAJO = 25
    const val LIMITE_SEGUNDA_MS = 300L
    const val DURACION_MS = 1000L
}

object DecisionFin {
    const val SILENCIO_MS = 400L
    fun finPorSilencio(cumplido: Boolean, desdeUltimaRepeticionMs: Long): Boolean =
        cumplido && desdeUltimaRepeticionMs >= SILENCIO_MS
}

object DecisionEstado {
    fun fotoAlEmpezar(
        reiniciado: Boolean, pendiente: Boolean,
        anterior: Map<Int, Int>?, nueva: Map<Int, Int>,
    ): Map<Int, Int> = when {
        reiniciado -> nueva
        pendiente && !anterior.isNullOrEmpty() -> anterior
        else -> nueva
    }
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
    private var primera: Int? = null
    private var segunda: Int? = null
    private var tiempoPrimera = 0L
    private var formado = false
    private var segundaConsumida = false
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
        if (primera != null && tiempo - tiempoPrimera > Volumen.TOPE_MS) {
            reiniciar()
            return if (abajo) alBajar(codigo, tiempo).copy(reiniciado = true)
            else RespuestaTecla(reiniciado = true)
        }
        return if (abajo) alBajar(codigo, tiempo) else alSoltar(codigo)
    }

    fun cumplir(): Boolean {
        if (!formado || cumplido || cancelado || abajadas.size != 2) return false
        cumplido = true
        return true
    }

    fun reiniciar() {
        abajadas.clear()
        primera = null
        segunda = null
        tiempoPrimera = 0L
        formado = false
        segundaConsumida = false
        cumplido = false
        cancelado = false
    }

    private fun alBajar(codigo: Int, tiempo: Long): RespuestaTecla {
        if (cumplido) {
            reiniciar()
            abajadas.add(codigo)
            primera = codigo
            tiempoPrimera = tiempo
            return RespuestaTecla(inicio = true, reiniciado = true)
        }
        if (codigo in abajadas) {
            reiniciar()
            abajadas.add(codigo)
            primera = codigo
            tiempoPrimera = tiempo
            return RespuestaTecla(inicio = true, reiniciado = true)
        }
        if (cancelado && abajadas.isNotEmpty()) return RespuestaTecla()
        if (abajadas.isEmpty()) {
            reiniciar()
            abajadas.add(codigo)
            primera = codigo
            tiempoPrimera = tiempo
            return RespuestaTecla(inicio = true)
        }
        val actual = primera ?: return RespuestaTecla()
        abajadas.add(codigo)
        if (codigo == actual || formado || tiempo - tiempoPrimera > Teclas.LIMITE_SEGUNDA_MS) {
            return RespuestaTecla()
        }
        segunda = codigo
        formado = true
        segundaConsumida = true
        val limite = tiempo + Teclas.DURACION_MS
        return RespuestaTecla(consumir = true, formado = true, cumplirEn = limite)
    }

    private fun alSoltar(codigo: Int): RespuestaTecla {
        if (codigo !in abajadas) return RespuestaTecla()
        abajadas.remove(codigo)
        val consumir = segundaConsumida && codigo == segunda
        val cancelar = formado && !cumplido && !cancelado
        if (cancelar) {
            cancelado = true
            formado = false
        }
        val sueltoTodo = abajadas.isEmpty()
        if (sueltoTodo) reiniciar()
        return RespuestaTecla(consumir = consumir, cancelar = cancelar, sueltoTodo = sueltoTodo)
    }
}
