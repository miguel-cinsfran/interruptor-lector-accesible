package com.miguelcinsfran.interruptorlector

import android.content.res.ColorStateList
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.TextView

object DecisionOpciones {
    enum class Accion { NADA, ACTUALIZAR_MARCADO, RECREAR }

    fun decidir(
        mostrados: List<Lector>?,
        nuevos: List<Lector>,
        marcadoAnterior: String?,
        marcadoNuevo: String?,
    ): Accion = when {
        mostrados == null || mostrados != nuevos -> Accion.RECREAR
        marcadoAnterior == marcadoNuevo -> Accion.NADA
        else -> Accion.ACTUALIZAR_MARCADO
    }
}

class OpcionesLector(
    private val grupo: RadioGroup,
    private val sinLectores: TextView,
    private val alElegir: (String) -> Unit,
) {
    private var mostrados: List<Lector>? = null
    private var seleccion: String? = null
    private var actualizando = false
    private var colorTexto = 0

    fun actualizar(instalados: List<Lector>, marcado: String?, color: Int) {
        colorTexto = color
        when (DecisionOpciones.decidir(mostrados, instalados, seleccion, marcado)) {
            DecisionOpciones.Accion.NADA -> return
            DecisionOpciones.Accion.ACTUALIZAR_MARCADO -> actualizarMarcado(instalados, marcado)
            DecisionOpciones.Accion.RECREAR -> recrear(instalados, marcado)
        }
        pintar(color)
    }

    fun pintar(color: Int) {
        colorTexto = color
        for (i in 0 until grupo.childCount) {
            (grupo.getChildAt(i) as RadioButton).apply {
                setTextColor(color)
                buttonTintList = ColorStateList.valueOf(color)
            }
        }
    }

    private fun actualizarMarcado(instalados: List<Lector>, marcado: String?) {
        seleccion = marcado
        actualizando = true
        instalados.forEachIndexed { indice, lector ->
            (grupo.getChildAt(indice) as? RadioButton)?.isChecked =
                marcado != null && ListaServicios.mismoServicio(lector.componente, marcado)
        }
        actualizando = false
    }

    private fun recrear(instalados: List<Lector>, marcado: String?) {
        mostrados = instalados
        seleccion = marcado
        grupo.removeAllViews()
        sinLectores.visibility = if (instalados.isEmpty()) View.VISIBLE else View.GONE
        grupo.visibility = if (instalados.isEmpty()) View.GONE else View.VISIBLE
        actualizando = true
        instalados.forEachIndexed { indice, lector ->
            grupo.addView(opcion(lector, marcado, indice))
        }
        actualizando = false
    }

    private fun opcion(lector: Lector, marcado: String?, indice: Int): RadioButton =
        RadioButton(grupo.context).apply {
            layoutParams = RadioGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            gravity = Gravity.START or Gravity.CENTER_VERTICAL
            id = View.generateViewId()
            text = lector.nombre
            minHeight = resources.getDimensionPixelSize(R.dimen.alto_control)
            textSize = 20f
            setTextColor(colorTexto)
            buttonTintList = ColorStateList.valueOf(colorTexto)
            isChecked = marcado != null && ListaServicios.mismoServicio(lector.componente, marcado)
            setOnCheckedChangeListener { _, marcada ->
                if (marcada && !actualizando) alElegir(lector.componente)
            }
            accessibilityDelegate = object : View.AccessibilityDelegate() {
                override fun onInitializeAccessibilityNodeInfo(
                    host: View, info: AccessibilityNodeInfo,
                ) {
                    super.onInitializeAccessibilityNodeInfo(host, info)
                    info.collectionItemInfo = AccessibilityNodeInfo.CollectionItemInfo.obtain(
                        indice, 1, 0, 1, isChecked,
                    )
                }
            }
        }
}
