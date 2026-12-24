package com.miguelcinsfran.interruptorlector

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

class ServicioTeclas : AccessibilityService() {
    private val gesto = Gesto()
    private val manejador = Handler(Looper.getMainLooper())
    private var aviso: Aviso? = null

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
        val completo = gesto.evento(
            event.keyCode,
            event.action == KeyEvent.ACTION_DOWN,
            event.eventTime
        )
        if (completo) manejador.post { cambiarYAvisar() }
        return false
    }

    private fun cambiarYAvisar() {
        val cambio = Lectores(this).cambiarLector()
        aviso?.cerrar()
        val nuevo = Aviso(this)
        aviso = nuevo
        nuevo.avisar(cambio)
    }

    override fun onDestroy() {
        aviso?.cerrar()
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}
}
