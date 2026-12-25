package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PasosGuiaTest {
    private val nada = SituacionGuia(false, EstadoAtajo.FALTA, false, false)

    @Test
    fun cadaPasoMiraSoloLoSuyo() {
        val casos = mapOf(
            PasoGuia.SERVICIO to nada.copy(servicio = true),
            PasoGuia.ATAJO to nada.copy(atajo = EstadoAtajo.LISTO),
            PasoGuia.BATERIA to nada.copy(bateria = true),
            PasoGuia.PRUEBA to nada.copy(probado = true),
        )
        for ((paso, situacion) in casos) {
            assertFalse("$paso", PasosGuia.hecho(paso, nada))
            for (otro in casos.keys) assertEquals("$otro", otro == paso, PasosGuia.hecho(otro, situacion))
        }
    }

    @Test
    fun seRecorreEnOrdenIdaYVuelta() {
        val ida = generateSequence(PasoGuia.BIENVENIDA) { PasosGuia.siguiente(it) }.toList()
        val vuelta = generateSequence(PasoGuia.PRUEBA) { PasosGuia.anterior(it) }.toList()
        assertEquals(PasosGuia.TODOS, ida)
        assertEquals(ida.reversed(), vuelta)
        assertNull(PasosGuia.siguiente(PasoGuia.PRUEBA))
        assertNull(PasosGuia.anterior(PasoGuia.BIENVENIDA))
    }

    @Test
    fun unDobleTocarNoSaltaUnPaso() {
        assertTrue(PasosGuia.aceptaToque(5000L, 0L))
        assertFalse(PasosGuia.aceptaToque(5200L, 5000L))
        assertTrue(PasosGuia.aceptaToque(5600L, 5000L))
    }

    @Test
    fun seAbreSolaUnaVezYSoloDondeSirve() {
        assertTrue(PasosGuia.abrirSola(false, 31))
        assertFalse(PasosGuia.abrirSola(true, 31))
        assertFalse(PasosGuia.abrirSola(false, 30))
    }
}
