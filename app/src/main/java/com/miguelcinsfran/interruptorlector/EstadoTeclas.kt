package com.miguelcinsfran.interruptorlector

import android.os.Handler

class EstadoTeclas(
    private val manejador: Handler,
    private val freno: Freno,
    private val tareas: List<Runnable>,
) {
    var foto: Map<Int, Int>? = null
    var inicio = 0L
    var formado = false
    var cumplido = false
    var reposicionPendiente = false
    var restaurarAlFallar = false
    var finalizado = false

    fun limpiarTemporizadores() {
        tareas.forEach(manejador::removeCallbacks)
    }

    fun limpiarTodo() {
        limpiarTemporizadores()
        freno.cerrar()
        foto = null
        formado = false
        cumplido = false
        reposicionPendiente = false
        restaurarAlFallar = false
        finalizado = true
    }
}
