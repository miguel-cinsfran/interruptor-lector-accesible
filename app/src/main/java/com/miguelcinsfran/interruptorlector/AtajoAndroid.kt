package com.miguelcinsfran.interruptorlector

data class DecisionActivar(
    val lista: String,
    val accesibilidadActiva: Boolean,
    val guardado: String?,
    val guardarNuevo: Boolean,
    val atajoFinal: String,
    val listaOriginal: String?,
    val atajoOriginal: String?,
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
        return DecisionActivar(
            lista = resultado.lista,
            accesibilidadActiva = resultado.accesibilidadActiva,
            guardado = guardado ?: atajoActual,
            guardarNuevo = guardado == null,
            atajoFinal = "",
            listaOriginal = listaActual,
            atajoOriginal = atajoActual,
        )
    }

    fun reponer(atajoActual: String?, guardado: String?): String? =
        if (estaVacio(atajoActual) && guardado != null) guardado else atajoActual

    fun interruptorActivo(lista: String?, atajo: String?, servicio: String): Boolean =
        estaVacio(atajo) && ListaServicios.separar(lista).any {
            ListaServicios.mismoServicio(it, servicio)
        }
}
