package com.miguelcinsfran.interruptorlector

import android.content.Context
import android.content.res.Resources
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable

object DibujosInterruptor {
    fun pista(
        contexto: Context, tema: Resources.Theme,
        encendido: Boolean, marcado: Boolean, activo: Boolean,
    ): Drawable {
        val rellena = marcado && activo
        val id = if (rellena) R.drawable.pista_rellena else R.drawable.pista_contorno
        val forma = contexto.resources.getDrawable(id, tema).mutate() as GradientDrawable
        val color = colorDe(
            contexto, if (encendido) R.color.pista_encendida else R.color.pista_apagada,
            activo, marcado,
        )
        if (rellena) forma.setColor(color)
        else forma.setStroke(
            contexto.resources.getDimensionPixelSize(R.dimen.grosor_contorno), color,
        )
        return forma
    }

    fun pulgar(
        contexto: Context, tema: Resources.Theme,
        encendido: Boolean, marcado: Boolean, activo: Boolean,
    ): Drawable {
        val id = if (activo) R.drawable.pulgar_lleno else R.drawable.pulgar_hueco
        val capa = contexto.resources.getDrawable(id, tema).mutate() as LayerDrawable
        val forma = capa.findDrawableByLayerId(R.id.forma_pulgar).mutate() as GradientDrawable
        val color = colorDe(
            contexto, if (encendido) R.color.pulgar_encendido else R.color.pulgar_apagado,
            activo, marcado,
        )
        if (activo) forma.setColor(color)
        else forma.setStroke(
            contexto.resources.getDimensionPixelSize(R.dimen.grosor_contorno), color,
        )
        return capa
    }

    fun coloresDe(contexto: Context, activado: Boolean): IntArray =
        if (activado) {
            intArrayOf(
                contexto.getColor(R.color.texto_activado),
                contexto.getColor(R.color.boton_activado),
                contexto.getColor(R.color.texto_boton_activado),
            )
        } else {
            intArrayOf(
                contexto.getColor(R.color.texto_desactivado),
                contexto.getColor(R.color.boton_desactivado),
                contexto.getColor(R.color.texto_boton_desactivado),
            )
        }

    private fun colorDe(
        contexto: Context, id: Int, activo: Boolean, marcado: Boolean,
    ): Int {
        val estados = EstadosInterruptor.estados(
            activo, marcado, android.R.attr.state_enabled, android.R.attr.state_checked,
        )
        return contexto.getColorStateList(id).getColorForState(estados, Color.TRANSPARENT)
    }
}
