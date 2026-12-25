package com.miguelcinsfran.interruptorlector

import android.os.Handler
import android.os.Looper

class Revividor(
    private val lectores: Lectores,
    private val alSilenciar: (Boolean) -> Unit,
    private val alFallar: () -> Unit,
) {
    private val manejador = Handler(Looper.getMainLooper())
    private var yaIntentado = false

    fun estado(): Boolean = yaIntentado

    fun restaurarEstado(guardado: Boolean) {
        yaIntentado = guardado
    }

    fun programar() {
        manejador.postDelayed({ comprobar() }, 1000L)
    }

    fun cancelar() {
        manejador.removeCallbacksAndMessages(null)
    }

    private fun comprobar() {
        val previo = yaIntentado
        if (previo) return
        yaIntentado = true
        val decision = RevivirServicio.decidir(
            lectores.listaActual(),
            lectores.atajoActual(),
            lectores.componentePropio(),
            ServicioTeclas.conectado,
            previo,
        )
        if (!decision.intentar) return
        alSilenciar(true)
        lectores.revivirServicio(decision) { ok ->
            alSilenciar(false)
            if (!ok) alFallar()
        }
    }
}
