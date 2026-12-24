package com.miguelcinsfran.interruptorlector

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button

class BarraPestanas(
    private val contenedor: View,
    private val botones: List<Button>,
    alElegir: (Int) -> Unit,
) {
    companion object {
        const val INICIO = 0
        const val CONFIGURACION = 1
    }

    private val activa = GradientDrawable()
    private val inactiva = GradientDrawable()
    private val grosor: Int
    private var seleccion = INICIO
    private var colorTexto = 0
    private var colorPastilla = 0
    private var colorTextoPastilla = 0

    init {
        val contexto = botones[0].context
        grosor = contexto.resources.getDimensionPixelSize(R.dimen.grosor_contorno)
        val radio = contexto.resources.getDimension(R.dimen.radio_pestana)
        activa.apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radio
            setColor(Color.TRANSPARENT)
        }
        inactiva.apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radio
            setColor(Color.TRANSPARENT)
            setStroke(grosor, Color.TRANSPARENT)
        }
        contenedor.accessibilityDelegate = object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(
                host: View, info: AccessibilityNodeInfo,
            ) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.collectionInfo = AccessibilityNodeInfo.CollectionInfo.obtain(1, 2, false)
            }
        }
        botones.forEachIndexed { indice, boton ->
            boton.setOnClickListener {
                alElegir(indice)
                boton.requestFocus()
            }
            boton.accessibilityDelegate = delegado(contexto, indice)
        }
    }

    fun seleccionar(indice: Int) {
        seleccion = indice
        botones.forEachIndexed { i, boton ->
            boton.background = if (i == indice) activa else inactiva
            boton.isSelected = i == indice
            boton.refreshDrawableState()
        }
        pintar(colorTexto, colorPastilla, colorTextoPastilla)
    }

    fun pintar(texto: Int, pastilla: Int, textoPastilla: Int) {
        colorTexto = texto
        colorPastilla = pastilla
        colorTextoPastilla = textoPastilla
        activa.setColor(pastilla)
        inactiva.setStroke(grosor, texto)
        botones.forEachIndexed { i, boton ->
            boton.setTextColor(if (i == seleccion) textoPastilla else texto)
        }
    }

    private fun delegado(contexto: Context, indice: Int) =
        object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(
                host: View, info: AccessibilityNodeInfo,
            ) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.extras.putCharSequence(
                    "AccessibilityNodeInfo.roleDescription",
                    contexto.getString(R.string.rol_pestana),
                )
                val elegida = indice == seleccion
                info.collectionItemInfo = AccessibilityNodeInfo.CollectionItemInfo.obtain(
                    0, 1, indice, 1, elegida,
                )
                info.isSelected = elegida
            }
        }
}
