package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

private fun raizAviso(): File {
    var directorio = File(".").absoluteFile
    while (directorio.parentFile != null &&
        !File(directorio, "app/src/main/res/values/strings.xml").isFile
    ) {
        directorio = directorio.parentFile!!
    }
    return directorio
}

class AvisoTest {
    @Test
    fun encenderVibraUnaVezYDaUnGolpe() {
        assertEquals(AvisoDecidido(1, 1, false), DecisionAviso.decidir(true, true))
    }

    @Test
    fun apagarVibraDosVecesYDaDosGolpes() {
        assertEquals(AvisoDecidido(2, 2, false), DecisionAviso.decidir(true, false))
    }

    @Test
    fun falloHablaSinVibrarNiGolpes() {
        assertEquals(AvisoDecidido(0, 0, true), DecisionAviso.decidir(false, false))
    }

    @Test
    fun decisionNoLlevaTextoPropio() {
        val codigo = File(
            raizAviso(), "app/src/main/java/com/miguelcinsfran/interruptorlector/Aviso.kt",
        ).readText()
        val decision = codigo.substring(
            codigo.indexOf("object DecisionAviso"),
            codigo.indexOf("class Aviso("),
        )
        assertFalse(
            "DecisionAviso solo decide si habla, no qué decir",
            Regex("\"[^\"]+\"").containsMatchIn(decision),
        )
    }

    @Test
    fun cargaSoloConExitoYRegistraSiNoSono() {
        val codigo = File(
            raizAviso(), "app/src/main/java/com/miguelcinsfran/interruptorlector/Aviso.kt",
        ).readText()
        assertTrue("solo cuenta estado 0", "estado == 0" in codigo)
        assertTrue("si play devuelve 0 se registra", "Log.w" in codigo)
    }

    @Test
    fun elTextoDeFalloEstaEnLosRecursos() {
        val textos = File(raizAviso(), "app/src/main/res/values/strings.xml").readText()
        assertEquals(
            "No se pudo cambiar el lector",
            Regex("""<string name="voz_fallo">([^<]+)</string>""").find(textos)?.groupValues[1],
        )
    }
}
