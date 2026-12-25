package com.miguelcinsfran.interruptorlector

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityManager

data class EstadoLector(
    val lector: Lector?,
    val elegido: Lector?,
    val encendido: Boolean,
    val permiso: Boolean,
    val gestoActivo: Boolean,
    val medio: Medio,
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
        val permiso = permisoConcedido()
        val medio = medio()
        // Sin permiso, el que se enciende es el asignado en Android y no el elegido aquí.
        val lector = if (medio == Medio.ANDROID && encendidos.isEmpty()) {
            lectorAsignado(instalados) ?: enUso
        } else {
            enUso
        }
        return EstadoLector(
            lector = lector,
            elegido = elegido,
            encendido = encendidos.isNotEmpty(),
            permiso = permiso,
            gestoActivo = if (permiso) {
                AtajoAndroid.interruptorActivo(lista, leerAtajo(), propio)
            } else {
                estaEn(propio, lista)
            },
            medio = medio,
        )
    }

    fun servicioEncendido(): Boolean = estaEn(propio, leerLista())

    fun atajosAndroid(): AtajosAndroid = AtajosAndroid(
        gesto = leerPublico("accessibility_gesture_targets"),
        boton = leerPublico("accessibility_button_targets"),
        teclas = leerPublico(AtajoAndroid.CLAVE),
        porGestos = leerPublico("navigation_mode") == "2",
    )

    fun estadoAtajo(): EstadoAtajo =
        CambioPorAndroid.estado(atajosAndroid(), lectoresInstalados().map { it.componente })

    fun medio(): Medio =
        CambioPorAndroid.medio(permisoConcedido(), ServicioTeclas.conectado, estadoAtajo())

    /** Con las teclas asignadas también en Android, él cambia el lector y aquí sería la segunda vez. */
    fun loCambiaAndroidSolo(): Boolean =
        !permisoConcedido() && !AtajoAndroid.estaVacio(atajosAndroid().teclas)

    private fun lectorAsignado(instalados: List<Lector>): Lector? {
        val asignado = CambioPorAndroid.asignados(atajosAndroid()).singleOrNull() ?: return null
        return instalados.firstOrNull { ListaServicios.mismoServicio(it.componente, asignado) }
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

    fun cambiarLector(alTerminar: (CambioLector) -> Unit) {
        if (permisoConcedido()) {
            val cambio = cambiarConPermiso()
            if (cambio.logrado || permisoConcedido()) {
                alTerminar(cambio)
                return
            }
        }
        pedirAAndroid(alTerminar)
    }

    private fun pedirAAndroid(alTerminar: (CambioLector) -> Unit) {
        val instalados = lectoresInstalados()
        val encendidos = encendidosAhora(instalados)
        val antes = encendidos.isNotEmpty()
        val pedido = medio() == Medio.ANDROID &&
            CambioPorAndroid.sePuedePedir(lectorAsignado(instalados)?.componente, encendidos) &&
            ServicioTeclas.pedirCambio()
        if (!pedido) {
            alTerminar(CambioLector(!antes, false, antes))
            return
        }
        esperarCambio(antes, alTerminar)
    }

    /** Android cambia el lector un momento después del pedido, o no lo cambia. */
    fun esperarCambio(
        antes: Boolean = encendidosAhora(lectoresInstalados()).isNotEmpty(),
        alTerminar: (CambioLector) -> Unit,
    ) {
        val instalados = lectoresInstalados()
        val limite = SystemClock.uptimeMillis() + ESPERA_ANDROID_MS
        manejador.post(object : Runnable {
            override fun run() {
                val ahora = encendidosAhora(instalados).isNotEmpty()
                if (ahora != antes || SystemClock.uptimeMillis() >= limite) {
                    alTerminar(CambioLector(!antes, ahora != antes, ahora))
                } else {
                    manejador.postDelayed(this, 50L)
                }
            }
        })
    }

    private fun encendidosAhora(instalados: List<Lector>): List<String> {
        val lista = leerLista()
        return instalados.map { it.componente }.filter { estaEn(it, lista) }
    }

    private fun cambiarConPermiso(): CambioLector {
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

    private fun leerPublico(clave: String): String? = try {
        Settings.Secure.getString(resolutor, clave)
    } catch (_: SecurityException) {
        null
    }

    fun guiaVista(): Boolean = preferencias.getBoolean(CLAVE_GUIA, false)

    fun marcarGuiaVista() {
        preferencias.edit().putBoolean(CLAVE_GUIA, true).apply()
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
        private const val ESPERA_ANDROID_MS = 2000L
        private const val CLAVE_GUIA = "guia_vista"
        private const val CLAVE_ULTIMO = "ultimo_lector"
        private const val CLAVE_ELEGIDO = "lector_elegido"
        private const val CLAVE_ATAJO = "atajo_android"
        private const val CLAVE_ATAJO_GUARDADO = "atajo_android_guardado"
    }
}
