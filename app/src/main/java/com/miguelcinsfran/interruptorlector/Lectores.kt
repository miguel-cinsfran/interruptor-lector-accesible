package com.miguelcinsfran.interruptorlector

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

data class EstadoLector(
    val lector: Lector?,
    val elegido: Lector?,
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
    private val manejador = Handler(Looper.getMainLooper())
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
        val enUso = EleccionLector.enUso(
            instalados, encendidos.map { it.componente }, ultimoVisto(), elegidoGuardado(),
        )
        val elegido = EleccionLector.elegir(
            instalados, encendidos.map { it.componente }, ultimoVisto(), elegidoGuardado(),
        )
        return EstadoLector(
            lector = enUso,
            elegido = elegido,
            encendido = encendidos.isNotEmpty(),
            permiso = permisoConcedido(),
            gestoActivo = AtajoAndroid.interruptorActivo(lista, leerAtajo(), propio)
        )
    }

    fun listaActual(): String? = leerLista()
    fun atajoActual(): String? = leerAtajo()
    fun componentePropio(): String = propio

    fun revivirServicio(decision: DecisionRevivir, alTerminar: (Boolean) -> Unit) {
        if (!decision.intentar) return
        if (!escribir(ListaServicios.restaurar(decision.listaIntermedia))) {
            alTerminar(false)
            return
        }
        var terminado = false
        val observador = object : ContentObserver(manejador) {
            override fun onChange(selfChange: Boolean) {
                if (terminado || leerLista() != decision.listaIntermedia) return
                terminado = true
                resolutor.unregisterContentObserver(this)
                manejador.postDelayed({
                    alTerminar(escribir(ListaServicios.restaurar(decision.listaFinal)))
                }, 250L)
            }
        }
        resolutor.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES),
            false, observador,
        )
        manejador.postDelayed({
            if (terminado) return@postDelayed
            terminado = true
            resolutor.unregisterContentObserver(observador)
            escribir(ListaServicios.restaurar(decision.listaFinal))
            alTerminar(false)
        }, 1500L)
    }

    fun elegidoGuardado(): String? = preferencias.getString(CLAVE_ELEGIDO, null)

    fun elegirLector(componente: String) {
        preferencias.edit().putString(CLAVE_ELEGIDO, componente).apply()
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
            instalados, encendidos.map { it.componente }, ultimoVisto(), elegidoGuardado(),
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

    fun activarGesto(): Boolean {
        val lista = leerLista() ?: return false
        val decision = AtajoAndroid.activar(
            lista, leerAtajo(), guardadoSiExiste(), propio,
        )
        val agregado = escribir(ResultadoLista(decision.lista, decision.accesibilidadActiva)) &&
            estaEn(propio, leerLista())
        if (!agregado) return false
        if (decision.guardarNuevo) guardarAtajo(decision.guardado)
        if (escribirAtajo(decision.atajoFinal)) return true
        escribir(ListaServicios.restaurar(decision.listaOriginal))
        if (decision.guardarNuevo) restaurarGuardado(decision)
        return false
    }

    fun desactivarGesto(): Boolean {
        val repuesto = AtajoAndroid.reponer(leerAtajo(), guardadoSiExiste())
        if (!escribirAtajo(repuesto)) return false
        val lista = leerLista() ?: return false
        if (!escribir(ListaServicios.quitar(lista, propio))) return false
        borrarGuardadoAtajo()
        return true
    }

    fun reponerAtajoSiCorresponde() {
        if (!preferencias.getBoolean(CLAVE_ATAJO_GUARDADO, false)) return
        if (estaEn(propio, leerLista())) return
        val actual = leerAtajo()
        val repuesto = AtajoAndroid.reponer(actual, guardadoSiExiste())
        if (escribirAtajo(repuesto)) borrarGuardadoAtajo()
    }

    private fun ultimoVisto(): String? = preferencias.getString(CLAVE_ULTIMO, null)

    private fun guardadoSiExiste(): String? =
        if (preferencias.getBoolean(CLAVE_ATAJO_GUARDADO, false)) {
            preferencias.getString(CLAVE_ATAJO, null)
        } else {
            null
        }

    private fun guardarAtajo(valor: String?) {
        preferencias.edit()
            .putBoolean(CLAVE_ATAJO_GUARDADO, true)
            .putString(CLAVE_ATAJO, valor)
            .apply()
    }

    private fun restaurarGuardado(decision: DecisionActivar) {
        if (decision.guardabaAntes) guardarAtajo(decision.guardadoAnterior)
        else borrarGuardadoAtajo()
    }

    private fun borrarGuardadoAtajo() {
        preferencias.edit().remove(CLAVE_ATAJO_GUARDADO).remove(CLAVE_ATAJO).apply()
    }

    private fun leerAtajo(): String? = try {
        Settings.Secure.getString(resolutor, AtajoAndroid.CLAVE)
    } catch (_: SecurityException) {
        falloSeguridad = true
        null
    }

    private fun escribirAtajo(valor: String?): Boolean = try {
        Settings.Secure.putString(resolutor, AtajoAndroid.CLAVE, valor)
        true
    } catch (_: SecurityException) {
        falloSeguridad = true
        false
    }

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
        private const val CLAVE_ELEGIDO = "lector_elegido"
        private const val CLAVE_ATAJO = "atajo_android"
        private const val CLAVE_ATAJO_GUARDADO = "atajo_android_guardado"
    }
}
