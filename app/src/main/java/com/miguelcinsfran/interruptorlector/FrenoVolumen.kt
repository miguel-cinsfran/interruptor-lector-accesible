package com.miguelcinsfran.interruptorlector

import android.content.Context
import android.media.VolumeProvider
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper

interface Freno {
    fun abrir()
    fun cerrar()
}

object DecisionFreno {
    fun abrirSi(formado: Boolean): Boolean = formado
}

class FrenoVolumen(private val sesion: Freno) : Freno {
    private var abierto = false

    override fun abrir() {
        if (abierto) return
        abierto = true
        sesion.abrir()
    }

    override fun cerrar() {
        if (!abierto) return
        abierto = false
        sesion.cerrar()
    }
}

class SesionMediaVolumen(
    private val contexto: Context,
    private val alRepetir: () -> Unit,
) : Freno {
    private var sesion: MediaSession? = null

    override fun abrir() {
        val proveedor = object : VolumeProvider(
            VolumeProvider.VOLUME_CONTROL_RELATIVE, 0, 0,
        ) {
            override fun onAdjustVolume(direction: Int) {
                alRepetir()
            }

            override fun onSetVolumeTo(volume: Int) {}
        }
        sesion = MediaSession(contexto, "Interruptor de lector").apply {
            setCallback(object : MediaSession.Callback() {}, Handler(Looper.getMainLooper()))
            setPlaybackToRemote(proveedor)
            setPlaybackState(
                PlaybackState.Builder()
                    .setState(PlaybackState.STATE_PLAYING, 0, 0f)
                    .build(),
            )
            isActive = true
        }
    }

    override fun cerrar() {
        sesion?.apply {
            isActive = false
            release()
        }
        sesion = null
    }
}
