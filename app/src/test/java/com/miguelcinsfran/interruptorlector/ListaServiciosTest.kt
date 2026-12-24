package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ListaServiciosTest {
    private val propio =
        "com.miguelcinsfran.interruptorlector/com.miguelcinsfran.interruptorlector.ServicioTeclas"
    private val lector =
        "io.github.aaron_gh.sandfly/com.google.android.marvin.talkback.TalkBackService"
    private val otro = "com.otro/.ServicioOtro"

    @Test
    fun encenderAgregaElLectorYConservaLosDemasEnOrden() {
        val resultado = ListaServicios.encender("$propio:$otro", lector)
        assertEquals("$propio:$otro:$lector", resultado.lista)
        assertTrue(resultado.accesibilidadActiva)
    }

    @Test
    fun apagarQuitaTodosLosLectoresYConservaLosDemasEnOrden() {
        val otroLector = "com.otro.lector/.Servicio"
        val resultado = ListaServicios.apagar(
            "$propio:$lector:$otro:$otroLector", listOf(lector, otroLector)
        )
        assertEquals("$propio:$otro", resultado.lista)
        assertTrue(resultado.accesibilidadActiva)
    }

    @Test
    fun apagarConSoloLectoresDejaLaListaVaciaYApagaAccesibilidad() {
        val resultado = ListaServicios.apagar(lector, listOf(lector))
        assertEquals("", resultado.lista)
        assertFalse(resultado.accesibilidadActiva)
    }

    @Test
    fun listaNulaOVaciaValenComoNinguna() {
        assertEquals(lector, ListaServicios.encender(null, lector).lista)
        assertEquals(lector, ListaServicios.encender("", lector).lista)
        assertEquals("", ListaServicios.apagar(null, listOf(lector)).lista)
        assertFalse(ListaServicios.apagar("", listOf(lector)).accesibilidadActiva)
    }

    @Test
    fun comparaLosServiciosComoComponente() {
        assertTrue(ListaServicios.mismoServicio("com.otro/.Servicio", "com.otro/com.otro.Servicio"))
        assertTrue(
            ListaServicios.mismoServicio(
                "io.github.aaron_gh.sandfly/.Servicio",
                "io.github.aaron_gh.sandfly/io.github.aaron_gh.sandfly.Servicio"
            )
        )
        assertFalse(
            ListaServicios.mismoServicio(
                "io.github.aaron_gh.sandfly/.com.google.android.marvin.talkback.TalkBackService",
                lector
            )
        )
        assertFalse(ListaServicios.mismoServicio("com.otro/.Servicio", "com.otro/.Otro"))
    }

    @Test
    fun noDuplicaUnLectorYaEncendidoEnOtraForma() {
        val corto = "io.github.aaron_gh.sandfly/.Servicio"
        val largo = "io.github.aaron_gh.sandfly/io.github.aaron_gh.sandfly.Servicio"
        val resultado = ListaServicios.encender("$propio:$corto", largo)
        assertEquals("$propio:$corto", resultado.lista)
        assertTrue(resultado.accesibilidadActiva)
    }

    @Test
    fun unTextoIlegibleSeConservaTalCual() {
        val ilegible = "texto-sin-barra"
        assertEquals(
            listOf(propio, ilegible, lector),
            ListaServicios.separar("$propio:$ilegible:$lector")
        )
        val resultado = ListaServicios.apagar("$propio:$ilegible:$lector", listOf(lector))
        assertEquals("$propio:$ilegible", resultado.lista)
        assertTrue(resultado.accesibilidadActiva)
    }

    @Test
    fun listaNulaValeComoVaciaYSoloSeguridadEsFallo() {
        assertEquals("", ListaServicios.ajustesSeguros(null, false))
        assertEquals(
            lector,
            ListaServicios.encender(ListaServicios.ajustesSeguros(null, false), lector).lista,
        )
        assertEquals("$propio:$lector", ListaServicios.ajustesSeguros("$propio:$lector", false))
        assertNull(ListaServicios.ajustesSeguros(null, true))
        assertNull(ListaServicios.ajustesSeguros("$propio:$lector", true))
    }

    @Test
    fun quitarElServicioPropioNoTocaLosDemas() {
        assertEquals(lector, ListaServicios.quitar("$propio:$lector", propio).lista)
    }
}
