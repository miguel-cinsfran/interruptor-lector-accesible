package com.miguelcinsfran.interruptorlector

import android.animation.ArgbEvaluator
import android.app.Activity
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.database.ContentObserver
import android.graphics.Color
import android.graphics.Insets
import android.graphics.drawable.GradientDrawable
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
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.RadioGroup
import android.widget.Switch
import android.widget.TextView
import android.window.OnBackInvokedDispatcher

object MensajeCambio {
    enum class Destino { NINGUNO, INICIO, CONFIGURACION }

    fun destino(esGesto: Boolean, logrado: Boolean): Destino = when {
        logrado -> Destino.NINGUNO
        esGesto -> Destino.CONFIGURACION
        else -> Destino.INICIO
    }
}

class MainActivity : Activity() {
    private lateinit var raiz: View
    private lateinit var contenido: View
    private lateinit var inicio: View
    private lateinit var configuracion: View
    private lateinit var barra: BarraPestanas
    private lateinit var textoEstado: TextView
    private lateinit var avisoInicio: TextView
    private lateinit var avisoConfig: TextView
    private lateinit var boton: Button
    private lateinit var gesto: Switch
    private lateinit var falloGesto: TextView
    private lateinit var tituloLector: TextView
    private lateinit var explicacion: TextView
    private lateinit var grupo: RadioGroup
    private lateinit var sinLectores: TextView
    private lateinit var opciones: OpcionesLector
    private lateinit var fondo: FondoEstado
    private lateinit var ondaBoton: RippleDrawable
    private val lectores: Lectores by lazy { Lectores(this) }
    private val formaBoton = GradientDrawable()
    private val mascaraBoton = GradientDrawable()
    private val focoBoton = GradientDrawable()
    private val evaluador = ArgbEvaluator()
    private var contornoFoco = 0
    private var observador: ContentObserver? = null
    private var pestaña = BarraPestanas.INICIO
    private var actualizando = false
    private var textoActual = ""
    private var rotuloActual = ""
    private var habilitadoActual = true
    private var switchHabilitado = true
    private var activadoActual = false
    private var falloGestoPendiente = false
    private var colorTexto = 0
    private var colorBoton = 0
    private var colorTextoBoton = 0
    private var inicioTexto = 0
    private var inicioBoton = 0
    private var inicioTextoBoton = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        raiz = findViewById(R.id.raiz)
        contenido = findViewById(R.id.contenido)
        inicio = findViewById(R.id.pestana_inicio)
        configuracion = findViewById(R.id.pestana_configuracion)
        textoEstado = findViewById(R.id.estado)
        avisoInicio = findViewById(R.id.aviso_permiso_inicio)
        avisoConfig = findViewById(R.id.aviso_permiso_config)
        boton = findViewById(R.id.boton)
        gesto = findViewById(R.id.gesto)
        falloGesto = findViewById(R.id.fallo_gesto)
        tituloLector = findViewById(R.id.titulo_lector)
        explicacion = findViewById(R.id.explicacion)
        grupo = findViewById(R.id.lectores)
        sinLectores = findViewById(R.id.sin_lectores)
        fondo = findViewById(R.id.fondo)
        pestaña = savedInstanceState?.getInt(CLAVE_PESTANA) ?: BarraPestanas.INICIO
        barra = BarraPestanas(
            findViewById(R.id.barra),
            listOf(findViewById(R.id.tab_inicio), findViewById(R.id.tab_configuracion)),
        ) { mostrarPestaña(it) }
        prepararBoton()
        prepararInterruptor()
        prepararMargenes()
        prepararGrupo()
        opciones = OpcionesLector(grupo, sinLectores) { lectores.elegirLector(it) }
        boton.setOnClickListener { alTocarBoton() }
        gesto.setOnCheckedChangeListener { _, activar ->
            if (actualizando) return@setOnCheckedChangeListener
            val ok = if (activar) lectores.activarGesto() else lectores.desactivarGesto()
            falloGestoPendiente = !ok
            refrescar()
        }
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
            ) { alVolver() }
        }
        mostrarPestaña(pestaña)
    }

    @Deprecated("Se usa OnBackInvokedDispatcher desde Android 13")
    override fun onBackPressed() {
        if (Build.VERSION.SDK_INT < 33) alVolver() else super.onBackPressed()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(CLAVE_PESTANA, pestaña)
        super.onSaveInstanceState(outState)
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

    private fun alVolver() {
        if (pestaña == BarraPestanas.CONFIGURACION) mostrarPestaña(BarraPestanas.INICIO)
        else finish()
    }

    private fun mostrarPestaña(indice: Int) {
        pestaña = indice
        inicio.visibility = if (indice == BarraPestanas.INICIO) View.VISIBLE else View.GONE
        configuracion.visibility = if (indice == BarraPestanas.CONFIGURACION) {
            View.VISIBLE
        } else {
            View.GONE
        }
        inicio.accessibilityPaneTitle = getString(R.string.tab_inicio)
        configuracion.accessibilityPaneTitle = getString(R.string.tab_configuracion)
        textoEstado.accessibilityLiveRegion = if (indice == BarraPestanas.INICIO) {
            View.ACCESSIBILITY_LIVE_REGION_POLITE
        } else {
            View.ACCESSIBILITY_LIVE_REGION_NONE
        }
        barra.seleccionar(indice)
        refrescar()
    }

    private fun alTocarBoton() {
        val anterior = activadoActual
        val teniaFoco = boton.hasFocus()
        val cambio = lectores.cambiarLector()
        if (cambio.logrado) falloGestoPendiente = false
        refrescar(falloBoton = !cambio.logrado)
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
            ColorStateList.valueOf(Color.TRANSPARENT), formaBoton, mascaraBoton,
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

    private fun prepararGrupo() {
        grupo.accessibilityDelegate = object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(
                host: View, info: AccessibilityNodeInfo,
            ) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.collectionInfo = AccessibilityNodeInfo.CollectionInfo.obtain(
                    grupo.childCount, 1, false,
                )
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun prepararMargenes() {
        val margen = resources.getDimensionPixelSize(R.dimen.margen)
        val corto = resources.getDimensionPixelSize(R.dimen.espacio_corto)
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
            findViewById<View>(R.id.barra).setPadding(
                margen + bordes.left, corto,
                margen + bordes.right, margen + bordes.bottom,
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

    private fun refrescar(falloBoton: Boolean = false) {
        val actual = lectores.estado()
        lectores.guardarUltimoVisto()
        val destinoBoton = MensajeCambio.destino(false, !falloBoton)
        val destinoGesto = MensajeCambio.destino(true, !falloGestoPendiente)
        val texto = construirTexto(actual, destinoBoton == MensajeCambio.Destino.INICIO)
        if (texto != textoActual) {
            textoActual = texto
            textoEstado.text = texto
        }
        val permisoVisible = if (actual.permiso) View.GONE else View.VISIBLE
        avisoInicio.visibility = permisoVisible
        avisoConfig.visibility = permisoVisible
        if (destinoGesto == MensajeCambio.Destino.CONFIGURACION) {
            if (falloGesto.visibility != View.VISIBLE) {
                falloGesto.text = getString(R.string.no_se_pudo)
                falloGesto.visibility = View.VISIBLE
            }
        } else {
            falloGesto.visibility = View.GONE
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
        gesto.trackDrawable = DibujosInterruptor.pista(this, theme, actual.encendido, marcado, activo)
        gesto.thumbDrawable = DibujosInterruptor.pulgar(this, theme, actual.encendido, marcado, activo)
        val objetivo = DibujosInterruptor.coloresDe(this, actual.encendido)
        opciones.actualizar(
            lectores.lectoresInstalados(), actual.elegido?.componente, objetivo[0],
        )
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

    private fun pintar(avance: Float, objetivo: IntArray, habilitado: Boolean) {
        colorTexto = evaluador.evaluate(avance, inicioTexto, objetivo[0]) as Int
        colorBoton = evaluador.evaluate(avance, inicioBoton, objetivo[1]) as Int
        colorTextoBoton = evaluador.evaluate(avance, inicioTextoBoton, objetivo[2]) as Int
        textoEstado.setTextColor(colorTexto)
        avisoInicio.setTextColor(colorTexto)
        avisoConfig.setTextColor(colorTexto)
        explicacion.setTextColor(colorTexto)
        tituloLector.setTextColor(colorTexto)
        falloGesto.setTextColor(colorTexto)
        sinLectores.setTextColor(colorTexto)
        gesto.setTextColor(colorTexto)
        boton.setTextColor(if (habilitado) colorTextoBoton else colorTexto)
        formaBoton.setColor(if (habilitado) colorBoton else colorTexto)
        focoBoton.setStroke(contornoFoco, if (habilitado) colorTextoBoton else colorTexto)
        barra.pintar(colorTexto, colorBoton, colorTextoBoton)
        opciones.pintar(colorTexto)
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
        return if (fallo) getString(R.string.no_se_pudo) + " " + estado else estado
    }

    companion object {
        private const val CLAVE_PESTANA = "pestana_actual"
    }
}
