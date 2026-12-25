package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GestoTest {
    private val arriba = Teclas.VOLUMEN_ARRIBA
    private val abajo = Teclas.VOLUMEN_ABAJO

    private fun apreton(
        gesto: Gesto,
        primero: Int,
        segundo: Int,
        inicio: Long = 1000L,
        separacion: Long = 20L,
    ): RespuestaTecla {
        val primera = gesto.evento(primero, true, inicio)
        assertTrue(primera.inicio)
        assertFalse(primera.consumir)
        return gesto.evento(segundo, true, inicio + separacion)
    }

    @Test
    fun apretonSeCumpleAlSegundoSinSoltar() {
        val gesto = Gesto()
        val formado = apreton(gesto, arriba, abajo)
        assertTrue(formado.formado)
        assertTrue(formado.consumir)
        assertEquals(2020L, formado.cumplirEn)
        assertTrue(gesto.cumplir())
        assertFalse(gesto.evento(arriba, false, 2021).consumir)
        val ultimo = gesto.evento(abajo, false, 2022)
        assertTrue(ultimo.consumir)
        assertTrue(ultimo.sueltoTodo)
    }

    @Test
    fun soltarA999MsCancela() {
        val gesto = Gesto()
        val formado = apreton(gesto, arriba, abajo, separacion = 0L)
        assertEquals(2000L, formado.cumplirEn)
        val cancelado = gesto.evento(arriba, false, 1999)
        assertTrue(cancelado.cancelar)
        assertFalse(cancelado.consumir)
        assertFalse(gesto.cumplir())
        val ultimo = gesto.evento(abajo, false, 2000)
        assertTrue(ultimo.consumir)
        assertTrue(ultimo.sueltoTodo)
    }

    @Test
    fun segundaTeclaA301MsNoFormaApreton() {
        val gesto = Gesto()
        assertTrue(gesto.evento(arriba, true, 0).inicio)
        val segunda = gesto.evento(abajo, true, 301)
        assertFalse(segunda.formado)
        assertFalse(segunda.consumir)
        assertNull(segunda.cumplirEn)
        assertFalse(gesto.evento(arriba, false, 400).consumir)
        assertTrue(gesto.evento(abajo, false, 401).sueltoTodo)
        assertTrue(apreton(gesto, abajo, arriba, inicio = 1000L, separacion = 10L).formado)
        assertTrue(gesto.cumplir())
    }

    @Test
    fun unaSolaTeclaNoCuenta() {
        for (codigo in listOf(arriba, abajo)) {
            val gesto = Gesto()
            val bajada = gesto.evento(codigo, true, 0)
            assertTrue(bajada.inicio)
            assertFalse(bajada.consumir)
            assertFalse(gesto.evento(codigo, false, 5000).consumir)
            assertFalse(gesto.cumplir())
        }
    }

    @Test
    fun despuesDeCumplirCualquierBajadaEmpiezaGestoNuevo() {
        val gesto = Gesto()
        assertTrue(apreton(gesto, arriba, abajo).formado)
        assertTrue(gesto.cumplir())
        val extra = gesto.evento(arriba, true, 2100)
        assertTrue(extra.inicio)
        assertTrue(extra.reiniciado)
        assertFalse(extra.consumir)
        val segunda = gesto.evento(abajo, true, 2120)
        assertTrue(segunda.formado)
        assertTrue(gesto.cumplir())
    }

    @Test
    fun sinNingunActionUpElGestoSiguienteFuncionaTresVeces() {
        val gesto = Gesto()
        var tiempo = 1000L
        repeat(3) {
            assertTrue(apreton(gesto, arriba, abajo, inicio = tiempo).formado)
            assertTrue(gesto.cumplir())
            val nueva = gesto.evento(arriba, true, tiempo + 1100)
            assertTrue(nueva.inicio)
            assertTrue(nueva.reiniciado)
            assertFalse(nueva.consumir)
            assertTrue(gesto.evento(abajo, true, tiempo + 1120).formado)
            assertTrue(gesto.cumplir())
            tiempo += 2200L
        }
    }

    @Test
    fun conUnSoloActionUpRecibidoElGestoSiguienteFunciona() {
        val gesto = Gesto()
        assertTrue(apreton(gesto, arriba, abajo).formado)
        assertTrue(gesto.cumplir())
        assertFalse(gesto.evento(arriba, false, 2021).sueltoTodo)
        val nueva = gesto.evento(arriba, true, 2100)
        assertTrue(nueva.inicio)
        assertTrue(nueva.reiniciado)
        assertTrue(gesto.evento(abajo, true, 2120).formado)
        assertTrue(gesto.cumplir())
    }

    @Test
    fun gestoViejoNoDejaFoto() {
        val gesto = Gesto()
        assertTrue(apreton(gesto, arriba, abajo).formado)
        val vencido = gesto.evento(arriba, true, 1000L + Volumen.TOPE_MS + 1)
        assertTrue(vencido.inicio)
        assertTrue(vencido.reiniciado)
        val vieja = mapOf(3 to 9)
        val nueva = mapOf(3 to 12)
        assertEquals(nueva, DecisionEstado.fotoAlEmpezar(true, true, vieja, nueva))
        assertEquals(nueva, DecisionEstado.fotoAlEmpezar(false, false, vieja, nueva))
        assertEquals(vieja, DecisionEstado.fotoAlEmpezar(false, true, vieja, nueva))
    }

    @Test
    fun elSilencioSoloCierraDespuesDeCumplirse() {
        assertFalse(DecisionFin.finPorSilencio(false, 1000L))
        assertFalse(DecisionFin.finPorSilencio(true, DecisionFin.SILENCIO_MS - 1))
        assertTrue(DecisionFin.finPorSilencio(true, DecisionFin.SILENCIO_MS))
    }

    @Test
    fun primeraNuncaSeConsumeYSegundaSiEnLosDosOrdenes() {
        for ((primero, segundo) in listOf(arriba to abajo, abajo to arriba)) {
            val gesto = Gesto()
            assertFalse(gesto.evento(primero, true, 1000).consumir)
            val segunda = gesto.evento(segundo, true, 1020)
            assertTrue(segunda.consumir)
            assertTrue(gesto.cumplir())
            assertFalse(gesto.evento(primero, false, 2100).consumir)
            assertTrue(gesto.evento(segundo, false, 2101).consumir)
        }
    }

    @Test
    fun elSoltarConsumidoEsElDeLaSegundaEnLosDosOrdenes() {
        for ((primero, segundo) in listOf(arriba to abajo, abajo to arriba)) {
            for (primeroPrimero in listOf(true, false)) {
                val gesto = Gesto()
                apreton(gesto, primero, segundo)
                assertTrue(gesto.cumplir())
                val (a, b) = if (primeroPrimero) {
                    listOf(primero, segundo)
                } else {
                    listOf(segundo, primero)
                }
                assertEquals(primero != a, gesto.evento(a, false, 2100).consumir)
                val ultimo = gesto.evento(b, false, 2101)
                assertEquals(primero != b, ultimo.consumir)
                assertTrue(ultimo.sueltoTodo)
            }
        }
    }

    @Test
    fun trasCancelarNoCuentaHastaSoltarLasDos() {
        val gesto = Gesto()
        assertTrue(apreton(gesto, arriba, abajo, inicio = 1000, separacion = 20).formado)
        val suelta = gesto.evento(arriba, false, 1500)
        assertTrue(suelta.cancelar)
        val rebaja = gesto.evento(arriba, true, 1600)
        assertFalse(rebaja.inicio)
        assertFalse(rebaja.formado)
        assertFalse(rebaja.consumir)
        assertFalse(gesto.cumplir())
        assertFalse(gesto.evento(arriba, false, 2100).consumir)
        assertTrue(gesto.evento(abajo, false, 2101).sueltoTodo)
        assertTrue(apreton(gesto, arriba, abajo, inicio = 3000).formado)
        assertTrue(gesto.cumplir())
    }

    @Test
    fun lasRepeticionesNoCuentan() {
        val gesto = Gesto()
        assertTrue(gesto.evento(arriba, true, 0).inicio)
        val repeticion = gesto.evento(abajo, true, 50, repeticion = true)
        assertFalse(repeticion.consumir)
        assertFalse(repeticion.formado)
        assertFalse(gesto.cumplir())
    }
}
