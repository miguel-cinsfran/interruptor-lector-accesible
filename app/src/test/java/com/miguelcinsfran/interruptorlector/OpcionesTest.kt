package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertEquals
import org.junit.Test

class OpcionesTest {
    private val primero = Lector("paq.a/.A", "Lector A")
    private val segundo = Lector("paq.b/.B", "Lector B")

    @Test
    fun sinListaMostradaSeRecrea() {
        assertEquals(
            DecisionOpciones.Accion.RECREAR,
            DecisionOpciones.decidir(null, listOf(primero), null, primero.componente),
        )
    }

    @Test
    fun siCambioLaListaSeRecrea() {
        assertEquals(
            DecisionOpciones.Accion.RECREAR,
            DecisionOpciones.decidir(
                listOf(primero), listOf(primero, segundo),
                primero.componente, primero.componente,
            ),
        )
    }

    @Test
    fun siSoloCambioElMarcadoNoSeRecrea() {
        assertEquals(
            DecisionOpciones.Accion.ACTUALIZAR_MARCADO,
            DecisionOpciones.decidir(
                listOf(primero, segundo), listOf(primero, segundo),
                primero.componente, segundo.componente,
            ),
        )
    }

    @Test
    fun sinCambiosNoSeHaceNada() {
        assertEquals(
            DecisionOpciones.Accion.NADA,
            DecisionOpciones.decidir(
                listOf(primero, segundo), listOf(primero, segundo),
                segundo.componente, segundo.componente,
            ),
        )
    }

    @Test
    fun elFalloDelGestoVaAConfiguracionYElDelBotonAInicio() {
        assertEquals(MensajeCambio.Destino.INICIO, MensajeCambio.destino(false, false))
        assertEquals(MensajeCambio.Destino.CONFIGURACION, MensajeCambio.destino(true, false))
        assertEquals(MensajeCambio.Destino.NINGUNO, MensajeCambio.destino(false, true))
        assertEquals(MensajeCambio.Destino.NINGUNO, MensajeCambio.destino(true, true))
    }
}
