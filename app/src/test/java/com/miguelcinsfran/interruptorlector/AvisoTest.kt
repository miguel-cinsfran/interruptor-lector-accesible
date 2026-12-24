package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

class AvisoTest {
    @Test
    fun encenderSoloVibraUnaVez() {
        val decision = DecisionAviso.decidir(logrado = true, encendido = true)
        assertEquals(1, decision.pulsos)
        assertNull(decision.mensaje)
    }

    @Test
    fun apagarSoloVibraDosVeces() {
        val decision = DecisionAviso.decidir(logrado = true, encendido = false)
        assertEquals(2, decision.pulsos)
        assertNull(decision.mensaje)
    }

    @Test
    fun falloHablaSinVibrar() {
        val decision = DecisionAviso.decidir(logrado = false, encendido = false)
        assertEquals(0, decision.pulsos)
        assertEquals("No se pudo cambiar el lector", decision.mensaje)
    }

    @Test
    fun elTextoDeFalloCoincideConLosRecursos() {
        var directorio = File(".").absoluteFile
        while (directorio.parentFile != null &&
            !File(directorio, "app/src/main/res/values/strings.xml").isFile
        ) {
            directorio = directorio.parentFile!!
        }
        val textos = File(directorio, "app/src/main/res/values/strings.xml").readText()
        val fallback = Regex("""<string name="voz_fallo">([^<]+)</string>""")
            .find(textos)?.groupValues[1]
        assertEquals(fallback, DecisionAviso.decidir(false, true).mensaje)
    }
}
