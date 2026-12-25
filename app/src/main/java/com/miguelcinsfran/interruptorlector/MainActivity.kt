package com.miguelcinsfran.interruptorlector

import android.animation.ArgbEvaluator
import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.database.ContentObserver
import android.graphics.Color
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
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.RadioGroup
import android.widget.Switch
import android.widget.TextView
import android.window.OnBackInvokedDispatcher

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
    private lateinit var avisoBateria: TextView
    private lateinit var botonBateria: Button
    private lateinit var botonGuia: Button
    private lateinit var seccionLector: View
    private lateinit var grupo: RadioGroup
    private lateinit var sinLectores: TextView
    private lateinit var opciones: OpcionesLector
    private lateinit var fondo: FondoEstado
    private lateinit var ondaBoton: RippleDrawable
    private val lectores: Lectores by lazy { Lectores(this) }
    private val bateria: AvisoBateria by lazy { AvisoBateria(this) }
    private val formaBoton = GradientDrawable()
    private val formaBateria = GradientDrawable()
    private val formaGuia = GradientDrawable()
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
    private var faltaPreparar = false
    private var falloGestoPendiente = false
    private var falloRevivir = false
    private var reviviendo = false
    private lateinit var revividor: Revividor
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
        avisoBateria = findViewById(R.id.aviso_bateria)
        botonBateria = findViewById(R.id.boton_bateria)
        botonGuia = findViewById(R.id.boton_guia)
        seccionLector = findViewById(R.id.seccion_lector)
        grupo = findViewById(R.id.lectores)
        sinLectores = findViewById(R.id.sin_lectores)
        fondo = findViewById(R.id.fondo)
        pestaña = savedInstanceState?.getInt(CLAVE_PESTANA) ?: BarraPestanas.INICIO
        barra = BarraPestanas(
            findViewById(R.id.barra),
            listOf(findViewById(R.id.tab_inicio), findViewById(R.id.tab_configuracion)),
        ) { mostrarPestaña(it) }
        prepararBoton()
        for (forma in listOf(formaBateria, formaGuia)) {
            forma.shape = GradientDrawable.RECTANGLE
            forma.cornerRadius = formaBoton.cornerRadius
        }
        botonGuia.background = formaGuia
        botonGuia.visibility = if (CambioPorAndroid.disponible(Build.VERSION.SDK_INT)) {
            View.VISIBLE
        } else {
            View.GONE
        }
        botonGuia.setOnClickListener { abrirGuia(PasoGuia.BIENVENIDA) }
        botonBateria.background = formaBateria
        botonBateria.setOnClickListener { bateria.pedir() }
        prepararInterruptor()
        MargenesPantalla.preparar(raiz, contenido, findViewById(R.id.barra))
        prepararGrupo()
        opciones = OpcionesLector(grupo, sinLectores) { lectores.elegirLector(it) }
        boton.setOnClickListener { alTocarBoton() }
        gesto.setOnCheckedChangeListener { _, activar ->
            if (actualizando) return@setOnCheckedChangeListener
            if (!lectores.permisoConcedido()) {
                if (activar) abrirGuia(PasoGuia.SERVICIO) else ServicioTeclas.apagarse()
                refrescar()
                return@setOnCheckedChangeListener
            }
            val ok = if (activar) lectores.activarGesto() else lectores.desactivarGesto()
            falloGestoPendiente = !ok
            if (ok) falloRevivir = false
            if (ok && DecisionBateria.pedir(activar, bateria.exento())) bateria.pedir()
            refrescar()
        }
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
            ) { alVolver() }
        }
        revividor = Revividor(lectores, { silenciar(it) }, {
            falloRevivir = true
            refrescar()
        })
        revividor.restaurarEstado(savedInstanceState?.getBoolean(CLAVE_REVIVIR) ?: false)
        revividor.programar()
        mostrarPestaña(pestaña)
        if (savedInstanceState == null &&
            PasosGuia.abrirSola(lectores.guiaVista(), Build.VERSION.SDK_INT)
        ) {
            abrirGuia(PasoGuia.BIENVENIDA)
        }
    }

    private fun abrirGuia(paso: PasoGuia) {
        startActivity(
            Intent(this, GuiaActivity::class.java).putExtra(GuiaActivity.PASO, paso.name),
        )
    }

    override fun onDestroy() {
        revividor.cancelar()
        super.onDestroy()
    }

    @Deprecated("Se usa OnBackInvokedDispatcher desde Android 13")
    override fun onBackPressed() {
        if (Build.VERSION.SDK_INT < 33) alVolver() else super.onBackPressed()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(CLAVE_PESTANA, pestaña)
        outState.putBoolean(CLAVE_REVIVIR, revividor.estado())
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

    private fun silenciar(activo: Boolean) {
        reviviendo = activo
        val region = if (activo || pestaña != BarraPestanas.INICIO) {
            View.ACCESSIBILITY_LIVE_REGION_NONE
        } else {
            View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        textoEstado.accessibilityLiveRegion = region
        falloGesto.accessibilityLiveRegion = region
        avisoInicio.accessibilityLiveRegion = region
        avisoConfig.accessibilityLiveRegion = region
    }

    private fun alTocarBoton() {
        if (faltaPreparar) {
            abrirGuia(PasoGuia.BIENVENIDA)
            return
        }
        val anterior = activadoActual
        val teniaFoco = boton.hasFocus()
        lectores.cambiarLector { alCambiar(it, anterior, teniaFoco) }
    }

    private fun alCambiar(cambio: CambioLector, anterior: Boolean, teniaFoco: Boolean) {
        if (isDestroyed) return
        if (cambio.logrado) {
            falloGestoPendiente = false
            falloRevivir = false
        }
        refrescar(falloBoton = !cambio.logrado)
        if (cambio.logrado && cambio.encendidoFinal != anterior) {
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
        if (reviviendo) return
        val actual = lectores.estado()
        lectores.guardarUltimoVisto()
        val destinoBoton = MensajeCambio.destino(false, !falloBoton)
        val destinoGesto = MensajeCambio.destino(true, !falloGestoPendiente)
        val texto = construirTexto(actual, destinoBoton == MensajeCambio.Destino.INICIO)
        if (texto != textoActual) {
            textoActual = texto
            textoEstado.text = texto
        }
        val conGuia = CambioPorAndroid.disponible(Build.VERSION.SDK_INT)
        val preparada = actual.medio != Medio.NINGUNO
        faltaPreparar = !preparada && conGuia
        for (aviso in listOf(avisoInicio, avisoConfig)) {
            if (!preparada) aviso.setText(DecisionAviso.loQueFalta())
            aviso.visibility = if (preparada) View.GONE else View.VISIBLE
        }
        seccionLector.visibility = if (actual.permiso) View.VISIBLE else View.GONE
        if (falloRevivir) {
            val mensaje = getString(R.string.revivir_fallo)
            if (falloGesto.text != mensaje) falloGesto.text = mensaje
            falloGesto.visibility = View.VISIBLE
        } else if (destinoGesto == MensajeCambio.Destino.CONFIGURACION) {
            if (falloGesto.visibility != View.VISIBLE) {
                falloGesto.text = getString(R.string.no_se_pudo)
                falloGesto.visibility = View.VISIBLE
            }
        } else {
            falloGesto.visibility = View.GONE
        }
        val rotulo = getString(
            when {
                faltaPreparar -> R.string.boton_preparar
                actual.encendido -> R.string.boton_apagar
                else -> R.string.boton_encender
            },
        )
        if (rotulo != rotuloActual) {
            rotuloActual = rotulo
            boton.text = rotulo
        }
        val habilitado = faltaPreparar || preparada && actual.lector != null
        if (habilitado != habilitadoActual) {
            habilitadoActual = habilitado
            boton.isEnabled = habilitado
        }
        val activo = actual.permiso || conGuia
        if (activo != switchHabilitado) {
            switchHabilitado = activo
            gesto.isEnabled = activo
        }
        actualizando = true
        gesto.isChecked = actual.gestoActivo
        actualizando = false
        if (DecisionBateria.mostrar(actual.gestoActivo, bateria.exento())) {
            avisoBateria.visibility = View.VISIBLE
            botonBateria.visibility = View.VISIBLE
        } else {
            if (botonBateria.hasFocus()) gesto.requestFocus()
            avisoBateria.visibility = View.GONE
            botonBateria.visibility = View.GONE
        }
        val marcado = actual.gestoActivo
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
        MargenesPantalla.ajustarIconos(this, actual.encendido)
    }

    private fun pintar(avance: Float, objetivo: IntArray, habilitado: Boolean) {
        colorTexto = evaluador.evaluate(avance, inicioTexto, objetivo[0]) as Int
        colorBoton = evaluador.evaluate(avance, inicioBoton, objetivo[1]) as Int
        colorTextoBoton = evaluador.evaluate(avance, inicioTextoBoton, objetivo[2]) as Int
        textoEstado.setTextColor(colorTexto)
        avisoInicio.setTextColor(colorTexto)
        avisoConfig.setTextColor(colorTexto)
        explicacion.setTextColor(colorTexto)
        avisoBateria.setTextColor(colorTexto)
        botonBateria.setTextColor(if (habilitado) colorTextoBoton else colorTexto)
        formaBateria.setColor(if (habilitado) colorBoton else colorTexto)
        botonGuia.setTextColor(colorTextoBoton)
        formaGuia.setColor(colorBoton)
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
        private const val CLAVE_REVIVIR = "intento_revivir"
    }
}
