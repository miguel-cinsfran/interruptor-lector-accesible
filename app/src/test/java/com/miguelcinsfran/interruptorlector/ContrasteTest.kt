package com.miguelcinsfran.interruptorlector

import org.junit.Assert.assertTrue
import org.junit.Test

class ContrasteTest {
    @Test
    fun elControlDelInterruptorSeDistingueDelFondoEnLosCuatroCasos() {
        for (oscuro in listOf(false, true)) {
            for (encendido in listOf(false, true)) {
                val fondo = ColoresEstado.fondo(encendido, oscuro)
                val caso = "oscuro=$oscuro, encendido=$encendido"
                assertTrue(
                    "pista $caso",
                    ColoresEstado.contraste(fondo, ColoresEstado.control(oscuro)) >= 3.0
                )
                assertTrue(
                    "pulgar $caso",
                    ColoresEstado.contraste(fondo, ColoresEstado.pulgar(oscuro)) >= 3.0
                )
            }
        }
    }

    @Test
    fun elTextoSeLeeSobreElFondoEnLosCuatroCasos() {
        for (oscuro in listOf(false, true)) {
            for (encendido in listOf(false, true)) {
                val caso = "oscuro=$oscuro, encendido=$encendido"
                assertTrue(
                    "texto $caso",
                    ColoresEstado.contraste(
                        ColoresEstado.fondo(encendido, oscuro),
                        ColoresEstado.texto(encendido, oscuro)
                    ) >= 4.5
                )
            }
        }
    }
}
