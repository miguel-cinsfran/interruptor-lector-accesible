package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EleccionLectorTest {
    private val primero = Lector("paq.a/.ServicioA", "Lector A")
    private val segundo = Lector("paq.b/paq.b.ServicioB", "Lector B")
    private val propio = Lector(
        "com.miguelcinsfran.interruptorlector/.ServicioTeclas", "Interruptor de lector"
    )

    @Test
    fun eligeElQueEstaEncendidoAntesQueElUltimoVisto() {
        val elegido = EleccionLector.elegir(
            listOf(primero, segundo), listOf(segundo.componente), primero.componente
        )
        assertEquals(segundo, elegido)
    }

    @Test
    fun eligeElUltimoVistoEncendidoSiSigueInstalado() {
        val elegido = EleccionLector.elegir(
            listOf(primero, segundo), emptyList(), segundo.componente
        )
        assertEquals(segundo, elegido)
    }

    @Test
    fun comparaElUltimoVistoComoComponente() {
        val corto = "paq.b/.ServicioB"
        val elegido = EleccionLector.elegir(listOf(primero, segundo), emptyList(), corto)
        assertEquals(segundo, elegido)
    }

    @Test
    fun siElUltimoVistoNoSigueInstaladoEligeElPrimero() {
        val elegido = EleccionLector.elegir(
            listOf(primero, segundo), emptyList(), "paq.otro/.Servicio"
        )
        assertEquals(primero, elegido)
    }

    @Test
    fun sinLectoresInstaladosDevuelveNull() {
        assertNull(EleccionLector.elegir(emptyList(), emptyList(), "paq.a/.ServicioA"))
    }

    @Test
    fun descartaLosServiciosDeEstaApp() {
        val elegido = EleccionLector.elegir(
            listOf(propio, primero), listOf(propio.componente), propio.componente
        )
        assertEquals(primero, elegido)
    }
}
