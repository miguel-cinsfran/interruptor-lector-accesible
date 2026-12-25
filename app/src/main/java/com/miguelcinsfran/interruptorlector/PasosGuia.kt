package com.miguelcinsfran.interruptorlector

enum class PasoGuia { BIENVENIDA, SERVICIO, ATAJO, BATERIA, PRUEBA }

data class SituacionGuia(
    val servicio: Boolean,
    val atajo: EstadoAtajo,
    val bateria: Boolean,
    val probado: Boolean,
)

object PasosGuia {
    val TODOS: List<PasoGuia> = PasoGuia.entries

    fun hecho(paso: PasoGuia, situacion: SituacionGuia): Boolean = when (paso) {
        PasoGuia.BIENVENIDA -> true
        PasoGuia.SERVICIO -> situacion.servicio
        PasoGuia.ATAJO -> situacion.atajo == EstadoAtajo.LISTO
        PasoGuia.BATERIA -> situacion.bateria
        PasoGuia.PRUEBA -> situacion.probado
    }

    fun siguiente(paso: PasoGuia): PasoGuia? = TODOS.getOrNull(paso.ordinal + 1)
    fun anterior(paso: PasoGuia): PasoGuia? = TODOS.getOrNull(paso.ordinal - 1)

    /** Un doble toque sin querer saltaría un paso sin que la persona se entere. */
    fun aceptaToque(ahora: Long, ultimoCambio: Long): Boolean = ahora - ultimoCambio >= 600L

    /** Se muestra sola una vez. Después queda en Configuración. */
    fun abrirSola(yaVista: Boolean, version: Int): Boolean =
        !yaVista && CambioPorAndroid.disponible(version)
}
