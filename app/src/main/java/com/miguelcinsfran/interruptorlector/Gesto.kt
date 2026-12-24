package com.miguelcinsfran.interruptorlector

class Gesto {
    companion object {
        const val VOLUMEN_ARRIBA = 24
        const val VOLUMEN_ABAJO = 25
        const val LIMITE_MS = 800L
    }

    private var arribaAbajo = false
    private var abajoAbajo = false
    private var inicioAmbas: Long? = null
    private var toques = 0
    private var ultimoSoltado = 0L
    private var hayUltimoSoltado = false

    fun evento(codigo: Int, abajo: Boolean, tiempo: Long, repeticion: Boolean = false): Boolean {
        if (repeticion || (codigo != VOLUMEN_ARRIBA && codigo != VOLUMEN_ABAJO)) return false
        return if (abajo) alBajar(codigo, tiempo) else alSoltar(codigo, tiempo)
    }

    fun reiniciar() {
        arribaAbajo = false
        abajoAbajo = false
        inicioAmbas = null
        toques = 0
        hayUltimoSoltado = false
    }

    private fun alBajar(codigo: Int, tiempo: Long): Boolean {
        if (hayUltimoSoltado && tiempo - ultimoSoltado > LIMITE_MS) reiniciar()
        if (codigo == VOLUMEN_ARRIBA) {
            if (arribaAbajo) return false
            arribaAbajo = true
        } else {
            if (abajoAbajo) return false
            abajoAbajo = true
        }
        if (arribaAbajo && abajoAbajo) inicioAmbas = tiempo
        return false
    }

    private fun alSoltar(codigo: Int, tiempo: Long): Boolean {
        if (codigo == VOLUMEN_ARRIBA) {
            if (!arribaAbajo) return false
            arribaAbajo = false
        } else {
            if (!abajoAbajo) return false
            abajoAbajo = false
        }
        if (arribaAbajo || abajoAbajo) return false
        val inicio = inicioAmbas ?: run {
            reiniciar()
            return false
        }
        if (tiempo - inicio > LIMITE_MS) {
            reiniciar()
            return false
        }
        toques++
        ultimoSoltado = tiempo
        hayUltimoSoltado = true
        inicioAmbas = null
        if (toques == 3) {
            reiniciar()
            return true
        }
        return false
    }
}
