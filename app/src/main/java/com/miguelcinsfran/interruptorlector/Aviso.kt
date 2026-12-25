package com.miguelcinsfran.interruptorlector

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener

data class AvisoDecidido(val pulsos: Int, val golpes: Int, val hablar: Boolean)

object DecisionAviso {
    fun decidir(logrado: Boolean, encendido: Boolean): AvisoDecidido = when {
        !logrado -> AvisoDecidido(0, 0, true)
        encendido -> AvisoDecidido(1, 1, false)
        else -> AvisoDecidido(2, 2, false)
    }

    fun textosDelFallo(medio: Medio, version: Int = Build.VERSION.SDK_INT): List<Int> =
        if (medio != Medio.NINGUNO) listOf(R.string.voz_fallo)
        else listOf(R.string.voz_fallo, loQueFalta(version))

    fun loQueFalta(version: Int = Build.VERSION.SDK_INT): Int =
        if (CambioPorAndroid.disponible(version)) R.string.falta_preparar
        else R.string.sin_permiso
}

class Aviso(private val contexto: Context) {
    private val manejador = Handler(Looper.getMainLooper())
    private var voz: TextToSpeech? = null
    private var pendiente: String? = null
    private var cerrado = false
    private var sonido: SoundPool? = null
    private var idUno = 0
    private var idDos = 0
    private val registro = RegistroCargas()

    fun cargarSonido() {
        if (sonido != null) return
        val atributos = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
            .build()
        val pool = SoundPool.Builder().setMaxStreams(1).setAudioAttributes(atributos).build()
        sonido = pool
        pool.setOnLoadCompleteListener { sonidoPool, muestra, estado ->
            manejador.post {
                if (!registro.cargada(sonidoPool, muestra, estado)) {
                    Log.w("Aviso", "No se cargó la muestra $muestra: estado $estado")
                }
            }
        }
        idUno = pool.load(contexto, R.raw.gong_uno, 1)
        idDos = pool.load(contexto, R.raw.gong_dos, 1)
    }

    fun soltarSonido() {
        sonido?.release()
        sonido = null
        registro.limpiar()
        idUno = 0
        idDos = 0
    }

    fun avisar(decidido: AvisoDecidido) {
        if (decidido.pulsos > 0) vibrar(decidido.pulsos)
        if (decidido.golpes > 0) sonar(decidido.golpes)
        if (decidido.hablar) {
            val textos = DecisionAviso.textosDelFallo(Lectores(contexto).medio())
            hablar(textos.joinToString(". ") { contexto.getString(it) })
        }
    }

    private fun sonar(golpes: Int) {
        val id = if (golpes == 1) idUno else idDos
        val pool = sonido
        if (id == 0 || pool == null || !registro.estaLista(id)) {
            Log.w("Aviso", "No sonó: muestra $id sin cargar o SoundPool ausente")
            return
        }
        manejador.post {
            if (pool.play(id, 1f, 1f, 1, 0, 1f) == 0) {
                Log.w("Aviso", "No sonó el golpe del aviso")
            }
        }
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
