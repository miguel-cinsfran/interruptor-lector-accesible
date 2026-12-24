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
}
