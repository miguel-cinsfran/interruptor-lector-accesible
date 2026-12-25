package com.miguelcinsfran.interruptorlector

class RegistroCargas {
    private val listas = mutableSetOf<Int>()

    fun <T> cargada(pool: T, muestra: Int, estado: Int): Boolean {
        if (estado != 0) return false
        listas.add(muestra)
        return true
    }

    fun estaLista(muestra: Int): Boolean = muestra in listas
    fun limpiar() {
        listas.clear()
    }
}
