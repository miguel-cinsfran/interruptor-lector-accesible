package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun apretonSeCumpleSinSoltar() {
        val gesto = Gesto()
        val formado = apreton(gesto, arriba, abajo)
        assertTrue(formado.formado)
        assertTrue(formado.consumir)
        assertEquals(1020L + Teclas.DURACION_MS, formado.cumplirEn)
        assertTrue(gesto.cumplir())
        assertFalse(gesto.evento(arriba, false, 2021).consumir)
        val ultimo = gesto.evento(abajo, false, 2022)
        assertTrue(ultimo.consumir)
        assertTrue(ultimo.sueltoTodo)
    }

    @Test
    fun soltarAntesDeTiempoCancela() {
        val gesto = Gesto()
        val limite = apreton(gesto, arriba, abajo, separacion = 0L).cumplirEn!!
        val cancelado = gesto.evento(arriba, false, limite - 1)
        assertTrue(cancelado.cancelar)
        assertFalse(cancelado.consumir)
        assertFalse(gesto.cumplir())
        val ultimo = gesto.evento(abajo, false, limite)
        assertTrue(ultimo.consumir)
        assertTrue(ultimo.sueltoTodo)
    }

    @Test
    fun alcanzaConLoQueSeSostieneDeVerdad() {
        // Apretones medidos en un teléfono real que con un segundo entero no llegaban.
        for (sostenido in listOf(864L, 931L)) {
            val formado = apreton(Gesto(), arriba, abajo, separacion = 0L)
            assertTrue(formado.cumplirEn!! < 1000L + sostenido)
        }
    }

    @Test
    fun laSegundaTeclaPuedeLlegarTardeEnLosDosOrdenes() {
        for ((primero, segundo) in listOf(arriba to abajo, abajo to arriba)) {
            for (separacion in listOf(0L, 212L, 301L, 3000L, Volumen.TOPE_MS)) {
                val gesto = Gesto()
                val formado = apreton(gesto, primero, segundo, separacion = separacion)
                assertTrue("separación $separacion", formado.formado)
                assertTrue(formado.consumir)
                assertEquals(1000L + separacion + Teclas.DURACION_MS, formado.cumplirEn)
                assertTrue(gesto.cumplir())
            }
        }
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
    fun siSeResbalaUnaTeclaSeRetomaSinSoltarLaOtra() {
        for ((resbala, queda) in listOf(arriba to abajo, abajo to arriba)) {
            val gesto = Gesto()
            assertTrue(apreton(gesto, arriba, abajo).formado)
            assertTrue(gesto.evento(resbala, false, 1300).cancelar)
            assertFalse(gesto.cumplir())
            val vuelve = gesto.evento(resbala, true, 1400)
            assertTrue(vuelve.inicio)
            assertTrue(vuelve.formado)
            assertTrue(vuelve.consumir)
            assertEquals(1400L + Teclas.DURACION_MS, vuelve.cumplirEn)
            assertTrue(gesto.cumplir())
            assertTrue(gesto.evento(resbala, false, 2500).consumir)
            val ultimo = gesto.evento(queda, false, 2501)
            assertEquals(queda == abajo, ultimo.consumir)
            assertTrue(ultimo.sueltoTodo)
        }
    }

    @Test
    fun sostenerSinSoltarCambiaUnaSolaVez() {
        val gesto = Gesto()
        apreton(gesto, arriba, abajo)
        assertTrue(gesto.cumplir())
        assertFalse(gesto.cumplir())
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
