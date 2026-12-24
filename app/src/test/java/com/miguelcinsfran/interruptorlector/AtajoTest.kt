package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AtajoTest {
    private val propio =
        "com.miguelcinsfran.interruptorlector/com.miguelcinsfran.interruptorlector.ServicioTeclas"
    private val uno = "com.otro/.ServicioA"
    private val varios = "$uno:com.mas/.ServicioB"

    @Test
    fun atajoNuloSeGuardaYSeVacia() {
        assertTrue(AtajoAndroid.estaVacio(null))
        val decision = AtajoAndroid.activar(propio, null, null, propio)
        assertNull(decision.guardado)
        assertTrue(decision.guardarNuevo)
        assertEquals("", decision.atajoFinal)
        assertNull(AtajoAndroid.reponer("", null))
    }

    @Test
    fun atajoVacioValueComoNinguno() {
        assertTrue(AtajoAndroid.estaVacio(""))
        val decision = AtajoAndroid.activar(propio, "", null, propio)
        assertNull(decision.guardado)
        assertEquals("", decision.atajoFinal)
    }

    @Test
    fun atajoConUnoSeGuardaEnteroYSeRepone() {
        assertFalse(AtajoAndroid.estaVacio(uno))
        val decision = AtajoAndroid.activar("$propio:$uno", uno, null, propio)
        assertEquals(uno, decision.guardado)
        assertEquals("$propio:$uno", decision.lista)
        assertTrue(decision.accesibilidadActiva)
        assertEquals(uno, AtajoAndroid.reponer("", decision.guardado))
    }

    @Test
    fun atajoConVariosSeGuardaYSeReponeIgual() {
        val decision = AtajoAndroid.activar("$propio:$varios", varios, null, propio)
        assertEquals(varios, decision.guardado)
        assertEquals(varios, AtajoAndroid.reponer("", decision.guardado))
    }

    @Test
    fun activarConservaLosDemasServiciosYOrden() {
        val actual = "com.pre/.A:$propio:com.post/.B"
        val decision = AtajoAndroid.activar(actual, uno, null, propio)
        assertEquals(actual, decision.lista)
    }

    @Test
    fun desactivarReponeElGuardadoYQuitaSoloElPropio() {
        val lista = AtajoAndroid.activar("$propio:$uno", uno, null, propio).lista
        val quedo = ListaServicios.quitar(lista, propio)
        assertEquals(uno, quedo.lista)
        assertEquals(uno, AtajoAndroid.reponer("", uno))
    }

    @Test
    fun siElUsuarioConfiguroOtroAtajoMandaElSuyo() {
        assertEquals("com.usuario/.Nuevo", AtajoAndroid.reponer("com.usuario/.Nuevo", uno))
    }

    @Test
    fun nuncaSePisaLoGuardadoConVacio() {
        val decision = AtajoAndroid.activar(propio, "", uno, propio)
        assertFalse(decision.guardarNuevo)
        assertEquals(uno, decision.guardado)
        assertEquals(uno, AtajoAndroid.reponer(decision.atajoFinal, decision.guardado))
    }

    @Test
    fun falloAlVaciarDejaTodoComoEstaba() {
        val listaOriginal = "$propio:$uno"
        val atajoOriginal = varios
        val decision = AtajoAndroid.activar(listaOriginal, atajoOriginal, null, propio)
        assertEquals(atajoOriginal, AtajoAndroid.reponer(decision.atajoFinal, decision.atajoOriginal))
        assertEquals(listaOriginal, ListaServicios.restaurar(decision.listaOriginal).lista)
    }

    @Test
    fun activarConAtajoNuevoReemplazaLoGuardadoViejo() {
        val decision = AtajoAndroid.activar(propio, "com.nuevo/.B", uno, propio)
        assertEquals("com.nuevo/.B", decision.guardado)
        assertTrue(decision.guardarNuevo)
        assertEquals("com.nuevo/.B", AtajoAndroid.reponer("", decision.guardado))
    }

    @Test
    fun activarConAtajoVacioConservaLoGuardado() {
        val decision = AtajoAndroid.activar(propio, "", uno, propio)
        assertEquals(uno, decision.guardado)
        assertFalse(decision.guardarNuevo)
    }

    @Test
    fun valorNuloOriginalSeReponeComoNulo() {
        val decision = AtajoAndroid.activar(propio, null, null, propio)
        assertNull(decision.guardado)
        assertTrue(decision.guardarNuevo)
        assertNull(AtajoAndroid.reponer("", decision.guardado))
    }

    @Test
    fun siActivarFallaQuedaElGuardadoAnterior() {
        val decision = AtajoAndroid.activar(propio, "com.nuevo/.B", uno, propio)
        assertEquals(uno, decision.guardadoAnterior)
        assertTrue(decision.guardabaAntes)
        assertEquals(uno, AtajoAndroid.reponer(decision.atajoFinal, decision.guardadoAnterior))
    }

    @Test
    fun interruptorSoloActivoConServicioYVacio() {
        assertTrue(AtajoAndroid.interruptorActivo(propio, "", propio))
        assertFalse(AtajoAndroid.interruptorActivo(propio, uno, propio))
        assertFalse(AtajoAndroid.interruptorActivo(uno, "", propio))
        assertTrue(AtajoAndroid.interruptorActivo(propio, null, propio))
    }
}
