package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

private fun raizProyecto(): File {
    var directorio = File(".").absoluteFile
    while (directorio.parentFile != null &&
        !File(directorio, "app/src/main/res").isDirectory
    ) {
        directorio = directorio.parentFile!!
    }
    return directorio
}

class RevivirServicioTest {
    private val propio =
        "com.miguelcinsfran.interruptorlector/com.miguelcinsfran.interruptorlector.ServicioTeclas"
    private val lector =
        "io.github.aaron_gh.sandfly/com.google.android.marvin.talkback.TalkBackService"

    @Test
    fun feedbackHapticDeclarado() {
        val xml = File(raizProyecto(), "app/src/main/res/xml/servicio_teclas.xml").readText()
        assertTrue(
            "el XML debe declarar feedbackHaptic",
            """android:accessibilityFeedbackType="feedbackHaptic"""" in xml,
        )
        val codigo = File(
            raizProyecto(),
            "app/src/main/java/com/miguelcinsfran/interruptorlector/ServicioTeclas.kt",
        ).readText()
        assertTrue("falta FEEDBACK_HAPTIC", "FEEDBACK_HAPTIC" in codigo)
        assertFalse("no puede quedar en 0", "info.feedbackType = 0" in codigo)
        assertFalse("nunca puede ser de voz", "FEEDBACK_SPOKEN" in codigo)
        assertTrue(
            "falta explicar por qué no puede ser 0",
            Regex("""//.*(?:HyperOS|limpieza|feedback)""").containsMatchIn(codigo),
        )
    }

    @Test
    fun noIntentaSiElGestoNoFiguraActivo() {
        val decision = RevivirServicio.decidir("$propio:$lector", "com.otro/.Atajo", propio, false, false)
        assertFalse(decision.intentar)
    }

    @Test
    fun noIntentaSiYaEstaConectado() {
        val decision = RevivirServicio.decidir(propio, "", propio, true, false)
        assertFalse(decision.intentar)
    }

    @Test
    fun noIntentaDosVecesEnLaMismaApertura() {
        val decision = RevivirServicio.decidir(propio, "", propio, false, true)
        assertFalse(decision.intentar)
    }

    @Test
    fun conLectorEncendidoLaListaIntermediaLoConserva() {
        val decision = RevivirServicio.decidir("$lector:$propio", "", propio, false, false)
        assertTrue(decision.intentar)
        assertEquals(lector, decision.listaIntermedia)
        assertEquals("$lector:$propio", decision.listaFinal)
        val intermedia = ListaServicios.restaurar(decision.listaIntermedia)
        assertTrue("no se puede apagar la accesibilidad", intermedia.accesibilidadActiva)
        assertTrue("el lector sigue encendido", intermedia.lista.contains(lector))
    }

    @Test
    fun sinLectorEncendidoLaListaIntermediaQuedaVacia() {
        val decision = RevivirServicio.decidir(propio, "", propio, false, false)
        assertTrue(decision.intentar)
        assertEquals("", decision.listaIntermedia)
        assertEquals(propio, decision.listaFinal)
        assertFalse(ListaServicios.restaurar(decision.listaIntermedia).accesibilidadActiva)
    }
}
