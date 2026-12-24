package com.miguelcinsfran.interruptorlector

object Volumen {
    const val INTERVALO_MS = 100L
    const val COLA_MS = 150L
    const val TOPE_MS = 10_000L
    val STREAMS: IntArray = intArrayOf(3, 2, 5, 4, 0, 6)

    fun cambiaron(antes: Map<Int, Int>, ahora: Map<Int, Int>): List<Int> =
        STREAMS.filter { antes[it] != ahora[it] }

    fun valoresAReponer(antes: Map<Int, Int>, ahora: Map<Int, Int>): Map<Int, Int> =
        cambiaron(antes, ahora).associateWith { antes.getValue(it) }
}
