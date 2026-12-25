package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BateriaTest {
    @Test
    fun elAvisoSeMuestraSoloConGestoActivoYSinExencion() {
        assertTrue(DecisionBateria.mostrar(gestoActivo = true, exento = false))
        assertFalse(DecisionBateria.mostrar(gestoActivo = true, exento = true))
        assertFalse(DecisionBateria.mostrar(gestoActivo = false, exento = false))
    }

    @Test
    fun sePideLaExencionSoloAlActivarYSiFalta() {
        assertTrue(DecisionBateria.pedir(activando = true, exento = false))
        assertFalse(DecisionBateria.pedir(activando = true, exento = true))
        assertFalse(DecisionBateria.pedir(activando = false, exento = false))
    }
}
