package com.miguelcinsfran.interruptorlector

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

object ColoresEstado {
    const val CLARO_ENCENDIDO_FONDO = 0xFFE8F5E9.toInt()
    const val CLARO_APAGADO_FONDO = 0xFFF0F0F0.toInt()
    const val CLARO_ENCENDIDO_TEXTO = 0xFF144116.toInt()
    const val CLARO_APAGADO_TEXTO = 0xFF212121.toInt()
    const val CLARO_ENCENDIDO_DISCO = 0xFF2E7D32.toInt()
    const val CLARO_APAGADO_DISCO = 0xFF616161.toInt()
    const val OSCURO_ENCENDIDO_FONDO = 0xFF0F2413.toInt()
    const val OSCURO_APAGADO_FONDO = 0xFF1E1E1E.toInt()
    const val OSCURO_ENCENDIDO_TEXTO = 0xFFE8F5E9.toInt()
    const val OSCURO_APAGADO_TEXTO = 0xFFF5F5F5.toInt()
    const val OSCURO_ENCENDIDO_DISCO = 0xFF66BB6A.toInt()
    const val OSCURO_APAGADO_DISCO = 0xFF9E9E9E.toInt()
    const val CLARO_CONTROL = 0xFF2E7D32.toInt()
    const val CLARO_PULGAR = 0xFF1B5E20.toInt()
    const val OSCURO_CONTROL = 0xFF66BB6A.toInt()
    const val OSCURO_PULGAR = 0xFFA5D6A7.toInt()

    fun fondo(encendido: Boolean, oscuro: Boolean): Int = when {
        oscuro && encendido -> OSCURO_ENCENDIDO_FONDO
        oscuro -> OSCURO_APAGADO_FONDO
        encendido -> CLARO_ENCENDIDO_FONDO
        else -> CLARO_APAGADO_FONDO
    }

    fun texto(encendido: Boolean, oscuro: Boolean): Int = when {
        oscuro && encendido -> OSCURO_ENCENDIDO_TEXTO
        oscuro -> OSCURO_APAGADO_TEXTO
        encendido -> CLARO_ENCENDIDO_TEXTO
        else -> CLARO_APAGADO_TEXTO
    }

    fun disco(encendido: Boolean, oscuro: Boolean): Int = when {
        oscuro && encendido -> OSCURO_ENCENDIDO_DISCO
        oscuro -> OSCURO_APAGADO_DISCO
        encendido -> CLARO_ENCENDIDO_DISCO
        else -> CLARO_APAGADO_DISCO
    }

    fun control(oscuro: Boolean): Int = if (oscuro) OSCURO_CONTROL else CLARO_CONTROL
    fun pulgar(oscuro: Boolean): Int = if (oscuro) OSCURO_PULGAR else CLARO_PULGAR

    private fun canal(componente: Int): Double {
        val normalizado = (componente and 0xFF) / 255.0
        return if (normalizado <= 0.03928) normalizado / 12.92
        else ((normalizado + 0.055) / 1.055).pow(2.4)
    }

    private fun luminancia(color: Int): Double =
        0.2126 * canal(color shr 16) + 0.7152 * canal(color shr 8) + 0.0722 * canal(color)

    fun contraste(primero: Int, segundo: Int): Double {
        val clara = max(luminancia(primero), luminancia(segundo))
        val oscura = min(luminancia(primero), luminancia(segundo))
        return (clara + 0.05) / (oscura + 0.05)
    }
}

class FondoEstado(encendido: Boolean, oscuro: Boolean) : Drawable() {
    private val pintura = Paint(Paint.ANTI_ALIAS_FLAG)
    private val colorFondo = ColoresEstado.fondo(encendido, oscuro)
    private val colorDisco = ColoresEstado.disco(encendido, oscuro)

    override fun draw(canvas: Canvas) {
        pintura.style = Paint.Style.FILL
        pintura.color = colorFondo
        canvas.drawRect(bounds, pintura)
        val radio = min(bounds.width(), bounds.height()) * 0.42f
        pintura.color = colorDisco
        canvas.drawCircle(bounds.width() - radio * 0.55f, radio * 0.55f, radio, pintura)
    }

    override fun setAlpha(alpha: Int) {
        pintura.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        pintura.colorFilter = colorFilter
    }

    override fun getOpacity(): Int = PixelFormat.OPAQUE
}
