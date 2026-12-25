package com.miguelcinsfran.interruptorlector

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

class ServicioTeclas : AccessibilityService() {
    private val gesto = Gesto()
    private val manejador = Handler(Looper.getMainLooper())
    private val freno: Freno by lazy {
        FrenoVolumen(SesionMediaVolumen(this) { manejador.post { alRepetir() } })
    }
    private var aviso: Aviso? = null
    private lateinit var estado: EstadoTeclas

    private val completar = Runnable {
        if (!gesto.cumplir()) return@Runnable
        estado.cumplido = true
        cambiarYAvisar()
        programarSilencio()
    }

    private val silencio = Runnable {
        if (!estado.finalizado &&
            DecisionFin.finPorSilencio(estado.cumplido, DecisionFin.SILENCIO_MS)
        ) {
            finalizar(ahora = true)
        }
    }

    private val reponerCada = object : Runnable {
        override fun run() {
            val foto = estado.foto ?: return
            if (estado.finalizado) return
            if (SystemClock.uptimeMillis() - estado.inicio > Volumen.TOPE_MS) {
                finalizar(ahora = true)
                return
            }
            val cambios = reponer(foto)
            if (DecisionRepeticion.porVolumen(cambios, estado.finalizado)) alRepetir()
            if (estado.formado && !estado.finalizado) {
                manejador.postDelayed(this, Volumen.INTERVALO_MS)
            }
        }
    }

    private val reponerFinal = Runnable {
        estado.foto?.let(::reponer)
        estado.foto = null
        freno.cerrar()
        estado.formado = false
        estado.cumplido = false
        estado.finalizado = true
    }

    override fun onCreate() {
        super.onCreate()
        estado = EstadoTeclas(
            manejador, freno, listOf(completar, silencio, reponerCada, reponerFinal),
        )
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val info = serviceInfo
        info.flags = info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        info.eventTypes = 0
        // HyperOS protege de la limpieza de recientes solo si hay feedback; 0 deja morir al servicio.
        // No se pide respuesta hablada para no aparecer entre los lectores de pantalla.
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_HAPTIC
        serviceInfo = info
        conectado = true
        instancia = this
        gesto.reiniciar()
        estado.limpiarTodo()
        aviso?.soltarSonido()
        aviso = Aviso(this).also { it.cargarSonido() }
        Lectores(this).guardarUltimoVisto()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        val ahora = SystemClock.uptimeMillis()
        val respuesta = gesto.evento(
            event.keyCode,
            event.action == KeyEvent.ACTION_DOWN,
            event.eventTime,
            repeticion = event.repeatCount > 0,
        )
        if (respuesta.reiniciado) finalizar(ahora = true)
        if (respuesta.cancelar) finalizar(ahora = true)
        if (respuesta.inicio) {
            if (manejador.hasCallbacks(reponerFinal)) {
                manejador.removeCallbacks(reponerFinal)
                reponerFinal.run()
            }
            estado.foto = fotoDeVolumen()
            estado.inicio = ahora
            estado.finalizado = false
        }
        if (DecisionFreno.abrirSi(respuesta.formado)) freno.abrir()
        if (respuesta.formado) {
            estado.formado = true
            val demora = (respuesta.cumplirEn ?: ahora) - ahora
            manejador.removeCallbacks(completar)
            manejador.postDelayed(completar, maxOf(0L, demora))
            manejador.postDelayed(reponerCada, Volumen.INTERVALO_MS)
        }
        if (respuesta.sueltoTodo && !respuesta.reiniciado) {
            if (estado.cumplido) finalizar(ahora = false)
            else estado.foto = null
        }
        return respuesta.consumir
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        conectado = false
        instancia = null
        estado.limpiarTodo()
        aviso?.soltarSonido()
        Lectores(this).reponerAtajoSiCorresponde()
        return super.onUnbind(intent)
    }

    private fun cambiarYAvisar() {
        val lectores = Lectores(this)
        val alTerminar = { cambio: CambioLector ->
            if (cambio.logrado) probado = true
            aviso?.avisar(DecisionAviso.decidir(cambio.logrado, cambio.encendidoFinal)) ?: Unit
        }
        if (lectores.loCambiaAndroidSolo()) lectores.esperarCambio(alTerminar = alTerminar)
        else lectores.cambiarLector(alTerminar)
    }

    private fun programarSilencio() {
        manejador.removeCallbacks(silencio)
        manejador.postDelayed(silencio, DecisionFin.SILENCIO_MS)
    }

    private fun alRepetir() {
        if (estado.cumplido && !estado.finalizado) programarSilencio()
    }

    private fun finalizar(ahora: Boolean) {
        if (estado.finalizado) return
        estado.finalizado = true
        estado.limpiarTemporizadores()
        if (ahora) reponerFinal.run()
        else manejador.postDelayed(reponerFinal, Volumen.COLA_MS)
    }

    private fun fotoDeVolumen(): FotoVolumen {
        val audio = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return FotoVolumen()
        val volumenes = mutableMapOf<Int, Int>()
        val silenciados = mutableSetOf<Int>()
        for (stream in Volumen.STREAMS) {
            try {
                volumenes[stream] = audio.getStreamVolume(stream)
                if (audio.isStreamMute(stream)) silenciados.add(stream)
            } catch (_: Exception) {
                continue
            }
        }
        return FotoVolumen(volumenes, silenciados)
    }

    private fun reponer(foto: FotoVolumen): Map<Int, Int> {
        if (foto.volumenes.isEmpty()) return emptyMap()
        val audio = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return emptyMap()
        val actuales = mutableMapOf<Int, Int>()
        for (stream in foto.volumenes.keys) {
            try {
                actuales[stream] = audio.getStreamVolume(stream)
            } catch (_: Exception) {
                continue
            }
        }
        for (stream in foto.volumenes.keys) {
            val silenciado = try {
                audio.isStreamMute(stream)
            } catch (_: Exception) {
                continue
            }
            if (DecisionSilencio.hayQueDesilenciar(stream, foto, silenciado)) {
                try {
                    audio.adjustStreamVolume(stream, AudioManager.ADJUST_UNMUTE, 0)
                } catch (_: Exception) {
                    continue
                }
            }
        }
        val cambios = Volumen.valoresAReponer(foto.volumenes, actuales)
        for ((stream, valor) in cambios) {
            try {
                audio.setStreamVolume(stream, valor, 0)
            } catch (_: Exception) {
                continue
            }
        }
        return cambios
    }

    override fun onDestroy() {
        conectado = false
        instancia = null
        estado.limpiarTodo()
        aviso?.soltarSonido()
        aviso?.cerrar()
        aviso = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    companion object {
        @Volatile
        var conectado: Boolean = false
            private set

        /** Si el gesto ya cambió el lector alguna vez desde que arrancó la aplicación. */
        @Volatile
        var probado: Boolean = false
            private set

        private var instancia: ServicioTeclas? = null

        /** Pulsa el atajo de accesibilidad de Android, que cambia el lector asignado. */
        fun pedirCambio(): Boolean =
            CambioPorAndroid.disponible(Build.VERSION.SDK_INT) &&
                instancia?.performGlobalAction(GLOBAL_ACTION_ACCESSIBILITY_BUTTON) == true

        fun apagarse(): Boolean {
            val servicio = instancia ?: return false
            servicio.disableSelf()
            return true
        }
    }
}
