package com.miguelcinsfran.interruptorlector

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.animation.PathInterpolator

class FondoEstado @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
) : View(context, attrs) {

    var alAvanzar: ((Float) -> Unit)? = null

    private val fondo = Paint(Paint.ANTI_ALIAS_FLAG)
    private val disco = Paint(Paint.ANTI_ALIAS_FLAG)
    private val evaluador = ArgbEvaluator()
    private val interpolador = PathInterpolator(0.16f, 1f, 0.3f, 1f)
    private var animador: ValueAnimator? = null
    private var inicializado = false
    private var activado = false
    private var progreso = 0f
    private var colorFondo = 0
    private var colorDisco = 0

    fun mostrar(activado: Boolean) {
        if (inicializado && this.activado == activado) {
            if (animador?.isRunning != true) alAvanzar?.invoke(1f)
            return
        }
        val primero = !inicializado
        this.activado = activado
        inicializado = true
        val fondoFin = context.getColor(
            if (activado) R.color.fondo_activado else R.color.fondo_desactivado,
        )
        val discoFin = context.getColor(
            if (activado) R.color.disco_activado else R.color.disco_desactivado,
        )
        animador?.cancel()
        val destino = if (activado) 1f else 0f
        if (primero || !ValueAnimator.areAnimatorsEnabled()) {
            aplicar(destino, fondoFin, discoFin, 1f)
            return
        }
        val inicioProgreso = progreso
        val inicioFondo = colorFondo
        val inicioDisco = colorDisco
        animador = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 450L
            interpolator = this@FondoEstado.interpolador
            addUpdateListener { animacion ->
                val avance = animacion.animatedValue as Float
                aplicar(
                    inicioProgreso + (destino - inicioProgreso) * avance,
                    evaluador.evaluate(avance, inicioFondo, fondoFin) as Int,
                    evaluador.evaluate(avance, inicioDisco, discoFin) as Int,
                    avance,
                )
            }
            start()
        }
    }

    private fun aplicar(
        nuevoProgreso: Float,
        nuevoFondo: Int,
        nuevoDisco: Int,
        avance: Float,
    ) {
        progreso = nuevoProgreso
        colorFondo = nuevoFondo
        colorDisco = nuevoDisco
        alAvanzar?.invoke(avance)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        fondo.color = colorFondo
        disco.color = colorDisco
        canvas.drawColor(colorFondo)
        val horizontal = width > height
        val radio = (if (horizontal) height else width) * 0.55f
        val centroX = width * 0.85f
        val centroY = height * (1f - 0.78f * progreso)
        canvas.drawCircle(centroX, centroY, radio, disco)
    }
}
