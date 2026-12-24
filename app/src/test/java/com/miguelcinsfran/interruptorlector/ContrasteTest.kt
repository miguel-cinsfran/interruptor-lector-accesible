package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

private val CLARO = listOf(
    "fondo_activado" to "FFC94A",
    "disco_activado" to "F2703D",
    "texto_activado" to "2B1D00",
    "boton_activado" to "2B1D00",
    "texto_boton_activado" to "FFE9BE",
    "fondo_desactivado" to "12343B",
    "disco_desactivado" to "2A6470",
    "texto_desactivado" to "F3EFE0",
    "boton_desactivado" to "FFC94A",
    "texto_boton_desactivado" to "12343B",
)

private val OSCURO = listOf(
    "fondo_activado" to "3A2600",
    "disco_activado" to "7A5000",
    "texto_activado" to "FFE9BE",
    "boton_activado" to "FFB938",
    "texto_boton_activado" to "2B1D00",
    "fondo_desactivado" to "0B1E22",
    "disco_desactivado" to "1F505A",
    "texto_desactivado" to "DCE7E6",
    "boton_desactivado" to "E5B143",
    "texto_boton_desactivado" to "0B1E22",
)

private fun luminosidad(color: String): Double {
    val componentes = listOf(0, 2, 4).map {
        color.substring(it, it + 2).toInt(16) / 255.0
    }.map {
        if (it <= 0.04045) it / 12.92 else Math.pow((it + 0.055) / 1.055, 2.4)
    }
    return 0.2126 * componentes[0] + 0.7152 * componentes[1] + 0.0722 * componentes[2]
}

private fun contraste(primero: String, segundo: String): Double {
    val a = luminosidad(primero)
    val b = luminosidad(segundo)
    return (Math.max(a, b) + 0.05) / (Math.min(a, b) + 0.05)
}

private fun raiz(): File {
    var directorio = File(".").absoluteFile
    while (directorio.parentFile != null &&
        !File(directorio, "app/src/main/res").isDirectory
    ) {
        directorio = directorio.parentFile!!
    }
    return directorio
}

private fun leerColores(tema: String): List<Pair<String, String>> {
    val archivo = File(raiz(), "app/src/main/res/$tema/colors.xml")
    assertTrue("Falta $archivo", archivo.isFile)
    val patron = Regex("""<color\s+name="([^"]+)"\s*>\s*#([0-9A-Fa-f]{6})\s*</color>""")
    return patron.findAll(archivo.readText()).map {
        it.groupValues[1] to it.groupValues[2].uppercase()
    }.toList()
}

private fun comprobarCaso(
    tema: String,
    esperado: List<Pair<String, String>>,
    activado: Boolean,
) {
    val colores = leerColores(tema).toMap()
    val desde = if (activado) 0 else 5
    val caso = esperado.subList(desde, desde + 5)
    val fondo = colores.getValue(caso[0].first)
    val disco = colores.getValue(caso[1].first)
    val texto = colores.getValue(caso[2].first)
    val boton = colores.getValue(caso[3].first)
    val textoBoton = colores.getValue(caso[4].first)

    assertEquals(caso, caso.map { it.first to colores.getValue(it.first) })

    assertTrue(
        "Texto contra fondo: ${contraste(texto, fondo)}",
        contraste(texto, fondo) >= 4.5,
    )
    assertTrue(
        "Texto contra disco: ${contraste(texto, disco)}",
        contraste(texto, disco) >= 4.5,
    )
    assertTrue(
        "Texto del botón contra botón: ${contraste(textoBoton, boton)}",
        contraste(textoBoton, boton) >= 4.5,
    )
    assertTrue(
        "Botón contra fondo: ${contraste(boton, fondo)}",
        contraste(boton, fondo) >= 3.0,
    )
    assertTrue(
        "Control del interruptor contra fondo: ${contraste(boton, fondo)}",
        contraste(boton, fondo) >= 3.0,
    )
    assertTrue(
        "Pulgar del interruptor contra pista: ${contraste(textoBoton, boton)}",
        contraste(textoBoton, boton) >= 3.0,
    )
}

class ContrasteTest {
    @Test
    fun ordenDeColores() {
        val nombres = listOf(
            "fondo_activado", "disco_activado", "texto_activado",
            "boton_activado", "texto_boton_activado",
            "fondo_desactivado", "disco_desactivado", "texto_desactivado",
            "boton_desactivado", "texto_boton_desactivado",
        )
        assertEquals(nombres, leerColores("values").map { it.first })
        assertEquals(nombres, leerColores("values-night").map { it.first })
    }

    @Test
    fun claroActivado() {
        comprobarCaso("values", CLARO, activado = true)
    }

    @Test
    fun claroDesactivado() {
        comprobarCaso("values", CLARO, activado = false)
    }

    @Test
    fun oscuroActivado() {
        comprobarCaso("values-night", OSCURO, activado = true)
    }

    @Test
    fun oscuroDesactivado() {
        comprobarCaso("values-night", OSCURO, activado = false)
    }
}
