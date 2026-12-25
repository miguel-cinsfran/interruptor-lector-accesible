package com.miguelcinsfran.interruptorlector

object MensajeCambio {
    enum class Destino { NINGUNO, INICIO, CONFIGURACION }

    fun destino(esGesto: Boolean, logrado: Boolean): Destino = when {
        logrado -> Destino.NINGUNO
        esGesto -> Destino.CONFIGURACION
        else -> Destino.INICIO
    }
}

data class DecisionRevivir(
    val intentar: Boolean,
    val listaIntermedia: String?,
    val listaFinal: String?,
)

object RevivirServicio {
    fun decidir(
        lista: String?,
        atajo: String?,
        propio: String,
        conectado: Boolean,
        yaIntentado: Boolean,
    ): DecisionRevivir {
        if (yaIntentado || conectado || !AtajoAndroid.interruptorActivo(lista, atajo, propio)) {
            return DecisionRevivir(false, null, null)
        }
        return DecisionRevivir(
            intentar = true,
            listaIntermedia = ListaServicios.quitar(lista, propio).lista,
            listaFinal = ListaServicios.encender(lista, propio).lista,
        )
    }
}
