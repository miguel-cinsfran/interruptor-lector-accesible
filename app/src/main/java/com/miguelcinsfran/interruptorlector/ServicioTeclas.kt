package com.miguelcinsfran.interruptorlector

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

class ServicioTeclas : AccessibilityService() {
    private val gesto = Gesto()
    private val manejador = Handler(Looper.getMainLooper())
    private val freno: Freno by lazy { FrenoVolumen(SesionMediaVolumen(this)) }
    private var aviso: Aviso? = null
    private var fotoVolumen: Map<Int, Int>? = null
    private var inicioVolumen = 0L
    private var formado = false
    private var reposicionPendiente = false
    private var restaurarAlFallar = false

    private val completar = Runnable {
        if (gesto.cumplir()) cambiarYAvisar()
    }

    private val reponerCada = object : Runnable {
        override fun run() {
            val foto = fotoVolumen ?: return
            if (SystemClock.uptimeMillis() - inicioVolumen > Volumen.TOPE_MS) {
                freno.cerrar()
                return
            }
            reponer(foto)
            if (formado) manejador.postDelayed(this, Volumen.INTERVALO_MS)
        }
    }

    private val reponerFinal = Runnable {
        reposicionPendiente = false
        fotoVolumen?.let(::reponer)
        fotoVolumen = null
        formado = false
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
        aviso = Aviso(this).also { it.cargarSonido() }
        Lectores(this).guardarUltimoVisto()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.repeatCount > 0) return false
        val ahora = SystemClock.uptimeMillis()
        val respuesta = gesto.evento(
            event.keyCode,
            event.action == KeyEvent.ACTION_DOWN,
            event.eventTime,
        )
        if (respuesta.inicio) {
            val nueva = if (reposicionPendiente) emptyMap() else fotoDeVolumen()
            fotoVolumen = FotoVolumen.decidir(reposicionPendiente, nueva, fotoVolumen)
            if (reposicionPendiente) {
                manejador.removeCallbacks(reponerFinal)
                reposicionPendiente = false
                restaurarAlFallar = true
            }
            inicioVolumen = ahora
        }
        if (DecisionFreno.abrirSi(respuesta.formado)) freno.abrir()
        if (DecisionFreno.cerrarSi(respuesta.sueltoTodo, respuesta.cancelar)) freno.cerrar()
        if (respuesta.formado) {
            formado = true
            val demora = (respuesta.cumplirEn ?: ahora) - ahora
            manejador.removeCallbacks(completar)
            manejador.postDelayed(completar, maxOf(0L, demora))
            manejador.postDelayed(reponerCada, Volumen.INTERVALO_MS)
        }
        if (respuesta.cancelar) {
            manejador.removeCallbacks(completar)
            manejador.removeCallbacks(reponerCada)
        }
        if (respuesta.sueltoTodo) {
            manejador.removeCallbacks(reponerCada)
            if (formado || restaurarAlFallar) {
                formado = false
                restaurarAlFallar = false
                reposicionPendiente = true
                manejador.postDelayed(reponerFinal, Volumen.COLA_MS)
            } else {
                fotoVolumen = null
            }
        }
        return respuesta.consumir
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        conectado = false
        freno.cerrar()
        aviso?.soltarSonido()
        Lectores(this).reponerAtajoSiCorresponde()
        return super.onUnbind(intent)
    }

    private fun cambiarYAvisar() {
        aviso?.avisar(Lectores(this).cambiarLector())
    }

    private fun fotoDeVolumen(): Map<Int, Int> {
        val audio = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return emptyMap()
        return Volumen.STREAMS.toList().mapNotNull { stream ->
            val valor = try {
                audio.getStreamVolume(stream)
            } catch (_: Exception) {
                return@mapNotNull null
            }
            stream to valor
        }.toMap()
    }

    private fun reponer(foto: Map<Int, Int>) {
        if (foto.isEmpty()) return
        val audio = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return
        val actuales = Volumen.STREAMS.toList().mapNotNull { stream ->
            val valor = try {
                audio.getStreamVolume(stream)
            } catch (_: Exception) {
                return@mapNotNull null
            }
            stream to valor
        }.toMap()
        for ((stream, valor) in Volumen.valoresAReponer(foto, actuales)) {
            try {
                audio.setStreamVolume(stream, valor, 0)
            } catch (_: Exception) {
                continue
            }
        }
    }

    override fun onDestroy() {
        conectado = false
        freno.cerrar()
        manejador.removeCallbacksAndMessages(null)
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
    }
}
