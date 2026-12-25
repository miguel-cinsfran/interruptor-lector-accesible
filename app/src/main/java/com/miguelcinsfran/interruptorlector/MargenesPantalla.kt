package com.miguelcinsfran.interruptorlector

import android.app.Activity
import android.content.res.Configuration
import android.graphics.Insets
import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController

object MargenesPantalla {
    @Suppress("DEPRECATION")
    fun preparar(raiz: View, contenido: View, barra: View) {
        val margen = raiz.resources.getDimensionPixelSize(R.dimen.margen)
        val corto = raiz.resources.getDimensionPixelSize(R.dimen.espacio_corto)
        raiz.setOnApplyWindowInsetsListener { _, insets ->
            val bordes = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                insets.getInsetsIgnoringVisibility(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout(),
                )
            } else {
                val recorte = insets.displayCutout
                Insets.of(
                    maxOf(insets.systemWindowInsetLeft, recorte?.safeInsetLeft ?: 0),
                    maxOf(insets.systemWindowInsetTop, recorte?.safeInsetTop ?: 0),
                    maxOf(insets.systemWindowInsetRight, recorte?.safeInsetRight ?: 0),
                    maxOf(insets.systemWindowInsetBottom, recorte?.safeInsetBottom ?: 0),
                )
            }
            contenido.setPadding(
                margen + bordes.left, margen + bordes.top,
                margen + bordes.right, margen,
            )
            barra.setPadding(
                margen + bordes.left, corto,
                margen + bordes.right, margen + bordes.bottom,
            )
            insets
        }
    }

    fun ajustarIconos(actividad: Activity, activado: Boolean) {
        val claro = actividad.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_NO
        val oscuros = claro && activado
        val apariencia = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
            WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            actividad.window.insetsController?.setSystemBarsAppearance(
                if (oscuros) apariencia else 0,
                apariencia,
            )
        } else {
            @Suppress("DEPRECATION")
            actividad.window.decorView.systemUiVisibility = if (oscuros) {
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            } else {
                0
            }
        }
    }
}
