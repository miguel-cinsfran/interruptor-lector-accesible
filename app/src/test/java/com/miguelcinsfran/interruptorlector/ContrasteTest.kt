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

private const val STATE_ENABLED = 16842910
private const val STATE_CHECKED = 16842912

private data class Margen(
    val izquierda: Int,
    val derecha: Int,
    val arriba: Int,
    val abajo: Int,
    val anchoLimites: Int,
    val altoLimites: Int,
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

private fun atributo(texto: String, nombre: String): String? =
    Regex("""android:$nombre="([^"]+)"""").find(texto)?.groupValues[1]

private fun dp(texto: String): Int = texto.removeSuffix("dp").toInt()

private fun dimension(nombre: String, atributoNombre: String): Int =
    dp(atributo(dibujo(nombre), atributoNombre) ?: throw AssertionError(
        "Falta $atributoNombre en $nombre",
    ))

private fun margenDelPulgar(nombre: String): Margen {
    val texto = dibujo(nombre)
    val item = Regex("""<item\s*([^>]*)>""").find(texto)?.groupValues[1] ?: ""
    val izquierda = atributo(item, "left")?.let(::dp) ?: 0
    val derecha = atributo(item, "right")?.let(::dp) ?: 0
    val arriba = atributo(item, "top")?.let(::dp) ?: 0
    val abajo = atributo(item, "bottom")?.let(::dp) ?: 0
    val forma = texto.substring(texto.indexOf("<shape"))
    val ancho = dp(atributo(forma, "width") ?: throw AssertionError("Falta ancho en $nombre"))
    val alto = dp(atributo(forma, "height") ?: throw AssertionError("Falta alto en $nombre"))
    return Margen(
        izquierda, derecha, arriba, abajo,
        ancho + izquierda + derecha, alto + arriba + abajo,
    )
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

    assertTrue("Texto contra fondo", contraste(texto, fondo) >= 4.5)
    assertTrue("Texto contra disco", contraste(texto, disco) >= 4.5)
    assertTrue("Texto del botón contra botón", contraste(textoBoton, boton) >= 4.5)
    assertTrue("Botón contra fondo", contraste(boton, fondo) >= 3.0)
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
    fun margenDelPulgarDentroDeLaPista() {
        val anchoPista = dimension("pista_rellena", "width")
        val altoPista = dimension("pista_rellena", "height")
        assertEquals(anchoPista, dimension("pista_contorno", "width"))
        assertEquals(altoPista, dimension("pista_contorno", "height"))
        assertTrue("<solid" in dibujo("pista_rellena"))
        assertTrue("<stroke" in dibujo("pista_contorno"))
        assertFalse("<solid" in dibujo("pista_contorno"))
        for (nombre in listOf("pulgar_lleno", "pulgar_hueco")) {
            val margen = margenDelPulgar(nombre)
            assertTrue("$nombre no cabe en la pista",
                margen.anchoLimites <= anchoPista && margen.altoLimites <= altoPista)
            assertTrue("$nombre margen izquierdo ${margen.izquierda}", margen.izquierda >= 4)
            assertTrue("$nombre margen derecho ${margen.derecha}", margen.derecha >= 4)
            assertTrue("$nombre margen superior ${margen.arriba}", margen.arriba >= 4)
            assertTrue("$nombre margen inferior ${margen.abajo}", margen.abajo >= 4)
        }
        assertTrue("<solid" in dibujo("pulgar_lleno"))
        assertTrue("<stroke" in dibujo("pulgar_hueco"))
        assertFalse("<solid" in dibujo("pulgar_hueco"))
    }

    @Test
    fun sinTintaSobreElSwitch() {
        val codigo = File(
            raiz(), "app/src/main/java/com/miguelcinsfran/interruptorlector/MainActivity.kt",
        ).readText()
        val diseno = File(raiz(), "app/src/main/res/layout/activity_main.xml").readText()
        assertFalse(
            "no puede haber tinta en el diseño",
            Regex("""android:(?:track|thumb)Tint""").containsMatchIn(diseno),
        )
        assertFalse(
            "no puede aplicarse tinta sobre el Switch",
            Regex("""(?:track|thumb)Tint\w*[ \t]*=(?![ \t]*null\b)""").containsMatchIn(codigo),
        )
        assertTrue(
            "hay que limpiar la tinta del tema",
            Regex("""setTintList\(null\)""").containsMatchIn(codigo),
        )
        val noche = File(raiz(), "app/src/main/res/color-night")
        val repetidos = (noche.listFiles() ?: emptyArray()).filter { archivo ->
            val dia = File(raiz(), "app/src/main/res/color/${archivo.name}")
            dia.isFile && dia.readText() == archivo.readText()
        }
        assertTrue("no deben quedar selectores repetidos en color-night", repetidos.isEmpty())
    }

    @Test
    fun interruptorDibujadoContrastaEnTodosLosCasos() {
        for (encendido in listOf(true, false)) {
            val paleta = leerColores(if (encendido) "values" else "values-night").toMap()
            val fondo = paleta.getValue(
                if (encendido) "fondo_activado" else "fondo_desactivado",
            )
            val pista = reglas(
                "app/src/main/res/color/${if (encendido) "pista_encendida" else "pista_apagada"}.xml",
            )
            val pulgar = reglas(
                "app/src/main/res/color/${if (encendido) "pulgar_encendido" else "pulgar_apagado"}.xml",
            )
            for (marcado in listOf(true, false)) {
                comprobarInterruptor(paleta, fondo, pista, pulgar, marcado, "encendido=$encendido")
            }
        }
    }

    @Test
    fun barraContrastaEnLosCuatroFondos() {
        val diseno = File(raiz(), "app/src/main/res/layout/activity_main.xml").readText()
        val raizTag = Regex("""<[A-Za-z]+[^>]*android:id="@\+id/raiz"[^>]*>""")
            .find(diseno)?.groupValues[0] ?: ""
        assertTrue("falta la raíz", raizTag.isNotEmpty())
        assertFalse("la raíz no lleva color propio", "android:background" in raizTag)
        val despuesDeRaiz = diseno.substring(
            diseno.indexOf(raizTag) + raizTag.length,
            diseno.indexOf("""android:id="@+id/barra""""),
        )
        assertTrue(
            "FondoEstado va directamente detrás de todo",
            Regex("""^\s*<com\.miguelcinsfran\.interruptorlector\.FondoEstado""")
                .containsMatchIn(despuesDeRaiz),
        )
        val fondoTag = Regex("""<com\.miguelcinsfran\.interruptorlector\.FondoEstado[^>]*>""")
            .find(diseno)?.groupValues[0] ?: ""
        assertTrue(
            "FondoEstado cubre toda la pantalla",
            """android:layout_width="match_parent"""" in fondoTag &&
                """android:layout_height="match_parent"""" in fondoTag,
        )
        assertTrue(
            "FondoEstado va detrás de la barra",
            diseno.indexOf("FondoEstado") < diseno.indexOf("""android:id="@+id/barra""""),
        )
        val activa = dibujo("pestana_activa")
        val inactiva = dibujo("pestana_inactiva")
        assertTrue("la elegida es una pastilla rellena", "<solid" in activa)
        assertTrue("<stroke" in inactiva)
        assertFalse("<solid" in inactiva)
        for ((tema, esperado) in listOf("values" to CLARO, "values-night" to OSCURO)) {
            val colores = leerColores(tema).toMap()
            for (encendido in listOf(true, false)) {
                val caso = "$tema encendido=$encendido"
                val desde = if (encendido) 0 else 5
                val nombreFondo = esperado[desde].first
                val nombreTexto = esperado[desde + 2].first
                val nombreBoton = esperado[desde + 3].first
                val nombreTextoBoton = esperado[desde + 4].first
                val fondo = colores.getValue(nombreFondo)
                val texto = colores.getValue(nombreTexto)
                val pastilla = colores.getValue(nombreBoton)
                val textoPastilla = colores.getValue(nombreTextoBoton)
                assertTrue(
                    "pastilla contra fondo $caso: ${contraste(pastilla, fondo)}",
                    contraste(pastilla, fondo) >= 3.0,
                )
                assertTrue(
                    "texto de la pastilla $caso: ${contraste(textoPastilla, pastilla)}",
                    contraste(textoPastilla, pastilla) >= 4.5,
                )
                assertTrue(
                    "texto sin elegir $caso: ${contraste(texto, fondo)}",
                    contraste(texto, fondo) >= 4.5,
                )
                assertTrue(
                    "contorno sin elegir $caso: ${contraste(texto, fondo)}",
                    contraste(texto, fondo) >= 3.0,
                )
            }
        }
    }

    @Test
    fun estadosDelInterruptorResuelvenLosSelectores() {
        for (encendido in listOf(true, false)) {
            val paleta = leerColores(if (encendido) "values" else "values-night").toMap()
            val fondo = paleta.getValue(
                if (encendido) "fondo_activado" else "fondo_desactivado",
            )
            val pista = reglas(
                "app/src/main/res/color/${if (encendido) "pista_encendida" else "pista_apagada"}.xml",
            )
            val pulgar = reglas(
                "app/src/main/res/color/${if (encendido) "pulgar_encendido" else "pulgar_apagado"}.xml",
            )
            for (habilitado in listOf(true, false)) {
                for (marcado in listOf(true, false)) {
                    val estados = EstadosInterruptor.estados(
                        habilitado, marcado, STATE_ENABLED, STATE_CHECKED,
                    )
                    val colorPista = paleta.getValue(pista.first { coincide(estados, it) }.color)
                    val colorPulgar = paleta.getValue(pulgar.first { coincide(estados, it) }.color)
                    val caso = "encendido=$encendido habilitado=$habilitado marcado=$marcado"
                    assertEquals(
                        "pista $caso",
                        paleta.getValue(resolver(pista, habilitado, marcado)),
                        colorPista,
                    )
                    assertEquals(
                        "pulgar $caso",
                        paleta.getValue(resolver(pulgar, habilitado, marcado)),
                        colorPulgar,
                    )
                    val alrededor = if (marcado && habilitado) colorPista else fondo
                    assertTrue(
                        "pulgar contra alrededor $caso: ${contraste(colorPulgar, alrededor)}",
                        contraste(colorPulgar, alrededor) >= 3.0,
                    )
                }
            }
        }
    }

    private fun coincide(estados: IntArray, regla: ReglaColor): Boolean {
        val requiere = regla.activo == true && STATE_ENABLED !in estados
        val niega = regla.activo == false && STATE_ENABLED in estados
        val marcadoRequerido = regla.marcado == true && STATE_CHECKED !in estados
        val marcadoNegado = regla.marcado == false && STATE_CHECKED in estados
        return !requiere && !niega && !marcadoRequerido && !marcadoNegado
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
