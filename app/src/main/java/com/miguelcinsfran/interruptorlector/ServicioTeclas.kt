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
    private var aviso: Aviso? = null
    private var fotoVolumen: Map<Int, Int>? = null
    private var inicioVolumen = 0L
    private var formado = false

    private val completar = Runnable {
        if (gesto.cumplir()) cambiarYAvisar()
    }

    private val reponerCada = object : Runnable {
        override fun run() {
            val foto = fotoVolumen ?: return
            if (SystemClock.uptimeMillis() - inicioVolumen > Volumen.TOPE_MS) return
            reponer(foto)
            if (formado) manejador.postDelayed(this, Volumen.INTERVALO_MS)
        }
    }

    private val reponerFinal = Runnable {
        fotoVolumen?.let(::reponer)
        fotoVolumen = null
        formado = false
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        val info = serviceInfo
        info.flags = info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        info.eventTypes = 0
        info.feedbackType = 0
        serviceInfo = info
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
            fotoVolumen = fotoDeVolumen()
            inicioVolumen = ahora
        }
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
            if (formado) {
                formado = false
                manejador.postDelayed(reponerFinal, Volumen.COLA_MS)
            } else {
                fotoVolumen = null
            }
        }
        return respuesta.consumir
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        Lectores(this).reponerAtajoSiCorresponde()
        return super.onUnbind(intent)
    }

    private fun cambiarYAvisar() {
        val cambio = Lectores(this).cambiarLector()
        aviso?.cerrar()
        val nuevo = Aviso(this)
        aviso = nuevo
        nuevo.avisar(cambio)
    }

    private fun fotoDeVolumen(): Map<Int, Int> {
        val audio = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return emptyMap()
        return Volumen.STREAMS.associateWith { stream ->
            try {
                audio.getStreamVolume(stream)
            } catch (_: Exception) {
                0
            }
        }
    }

    private fun reponer(foto: Map<Int, Int>) {
        if (foto.isEmpty()) return
        val audio = getSystemService(AUDIO_SERVICE) as? AudioManager ?: return
        val actuales = Volumen.STREAMS.associateWith { stream ->
            try {
                audio.getStreamVolume(stream)
            } catch (_: Exception) {
                return@associateWith foto.getValue(stream)
            }
        }
        for ((stream, valor) in Volumen.valoresAReponer(foto, actuales)) {
            try {
                audio.setStreamVolume(stream, valor, 0)
            } catch (_: Exception) {
                continue
            }
        }
    }

    override fun onDestroy() {
        manejador.removeCallbacksAndMessages(null)
        aviso?.cerrar()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
}
