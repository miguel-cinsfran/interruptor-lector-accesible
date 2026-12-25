package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
    fun elFrenoSeCierraAlSoltarOAlCancelar() {
        assertTrue(DecisionFreno.cerrarSi(sueltoTodo = true, cancelar = false))
        assertTrue(DecisionFreno.cerrarSi(sueltoTodo = false, cancelar = true))
        assertTrue(DecisionFreno.cerrarSi(sueltoTodo = true, cancelar = true))
        assertFalse(DecisionFreno.cerrarSi(sueltoTodo = false, cancelar = false))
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
