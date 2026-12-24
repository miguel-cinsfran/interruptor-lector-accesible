package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GestoTest {
    private val arriba = Gesto.VOLUMEN_ARRIBA
    private val abajo = Gesto.VOLUMEN_ABAJO

    private fun toque(gesto: Gesto, inicio: Long, fin: Long = inicio + 100): Boolean {
        val eventos = listOf(
            gesto.evento(arriba, true, inicio),
            gesto.evento(abajo, true, inicio),
            gesto.evento(arriba, false, fin),
            gesto.evento(abajo, false, fin)
        )
        assertTrue("solo puede completarse al soltar", eventos.take(3).none { it })
        return eventos[3]
    }

    @Test
    fun tresToquesSeguidosCompletanAlSoltarElTercero() {
        val gesto = Gesto()
        assertFalse(toque(gesto, 0))
        assertFalse(toque(gesto, 200))
        assertTrue(toque(gesto, 400))
    }

    @Test
    fun masDe800msEntreToquesCuentaDeCero() {
        val gesto = Gesto()
        assertFalse(toque(gesto, 0))
        assertFalse(toque(gesto, 200))
        assertFalse(toque(gesto, 1101))
        assertFalse(toque(gesto, 1301))
        assertTrue(toque(gesto, 1501))
    }

    @Test
    fun exactamente800msEntreToquesNoCuentaDeCero() {
        val gesto = Gesto()
        assertFalse(toque(gesto, 0))
        assertFalse(toque(gesto, 200))
        assertTrue(toque(gesto, 1100))
    }

    @Test
    fun mantenerLasDosMasDe800msNoCuentaYReinicia() {
        val gesto = Gesto()
        assertFalse(toque(gesto, 0))
        assertFalse(gesto.evento(arriba, true, 1000))
        assertFalse(gesto.evento(abajo, true, 1000))
        assertFalse(gesto.evento(arriba, false, 1801))
        assertFalse(gesto.evento(abajo, false, 1801))
        assertFalse(toque(gesto, 1900))
        assertFalse(toque(gesto, 2100))
    }

    @Test
    fun unaTeclaSolaCuentaDeCero() {
        val gesto = Gesto()
        assertFalse(toque(gesto, 0))
        assertFalse(gesto.evento(arriba, true, 200))
        assertFalse(gesto.evento(arriba, false, 300))
        assertFalse(toque(gesto, 400))
        assertFalse(toque(gesto, 600))
    }

    @Test
    fun lasRepeticionesNoCuentanNiMuevenElInicio() {
        val gesto = Gesto()
        assertFalse(gesto.evento(arriba, true, 0))
        assertFalse(gesto.evento(abajo, true, 0))
        assertFalse(gesto.evento(arriba, true, 900, repeticion = true))
        assertFalse(gesto.evento(arriba, false, 1000))
        assertFalse(gesto.evento(abajo, false, 1000))
        assertFalse(toque(gesto, 1100))
        assertFalse(toque(gesto, 1300))
    }
}
