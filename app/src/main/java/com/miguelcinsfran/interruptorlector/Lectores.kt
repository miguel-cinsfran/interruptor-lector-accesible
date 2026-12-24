package com.miguelcinsfran.interruptorlector

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

data class EstadoLector(
    val lector: Lector?,
    val encendido: Boolean,
    val permiso: Boolean,
    val gestoActivo: Boolean
)

data class CambioLector(
    val pidioEncender: Boolean,
    val logrado: Boolean,
    val encendidoFinal: Boolean
)

class Lectores(private val contexto: Context) {
    private val resolutor = contexto.contentResolver
    private val preferencias = contexto.createDeviceProtectedStorageContext()
        .getSharedPreferences("lector_visto", Context.MODE_PRIVATE)
    private val propio = ComponentName(contexto, ServicioTeclas::class.java).flattenToString()
    private var falloSeguridad = false

    fun permisoConcedido(): Boolean =
        contexto.checkCallingOrSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) ==
            PackageManager.PERMISSION_GRANTED && !falloSeguridad

    fun lectoresInstalados(): List<Lector> {
        val gestor = contexto.getSystemService(AccessibilityManager::class.java) ?: return emptyList()
        val paquetes = contexto.packageManager
        return gestor.installedAccessibilityServiceList
            .filter {
                it.feedbackType and AccessibilityServiceInfo.FEEDBACK_SPOKEN != 0 &&
                    it.capabilities and
                    AccessibilityServiceInfo.CAPABILITY_CAN_REQUEST_TOUCH_EXPLORATION != 0
            }
            .mapNotNull { info ->
                val id = info.id ?: return@mapNotNull null
                val etiqueta = info.getResolveInfo()?.loadLabel(paquetes)?.toString()
                    ?: return@mapNotNull null
                Lector(id, etiqueta)
            }
    }

    fun estado(): EstadoLector {
        val lista = leerLista()
        val instalados = lectoresInstalados()
        val encendidos = instalados.filter { estaEn(it.componente, lista) }
        val elegido = EleccionLector.elegir(
            instalados, encendidos.map { it.componente }, ultimoVisto()
        )
        return EstadoLector(
            lector = elegido,
            encendido = encendidos.isNotEmpty(),
            permiso = permisoConcedido(),
            gestoActivo = estaEn(propio, lista)
        )
    }

    fun guardarUltimoVisto() {
        val encendidos = lectoresInstalados().filter { estaEn(it.componente, leerLista()) }
        val componente = encendidos.firstOrNull()?.componente ?: return
        preferencias.edit().putString(CLAVE_ULTIMO, componente).apply()
    }

    fun cambiarLector(): CambioLector {
        guardarUltimoVisto()
        val lista = leerLista() ?: return CambioLector(true, false, false)
        val instalados = lectoresInstalados()
        val encendidos = instalados.filter { estaEn(it.componente, lista) }
        val elegido = EleccionLector.elegir(
            instalados, encendidos.map { it.componente }, ultimoVisto()
        ) ?: return CambioLector(true, false, false)
        val pidioEncender = encendidos.isEmpty()
        val resultado = if (pidioEncender) {
            ListaServicios.encender(lista, elegido.componente)
        } else {
            ListaServicios.apagar(lista, encendidos.map { it.componente })
        }
        if (!escribir(resultado)) return CambioLector(pidioEncender, false, !pidioEncender)
        val listaFinal = leerLista()
        val encendidoFinal = lectoresInstalados().any { estaEn(it.componente, listaFinal) }
        val logrado = if (pidioEncender) {
            encendidoFinal && estaEn(elegido.componente, listaFinal)
        } else {
            !encendidoFinal
        }
        return CambioLector(pidioEncender, logrado, encendidoFinal)
    }

    fun cambiarGesto(activar: Boolean): Boolean {
        val lista = leerLista() ?: return false
        val resultado = if (activar) {
            ListaServicios.encender(lista, propio)
        } else {
            ListaServicios.quitar(lista, propio)
        }
        return escribir(resultado)
    }

    private fun ultimoVisto(): String? = preferencias.getString(CLAVE_ULTIMO, null)

    private fun leerLista(): String? {
        val valor = try {
            Settings.Secure.getString(resolutor, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        } catch (_: SecurityException) {
            falloSeguridad = true
            return ListaServicios.ajustesSeguros(null, true)
        }
        return ListaServicios.ajustesSeguros(valor, false)
    }

    private fun escribir(resultado: ResultadoLista): Boolean = try {
        Settings.Secure.putString(
            resolutor, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, resultado.lista
        )
        Settings.Secure.putInt(
            resolutor, Settings.Secure.ACCESSIBILITY_ENABLED,
            if (resultado.accesibilidadActiva) 1 else 0
        )
        falloSeguridad = false
        true
    } catch (_: SecurityException) {
        falloSeguridad = true
        false
    }

    private fun estaEn(componente: String, lista: String?): Boolean =
        ListaServicios.separar(lista).any { ListaServicios.mismoServicio(it, componente) }

    companion object {
        private const val CLAVE_ULTIMO = "ultimo_lector"
    }
}
