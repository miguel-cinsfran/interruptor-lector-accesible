package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CambioPorAndroidTest {
    private val lector = "paq.lector/paq.lector.Servicio"
    private val otro = "paq.otro/.Servicio"

    private fun atajos(
        gesto: String? = null, boton: String? = null, teclas: String? = "",
        porGestos: Boolean = true, version: Int = 36,
    ) = AtajosAndroid(gesto, boton, teclas, porGestos, version)

    @Test
    fun enAndroid16PorGestosElBotonFlotanteNoAlcanza() {
        assertEquals(EstadoAtajo.LISTO, CambioPorAndroid.estado(atajos(gesto = lector), listOf(lector)))
        assertEquals(EstadoAtajo.FALTA, CambioPorAndroid.estado(atajos(boton = lector), listOf(lector)))
    }

    @Test
    fun conBotonesDeNavegacionOAndroidViejoVaEnElBoton() {
        for (caso in listOf(
            atajos(boton = lector, porGestos = false),
            atajos(boton = lector, version = 34),
            atajos(boton = lector, version = 35),
            atajos(gesto = lector, version = 35),
        )) assertEquals("$caso", EstadoAtajo.LISTO, CambioPorAndroid.estado(caso, listOf(lector)))
    }

    @Test
    fun unaFuncionQueNoEsLectorNoCuenta() {
        assertEquals(EstadoAtajo.FALTA, CambioPorAndroid.estado(atajos(gesto = otro), listOf(lector)))
    }

    @Test
    fun conVariasFuncionesAndroidAbriríaUnMenu() {
        assertEquals(
            EstadoAtajo.VARIOS,
            CambioPorAndroid.estado(atajos(gesto = "$lector:$otro"), listOf(lector)),
        )
    }

    @Test
    fun conLasTeclasOcupadasCambiariaDosVeces() {
        assertEquals(
            EstadoAtajo.TECLAS_OCUPADAS,
            CambioPorAndroid.estado(atajos(gesto = lector, teclas = lector), listOf(lector)),
        )
        assertEquals(
            EstadoAtajo.LISTO,
            CambioPorAndroid.estado(atajos(gesto = lector, teclas = null), listOf(lector)),
        )
    }

    @Test
    fun elPermisoVaPrimeroYAndroidEsElRespaldo() {
        val listo = EstadoAtajo.LISTO
        assertEquals(Medio.PERMISO, CambioPorAndroid.medio(true, true, listo, 36))
        assertEquals(Medio.PERMISO, CambioPorAndroid.medio(true, false, EstadoAtajo.FALTA, 29))
        assertEquals(Medio.ANDROID, CambioPorAndroid.medio(false, true, listo, 31))
        assertEquals(Medio.NINGUNO, CambioPorAndroid.medio(false, true, listo, 30))
        assertEquals(Medio.NINGUNO, CambioPorAndroid.medio(false, false, listo, 36))
        for (malo in EstadoAtajo.entries - listo) {
            assertEquals(Medio.NINGUNO, CambioPorAndroid.medio(false, true, malo, 36))
        }
    }

    @Test
    fun nuncaSeEnciendeUnSegundoLectorEncimaDelPrimero() {
        assertTrue(CambioPorAndroid.sePuedePedir(lector, emptyList()))
        assertTrue(CambioPorAndroid.sePuedePedir(lector, listOf(lector)))
        assertFalse(CambioPorAndroid.sePuedePedir(lector, listOf(otro)))
        assertFalse(CambioPorAndroid.sePuedePedir(lector, listOf(lector, otro)))
        assertFalse(CambioPorAndroid.sePuedePedir(null, emptyList()))
    }
}
