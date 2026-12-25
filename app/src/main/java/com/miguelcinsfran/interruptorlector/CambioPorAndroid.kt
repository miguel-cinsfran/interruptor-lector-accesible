package com.miguelcinsfran.interruptorlector

import android.os.Build

/** Quién cambia el lector: la aplicación con su permiso, o Android a pedido de la aplicación. */
enum class Medio { PERMISO, ANDROID, NINGUNO }

enum class EstadoAtajo { LISTO, FALTA, VARIOS, TECLAS_OCUPADAS }

data class AtajosAndroid(
    val gesto: String?,
    val boton: String?,
    val teclas: String?,
    val porGestos: Boolean,
    val version: Int = Build.VERSION.SDK_INT,
)

object CambioPorAndroid {
    /** La orden que pulsa el atajo de accesibilidad existe desde Android 12. */
    const val VERSION_MINIMA = 31

    fun disponible(version: Int): Boolean = version >= VERSION_MINIMA

    /**
     * Android 16 separó el gesto del botón flotante: navegando por gestos, la orden solo mira
     * el gesto. En Android 15 depende del fabricante, y antes todo iba en el botón.
     */
    fun asignados(atajos: AtajosAndroid): List<String> {
        val gesto = ListaServicios.separar(atajos.gesto)
        val boton = ListaServicios.separar(atajos.boton)
        return when {
            !atajos.porGestos || atajos.version < 35 -> boton
            atajos.version == 35 && gesto.isEmpty() -> boton
            else -> gesto
        }
    }

    fun estado(atajos: AtajosAndroid, lectores: List<String>): EstadoAtajo {
        val asignados = asignados(atajos)
        val lector = asignados.any { uno ->
            lectores.any { ListaServicios.mismoServicio(uno, it) }
        }
        return when {
            !lector -> EstadoAtajo.FALTA
            asignados.size > 1 -> EstadoAtajo.VARIOS
            !AtajoAndroid.estaVacio(atajos.teclas) -> EstadoAtajo.TECLAS_OCUPADAS
            else -> EstadoAtajo.LISTO
        }
    }

    fun medio(
        permiso: Boolean,
        servicioConectado: Boolean,
        atajo: EstadoAtajo,
        version: Int = Build.VERSION.SDK_INT,
    ): Medio = when {
        permiso -> Medio.PERMISO
        disponible(version) && servicioConectado && atajo == EstadoAtajo.LISTO -> Medio.ANDROID
        else -> Medio.NINGUNO
    }

    /**
     * Android solo cambia el lector asignado. Con otro encendido, prendería un segundo lector
     * encima del primero, así que no se le pide nada.
     */
    fun sePuedePedir(asignado: String?, encendidos: List<String>): Boolean =
        asignado != null && encendidos.all { ListaServicios.mismoServicio(it, asignado) }
}
