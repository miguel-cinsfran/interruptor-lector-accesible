package com.miguelcinsfran.interruptorlector

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener

data class AvisoDecidido(val pulsos: Int, val mensaje: String?)

object DecisionAviso {
    fun decidir(logrado: Boolean, encendido: Boolean): AvisoDecidido = when {
        !logrado -> AvisoDecidido(0, "No se pudo cambiar el lector")
        encendido -> AvisoDecidido(1, null)
        else -> AvisoDecidido(2, null)
    }
}

class Aviso(private val contexto: Context) {
    private val manejador = Handler(Looper.getMainLooper())
    private var voz: TextToSpeech? = null
    private var pendiente: String? = null
    private var cerrado = false

    fun avisar(cambio: CambioLector) {
        val decidido = DecisionAviso.decidir(cambio.logrado, cambio.encendidoFinal)
        if (decidido.pulsos > 0) vibrar(decidido.pulsos)
        if (decidido.mensaje != null) hablar(decidido.mensaje)
    }

    fun cerrar() {
        cerrado = true
        manejador.post { cerrarVoz() }
    }

    private fun cerrarVoz() {
        voz?.shutdown()
        voz = null
        pendiente = null
    }

    private fun hablar(mensaje: String) {
        if (cerrado) return
        val existente = voz
        if (existente != null) {
            preparar(existente, mensaje)
            return
        }
        pendiente = mensaje
        try {
            voz = TextToSpeech(contexto) { estado ->
                manejador.post {
                    if (cerrado) {
                        cerrarVoz()
                        return@post
                    }
                    val activa = voz
                    val texto = pendiente
                    if (estado == TextToSpeech.SUCCESS && activa != null && texto != null) {
                        pendiente = null
                        preparar(activa, texto)
                    } else {
                        cerrarVoz()
                    }
                }
            }
        } catch (_: Exception) {
            cerrarVoz()
        }
    }

    private fun preparar(tts: TextToSpeech, mensaje: String) {
        val atributos = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
            .build()
        tts.setAudioAttributes(atributos)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) {
                manejador.post { cerrarVoz() }
            }
            override fun onError(utteranceId: String?) {
                manejador.post { cerrarVoz() }
            }
        })
        if (tts.speak(mensaje, TextToSpeech.QUEUE_FLUSH, null, "aviso") != TextToSpeech.SUCCESS) {
            cerrarVoz()
        }
    }

    private fun vibrar(pulsos: Int) {
        val vibrador = contexto.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (!vibrador.hasVibrator()) return
        val efecto = if (pulsos == 1) {
            VibrationEffect.createOneShot(120L, VibrationEffect.DEFAULT_AMPLITUDE)
        } else {
            VibrationEffect.createWaveform(longArrayOf(0, 120, 120, 120), -1)
        }
        val audio = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val atributos = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_ACCESSIBILITY)
                .build()
            vibrador.vibrate(efecto, atributos)
        } else {
            vibrador.vibrate(efecto, audio)
        }
    }
}
