package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VolumenTest {
    private val foto = mapOf(
        3 to 9,
        2 to 5,
        5 to 5,
        4 to 7,
        0 to 3,
        6 to 11,
    )

    @Test
    fun streamsYPlazosSonLosDecididos() {
        assertEquals(listOf(3, 2, 5, 4, 0, 6), Volumen.STREAMS.toList())
        assertEquals(100L, Volumen.INTERVALO_MS)
        assertEquals(150L, Volumen.COLA_MS)
        assertEquals(10_000L, Volumen.TOPE_MS)
    }

    @Test
    fun reponerSoloLosVolumenesQueCambiaron() {
        val ahora = foto.toMutableMap().apply {
            this[3] = 10
            this[4] = 8
        }
        assertEquals(listOf(3, 4), Volumen.cambiaron(foto, ahora))
        assertEquals(mapOf(3 to 9, 4 to 7), Volumen.valoresAReponer(foto, ahora))
    }

    @Test
    fun sinCambiosNoReponeNada() {
        assertTrue(Volumen.cambiaron(foto, foto).isEmpty())
        assertTrue(Volumen.valoresAReponer(foto, foto).isEmpty())
    }

    @Test
    fun mapasParcialesNoTocanVolumenesAusentes() {
        val parcial = mapOf(3 to 9, 4 to 7)
        val ahora = mapOf(3 to 10, 4 to 7, 2 to 1)
        assertEquals(listOf(3), Volumen.cambiaron(parcial, ahora))
        assertEquals(mapOf(3 to 9), Volumen.valoresAReponer(parcial, ahora))
        assertTrue(Volumen.cambiaron(parcial, mapOf(3 to 9)).isEmpty())
    }

    @Test
    fun nuevaRepeticionConservaLaFotoVerdadera() {
        val verdadera = mapOf(3 to 9, 2 to 5)
        val alterada = mapOf(3 to 15, 2 to 8)
        assertEquals(verdadera, FotoVolumen.decidir(true, alterada, verdadera))
        assertEquals(alterada, FotoVolumen.decidir(false, alterada, verdadera))
        assertEquals(alterada, FotoVolumen.decidir(true, alterada, null))
    }
}
