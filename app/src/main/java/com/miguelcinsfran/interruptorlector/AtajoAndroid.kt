package com.miguelcinsfran.interruptorlector

data class DecisionActivar(
    val lista: String,
    val accesibilidadActiva: Boolean,
    val guardado: String?,
    val guardarNuevo: Boolean,
    val atajoFinal: String,
    val listaOriginal: String?,
    val atajoOriginal: String?,
    val guardadoAnterior: String? = null,
    val guardabaAntes: Boolean = false,
)

object AtajoAndroid {
    const val CLAVE = "accessibility_shortcut_target_service"

    fun estaVacio(valor: String?): Boolean = ListaServicios.separar(valor).isEmpty()

    fun activar(
        listaActual: String?,
        atajoActual: String?,
        guardado: String?,
        servicio: String,
    ): DecisionActivar {
        val resultado = ListaServicios.encender(listaActual, servicio)
        val guardabaAntes = guardado != null
        return DecisionActivar(
            lista = resultado.lista,
            accesibilidadActiva = resultado.accesibilidadActiva,
            guardado = if (!estaVacio(atajoActual)) atajoActual else guardado,
            guardarNuevo = !estaVacio(atajoActual) || !guardabaAntes,
            atajoFinal = "",
            listaOriginal = listaActual,
            atajoOriginal = atajoActual,
            guardadoAnterior = guardado,
            guardabaAntes = guardabaAntes,
        )
    }

    fun reponer(atajoActual: String?, guardado: String?): String? =
        if (estaVacio(atajoActual)) guardado else atajoActual

    fun interruptorActivo(lista: String?, atajo: String?, servicio: String): Boolean =
        estaVacio(atajo) && ListaServicios.separar(lista).any {
            ListaServicios.mismoServicio(it, servicio)
        }
}
