package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

class FrenoVolumenTest {
    private class FalsoFreno : Freno {
        var abiertas = 0
        var cerradas = 0
        override fun abrir() { abiertas++ }
        override fun cerrar() { cerradas++ }
    }

    @Test
    fun elFrenoSoloSeAbreAlFormarseElApreton() {
        assertTrue(DecisionFreno.abrirSi(formado = true))
        assertFalse(DecisionFreno.abrirSi(formado = false))
    }

    @Test
    fun laSesionRegistraCallbackConElHandlerPrincipal() {
        var directorio = File(".").absoluteFile
        while (directorio.parentFile != null && !File(directorio, "app/src/main/res").isDirectory) {
            directorio = directorio.parentFile!!
        }
        val codigo = File(
            directorio,
            "app/src/main/java/com/miguelcinsfran/interruptorlector/FrenoVolumen.kt",
        ).readText()
        assertTrue(
            "sin setCallback no llega onAdjustVolume",
            Regex("""setCallback\([\s\S]*?Handler\(""").containsMatchIn(codigo),
        )
    }

    @Test
    fun abrirYCerrarDosVecesNoDuplicaEfectos() {
        val falso = FalsoFreno()
        val freno = FrenoVolumen(falso)
        freno.abrir()
        freno.abrir()
        assertEquals(1, falso.abiertas)
        freno.cerrar()
        freno.cerrar()
        assertEquals(1, falso.cerradas)
        freno.abrir()
        assertEquals(2, falso.abiertas)
    }
}
