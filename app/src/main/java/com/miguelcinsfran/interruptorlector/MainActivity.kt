package com.miguelcinsfran.interruptorlector

import android.animation.ArgbEvaluator
import android.app.Activity
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.database.ContentObserver
import android.graphics.Color
import android.graphics.Insets
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.widget.Button
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var textoEstado: TextView
    private lateinit var boton: Button
    private lateinit var gesto: Switch
    private lateinit var explicacion: TextView
    private lateinit var fondo: FondoEstado
    private lateinit var contenido: View
    private lateinit var ondaBoton: RippleDrawable
    private val lectores: Lectores by lazy { Lectores(this) }
    private val formaBoton = GradientDrawable()
    private val mascaraBoton = GradientDrawable()
    private val focoBoton = GradientDrawable()
    private val evaluador = ArgbEvaluator()
    private var contornoFoco = 0
    private var observador: ContentObserver? = null
    private var actualizando = false
    private var textoActual = ""
    private var rotuloActual = ""
    private var habilitadoActual = true
    private var switchHabilitado = true
    private var activadoActual = false
    private var colorTexto = 0
    private var colorBoton = 0
    private var colorTextoBoton = 0
    private var inicioTexto = 0
    private var inicioBoton = 0
    private var inicioTextoBoton = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        textoEstado = findViewById(R.id.estado)
        boton = findViewById(R.id.boton)
        gesto = findViewById(R.id.gesto)
        explicacion = findViewById(R.id.explicacion)
        fondo = findViewById(R.id.fondo)
        contenido = findViewById(R.id.contenido)
        textoEstado.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        prepararBoton()
        prepararInterruptor()
        prepararMargenes()
        boton.setOnClickListener { alTocarBoton() }
        gesto.setOnCheckedChangeListener { _, activar ->
            if (actualizando) return@setOnCheckedChangeListener
            val ok = if (activar) lectores.activarGesto() else lectores.desactivarGesto()
            refrescar(fallo = !ok)
        }
    }

    override fun onResume() {
        super.onResume()
        lectores.reponerAtajoSiCorresponde()
        registrarObservador()
        refrescar()
    }

    override fun onPause() {
        observador?.let { contentResolver.unregisterContentObserver(it) }
        observador = null
        super.onPause()
    }

    private fun alTocarBoton() {
        val anterior = activadoActual
        val teniaFoco = boton.hasFocus()
        val cambio = lectores.cambiarLector()
        refrescar(fallo = !cambio.logrado)
        if (activadoActual != anterior) {
            val confirmacion = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                HapticFeedbackConstants.CONFIRM
            } else {
                HapticFeedbackConstants.VIRTUAL_KEY
            }
            boton.performHapticFeedback(confirmacion)
        }
        if (teniaFoco && boton.isEnabled) boton.requestFocus()
    }

    private fun prepararBoton() {
        val esquinas = resources.getDimension(R.dimen.esquinas_boton)
        contornoFoco = resources.getDimensionPixelSize(R.dimen.contorno_foco)
        formaBoton.apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = esquinas
        }
        mascaraBoton.apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = esquinas
            setColor(Color.WHITE)
        }
        focoBoton.apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = esquinas
            setColor(Color.TRANSPARENT)
            setStroke(contornoFoco, Color.TRANSPARENT)
        }
        val selector = StateListDrawable().apply {
            addState(intArrayOf(android.R.attr.state_focused), focoBoton)
        }
        ondaBoton = RippleDrawable(
            ColorStateList.valueOf(Color.TRANSPARENT),
            formaBoton,
            mascaraBoton,
        )
        boton.background = ondaBoton
        boton.setOnFocusChangeListener { vista, tieneFoco ->
            vista.foreground = if (tieneFoco && !vista.isInTouchMode) selector else null
        }
    }

    private fun prepararInterruptor() {
        gesto.trackTintList = null
        gesto.thumbTintList = null
        gesto.trackTintMode = null
        gesto.thumbTintMode = null
        gesto.trackDrawable.setTintList(null)
        gesto.thumbDrawable.setTintList(null)
    }

    @Suppress("DEPRECATION")
    private fun prepararMargenes() {
        val margen = resources.getDimensionPixelSize(R.dimen.margen)
        contenido.setOnApplyWindowInsetsListener { vista, insets ->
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
            vista.setPadding(
                margen + bordes.left,
                margen + bordes.top,
                margen + bordes.right,
                margen + bordes.bottom,
            )
            insets
        }
    }

    private fun registrarObservador() {
        val nuevo = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                refrescar()
            }
        }
        observador = nuevo
        for (clave in listOf(
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            AtajoAndroid.CLAVE,
        )) {
            contentResolver.registerContentObserver(
                Settings.Secure.getUriFor(clave), false, nuevo,
            )
        }
    }

    private fun refrescar(fallo: Boolean = false) {
        val actual = lectores.estado()
        lectores.guardarUltimoVisto()
        val texto = construirTexto(actual, fallo)
        if (texto != textoActual) {
            textoActual = texto
            textoEstado.text = texto
        }
        val rotulo = getString(
            if (actual.encendido) R.string.boton_apagar else R.string.boton_encender,
        )
        if (rotulo != rotuloActual) {
            rotuloActual = rotulo
            boton.text = rotulo
        }
        val habilitado = actual.permiso && actual.lector != null
        if (habilitado != habilitadoActual) {
            habilitadoActual = habilitado
            boton.isEnabled = habilitado
        }
        if (actual.permiso != switchHabilitado) {
            switchHabilitado = actual.permiso
            gesto.isEnabled = actual.permiso
        }
        actualizando = true
        gesto.isChecked = actual.gestoActivo
        actualizando = false
        val marcado = actual.gestoActivo
        val activo = actual.permiso
        gesto.trackDrawable = dibujoPista(actual.encendido, marcado, activo)
        gesto.thumbDrawable = dibujoPulgar(actual.encendido, marcado, activo)
        val objetivo = coloresDe(actual.encendido)
        inicioTexto = colorTexto
        inicioBoton = colorBoton
        inicioTextoBoton = colorTextoBoton
        fondo.alAvanzar = { avance -> pintar(avance, objetivo, habilitado) }
        fondo.mostrar(actual.encendido)
        activadoActual = actual.encendido
        ondaBoton.setColor(ColorStateList.valueOf(Color.argb(64,
            Color.red(objetivo[2]), Color.green(objetivo[2]), Color.blue(objetivo[2]))))
        ajustarIconos(actual.encendido)
    }

    private fun dibujoPista(encendido: Boolean, marcado: Boolean, activo: Boolean): Drawable {
        val rellena = marcado && activo
        val id = if (rellena) R.drawable.pista_rellena else R.drawable.pista_contorno
        val forma = resources.getDrawable(id, theme).mutate() as GradientDrawable
        val color = colorDe(
            if (encendido) R.color.pista_encendida else R.color.pista_apagada,
            activo, marcado,
        )
        if (rellena) {
            forma.setColor(color)
        } else {
            forma.setStroke(resources.getDimensionPixelSize(R.dimen.grosor_contorno), color)
        }
        return forma
    }

    private fun dibujoPulgar(encendido: Boolean, marcado: Boolean, activo: Boolean): Drawable {
        val id = if (activo) R.drawable.pulgar_lleno else R.drawable.pulgar_hueco
        val capa = resources.getDrawable(id, theme).mutate() as LayerDrawable
        val forma = capa.findDrawableByLayerId(R.id.forma_pulgar).mutate() as GradientDrawable
        val color = colorDe(
            if (encendido) R.color.pulgar_encendido else R.color.pulgar_apagado,
            activo, marcado,
        )
        if (activo) {
            forma.setColor(color)
        } else {
            forma.setStroke(resources.getDimensionPixelSize(R.dimen.grosor_contorno), color)
        }
        return capa
    }

    private fun colorDe(id: Int, activo: Boolean, marcado: Boolean): Int {
        val estados = EstadosInterruptor.estados(
            activo, marcado, android.R.attr.state_enabled, android.R.attr.state_checked,
        )
        return getColorStateList(id).getColorForState(estados, Color.TRANSPARENT)
    }

    private fun coloresDe(activado: Boolean): IntArray =
        if (activado) {
            intArrayOf(
                getColor(R.color.texto_activado),
                getColor(R.color.boton_activado),
                getColor(R.color.texto_boton_activado),
            )
        } else {
            intArrayOf(
                getColor(R.color.texto_desactivado),
                getColor(R.color.boton_desactivado),
                getColor(R.color.texto_boton_desactivado),
            )
        }

    private fun pintar(avance: Float, objetivo: IntArray, habilitado: Boolean) {
        colorTexto = evaluador.evaluate(avance, inicioTexto, objetivo[0]) as Int
        colorBoton = evaluador.evaluate(avance, inicioBoton, objetivo[1]) as Int
        colorTextoBoton = evaluador.evaluate(avance, inicioTextoBoton, objetivo[2]) as Int
        textoEstado.setTextColor(colorTexto)
        explicacion.setTextColor(colorTexto)
        gesto.setTextColor(colorTexto)
        boton.setTextColor(if (habilitado) colorTextoBoton else colorTexto)
        formaBoton.setColor(if (habilitado) colorBoton else colorTexto)
        focoBoton.setStroke(contornoFoco, if (habilitado) colorTextoBoton else colorTexto)
    }

    private fun ajustarIconos(activado: Boolean) {
        val claro = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_NO
        val oscuros = claro && activado
        val apariencia = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
            WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.insetsController?.setSystemBarsAppearance(
                if (oscuros) apariencia else 0,
                apariencia,
            )
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = if (oscuros) {
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            } else {
                0
            }
        }
    }

    private fun construirTexto(actual: EstadoLector, fallo: Boolean): String {
        val estado = when {
            actual.lector == null -> getString(R.string.sin_lector)
            actual.encendido -> getString(R.string.estado_encendido, actual.lector.nombre)
            else -> getString(R.string.estado_apagado, actual.lector.nombre)
        }
        return buildString {
            if (fallo) append(getString(R.string.no_se_pudo)).append(' ')
            append(estado)
            if (!actual.permiso) append(' ').append(getString(R.string.sin_permiso))
        }
    }
}
