package com.miguelcinsfran.interruptorlector

import android.content.Context
import android.media.AudioAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener

class Aviso(private val contexto: Context) {
    private var voz: TextToSpeech? = null
    private var pendiente: String? = null

    fun avisar(cambio: CambioLector) {
        if (cambio.logrado) vibrar(if (cambio.encendidoFinal) 1 else 2)
        val mensaje = when {
            !cambio.logrado -> contexto.getString(R.string.voz_fallo)
            cambio.encendidoFinal -> contexto.getString(R.string.voz_encendido)
            else -> contexto.getString(R.string.voz_apagado)
        }
        hablar(mensaje)
    }

    fun cerrar() {
        voz?.shutdown()
        voz = null
        pendiente = null
    }

    private fun vibrar(pulsos: Int) {
        val vibrador = contexto.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator ?: return
        if (!vibrador.hasVibrator()) return
        val efecto = if (pulsos == 1) {
            VibrationEffect.createOneShot(120L, VibrationEffect.DEFAULT_AMPLITUDE)
        } else {
            VibrationEffect.createWaveform(longArrayOf(0, 120, 120, 120), -1)
        }
        vibrador.vibrate(efecto)
    }

    private fun hablar(mensaje: String) {
        val existente = voz
        if (existente != null) {
            preparar(existente, mensaje)
            return
        }
        pendiente = mensaje
        try {
            voz = TextToSpeech(contexto) { estado ->
                val activa = voz
                val texto = pendiente
                if (estado == TextToSpeech.SUCCESS && activa != null && texto != null) {
                    pendiente = null
                    preparar(activa, texto)
                } else {
                    cerrar()
                }
            }
        } catch (_: Exception) {
            cerrar()
        }
    }

    private fun preparar(tts: TextToSpeech, mensaje: String) {
        val atributos = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
            .build()
        tts.setAudioAttributes(atributos)
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) { cerrar() }
            override fun onError(utteranceId: String?) { cerrar() }
        })
        tts.speak(mensaje, TextToSpeech.QUEUE_FLUSH, null, "aviso")
    }
}
