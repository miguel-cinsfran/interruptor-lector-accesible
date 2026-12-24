package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

private data class ReglaColor(val activo: Boolean?, val marcado: Boolean?, val color: String)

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

private fun dibujo(nombre: String): String {
    val archivo = File(raiz(), "app/src/main/res/drawable/$nombre.xml")
    assertTrue("Falta $archivo", archivo.isFile)
    val texto = archivo.readText()
    assertFalse(
        "$nombre no puede aplicar transparencia",
        Regex("""android:alpha|#[0-9A-Fa-f]{8}\b""").containsMatchIn(texto),
    )
    return texto
}

private fun reglas(ruta: String): List<ReglaColor> {
    val archivo = File(raiz(), ruta)
    assertTrue("Falta $archivo", archivo.isFile)
    val texto = archivo.readText()
    assertFalse(
        "$ruta no puede aplicar transparencia",
        Regex("""android:alpha|#[0-9A-Fa-f]{8}\b""").containsMatchIn(texto),
    )
    val patron = Regex("""<item\s*([^>]*?)android:color="@color/([^"]+)"\s*/>""")
    return patron.findAll(texto).map { coincidencia ->
        val atributos = coincidencia.groupValues[1]
        ReglaColor(
            activo = when {
                """android:state_enabled="false"""" in atributos -> false
                """android:state_enabled="true"""" in atributos -> true
                else -> null
            },
            marcado = when {
                """android:state_checked="true"""" in atributos -> true
                """android:state_checked="false"""" in atributos -> false
                else -> null
            },
            color = coincidencia.groupValues[2],
        )
    }.toList()
}

private fun resolver(reglas: List<ReglaColor>, activo: Boolean, marcado: Boolean): String =
    reglas.firstOrNull { regla ->
        (regla.activo == null || regla.activo == activo) &&
            (regla.marcado == null || regla.marcado == marcado)
    }?.color ?: throw AssertionError("Falta una regla de color para el estado")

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
}

private fun comprobarFormas() {
    val pista = dibujo("pista_gesto")
    val pulgar = dibujo("pulgar_gesto")
    assertEquals(
        "@drawable/pista_rellena",
        Regex("""state_checked="true"[^>]*android:drawable="([^"]+)"""")
            .find(pista)?.groupValues[1],
    )
    assertEquals(
        """@drawable/pista_contorno""",
        Regex("""<item\s+android:drawable="([^"]+)"""")
            .find(pista)?.groupValues[1],
    )
    assertEquals(
        "@drawable/pulgar_hueco",
        Regex("""state_enabled="false"[^>]*android:drawable="([^"]+)"""")
            .find(pulgar)?.groupValues[1],
    )
    assertEquals(
        "@drawable/pulgar_lleno",
        Regex("""<item\s+android:drawable="([^"]+)"""")
            .find(pulgar)?.groupValues[1],
    )
    assertTrue("<solid" in dibujo("pista_rellena"))
    assertTrue("<stroke" in dibujo("pista_contorno"))
    assertFalse("<solid" in dibujo("pista_contorno"))
    assertTrue("<solid" in dibujo("pulgar_lleno"))
    assertTrue("<stroke" in dibujo("pulgar_hueco"))
    assertFalse("<solid" in dibujo("pulgar_hueco"))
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

    @Test
    fun interruptorDibujadoContrastaEnTodosLosCasos() {
        comprobarFormas()
        for ((carpeta, tema) in listOf("color" to "values", "color-night" to "values-night")) {
            val paleta = leerColores(tema).toMap()
            for (encendido in listOf(true, false)) {
                val fondo = paleta.getValue(
                    if (encendido) "fondo_activado" else "fondo_desactivado",
                )
                val pista = reglas(
                    "app/src/main/res/$carpeta/${if (encendido) "pista_encendida" else "pista_apagada"}.xml",
                )
                val pulgar = reglas(
                    "app/src/main/res/$carpeta/${if (encendido) "pulgar_encendido" else "pulgar_apagado"}.xml",
                )
                for (marcado in listOf(true, false)) {
                    comprobarInterruptor(paleta, fondo, pista, pulgar, marcado, "$carpeta $encendido")
                }
            }
        }
    }

    private fun comprobarInterruptor(
        paleta: Map<String, String>,
        fondo: String,
        pista: List<ReglaColor>,
        pulgar: List<ReglaColor>,
        marcado: Boolean,
        caso: String,
    ) {
        val colorPista = paleta.getValue(resolver(pista, true, marcado))
        val colorPulgar = paleta.getValue(resolver(pulgar, true, marcado))
        val alrededor = if (marcado) colorPista else fondo
        assertTrue(
            "pista contra fondo $caso marcado=$marcado: ${contraste(colorPista, fondo)}",
            contraste(colorPista, fondo) >= 3.0,
        )
        assertTrue(
            "pulgar contra alrededor $caso marcado=$marcado: ${contraste(colorPulgar, alrededor)}",
            contraste(colorPulgar, alrededor) >= 3.0,
        )
        val pistaSinPermiso = paleta.getValue(resolver(pista, false, marcado))
        val pulgarSinPermiso = paleta.getValue(resolver(pulgar, false, marcado))
        assertTrue(
            "pista sin permiso $caso: ${contraste(pistaSinPermiso, fondo)}",
            contraste(pistaSinPermiso, fondo) >= 3.0,
        )
        assertTrue(
            "pulgar sin permiso $caso: ${contraste(pulgarSinPermiso, fondo)}",
            contraste(pulgarSinPermiso, fondo) >= 3.0,
        )
    }
}
