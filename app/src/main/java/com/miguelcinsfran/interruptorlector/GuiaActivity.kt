package com.miguelcinsfran.interruptorlector

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.ScrollView
import android.widget.TextView
import android.window.OnBackInvokedDispatcher

/** Acompaña la preparación paso a paso y comprueba cada uno al volver de los ajustes. */
class GuiaActivity : Activity() {
    private lateinit var desplazable: ScrollView
    private lateinit var titulo: TextView
    private lateinit var texto: TextView
    private lateinit var estado: TextView
    private lateinit var accion: Button
    private lateinit var accionExtra: Button
    private lateinit var anterior: Button
    private lateinit var siguiente: Button
    private val lectores: Lectores by lazy { Lectores(this) }
    private val bateria: AvisoBateria by lazy { AvisoBateria(this) }
    private val manejador = Handler(Looper.getMainLooper())
    private var paso = PasoGuia.BIENVENIDA
    private var ultimoCambio = 0L

    // Lo que se espera cambia fuera de la aplicación, y no todo avisa cuando cambia.
    private val revisar = object : Runnable {
        override fun run() {
            mostrarEstado()
            manejador.postDelayed(this, REVISAR_CADA_MS)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_guia)
        desplazable = findViewById(R.id.guia_desplazable)
        titulo = findViewById(R.id.guia_titulo)
        texto = findViewById(R.id.guia_texto)
        estado = findViewById(R.id.guia_estado)
        accion = findViewById(R.id.guia_accion)
        accionExtra = findViewById(R.id.guia_accion_extra)
        anterior = findViewById(R.id.guia_anterior)
        siguiente = findViewById(R.id.guia_siguiente)
        MargenesPantalla.preparar(
            findViewById(R.id.guia_raiz), findViewById(R.id.guia_contenido),
            findViewById(R.id.guia_barra),
        )
        MargenesPantalla.ajustarIconos(this, false)
        accion.setOnClickListener { alTocarAccion() }
        accionExtra.setOnClickListener {
            abrir(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:$packageName"),
                ),
            )
        }
        anterior.setOnClickListener { retroceder() }
        siguiente.setOnClickListener {
            if (PasosGuia.aceptaToque(SystemClock.uptimeMillis(), ultimoCambio)) avanzar()
        }
        if (Build.VERSION.SDK_INT >= 33) {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT,
            ) { retroceder() }
        }
        lectores.marcarGuiaVista()
        val pedido = savedInstanceState?.getString(PASO) ?: intent.getStringExtra(PASO)
        mostrar(PasosGuia.TODOS.firstOrNull { it.name == pedido } ?: PasoGuia.BIENVENIDA)
    }

    override fun onResume() {
        super.onResume()
        revisar.run()
    }

    override fun onPause() {
        manejador.removeCallbacks(revisar)
        super.onPause()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(PASO, paso.name)
        super.onSaveInstanceState(outState)
    }

    @Deprecated("Se usa OnBackInvokedDispatcher desde Android 13")
    override fun onBackPressed() {
        retroceder()
    }

    private fun avanzar() {
        val nuevo = PasosGuia.siguiente(paso)
        if (nuevo == null) finish() else cambiarA(nuevo)
    }

    private fun retroceder() {
        val nuevo = PasosGuia.anterior(paso)
        if (nuevo == null) finish() else cambiarA(nuevo)
    }

    private fun cambiarA(nuevo: PasoGuia) {
        ultimoCambio = SystemClock.uptimeMillis()
        mostrar(nuevo)
        // El foco vuelve arriba: si no, el lector sigue en Siguiente y no lee el paso nuevo.
        titulo.post {
            titulo.performAccessibilityAction(
                AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS, null,
            )
        }
    }

    private fun mostrar(nuevo: PasoGuia) {
        paso = nuevo
        val nombre = getString(
            when (nuevo) {
                PasoGuia.BIENVENIDA -> R.string.guia_bienvenida_titulo
                PasoGuia.SERVICIO -> R.string.guia_servicio_titulo
                PasoGuia.ATAJO -> R.string.guia_atajo_titulo
                PasoGuia.BATERIA -> R.string.guia_bateria_titulo
                PasoGuia.PRUEBA -> R.string.guia_prueba_titulo
            },
        )
        titulo.text = if (nuevo == PasoGuia.BIENVENIDA) {
            nombre
        } else {
            getString(R.string.guia_paso, nuevo.ordinal, PasosGuia.TODOS.size - 1, nombre)
        }
        texto.text = when (nuevo) {
            PasoGuia.BIENVENIDA -> getString(R.string.guia_bienvenida_texto)
            PasoGuia.SERVICIO -> getString(R.string.guia_servicio_texto)
            PasoGuia.ATAJO -> textoAtajo()
            PasoGuia.BATERIA -> getString(R.string.guia_bateria_texto)
            PasoGuia.PRUEBA -> getString(R.string.guia_prueba_texto)
        }
        accion.visibility = when (nuevo) {
            PasoGuia.BIENVENIDA, PasoGuia.PRUEBA -> View.GONE
            else -> View.VISIBLE
        }
        accion.setText(
            if (nuevo == PasoGuia.BATERIA) R.string.boton_bateria
            else R.string.guia_abrir_accesibilidad,
        )
        accionExtra.visibility = if (nuevo == PasoGuia.SERVICIO) View.VISIBLE else View.GONE
        anterior.setText(
            if (nuevo == PasoGuia.BIENVENIDA) R.string.guia_salir else R.string.guia_anterior,
        )
        estado.visibility = if (nuevo == PasoGuia.BIENVENIDA) View.GONE else View.VISIBLE
        desplazable.scrollTo(0, 0)
        mostrarEstado()
    }

    private fun textoAtajo(): String {
        val actual = lectores.estado()
        val nombre = (actual.lector ?: actual.elegido)?.nombre ?: "TalkBack"
        val base = getString(R.string.guia_atajo_texto, nombre, getString(opcionDelAtajo()))
        return if (usaGesto()) base + getString(R.string.guia_atajo_gesto_extra) else base
    }

    private fun usaGesto(): Boolean = lectores.atajosAndroid().porGestos

    private fun opcionDelAtajo(): Int =
        if (usaGesto()) R.string.guia_atajo_gesto else R.string.guia_atajo_boton

    private fun mostrarEstado() {
        val situacion = SituacionGuia(
            servicio = lectores.servicioEncendido() && ServicioTeclas.conectado,
            atajo = lectores.estadoAtajo(),
            bateria = bateria.exento(),
            probado = ServicioTeclas.probado,
        )
        val hecho = PasosGuia.hecho(paso, situacion)
        poner(estado, if (hecho) textoHecho() else textoPendiente(situacion.atajo))
        poner(
            siguiente,
            getString(
                when {
                    paso == PasoGuia.BIENVENIDA -> R.string.guia_empezar
                    PasosGuia.siguiente(paso) == null -> R.string.guia_terminar
                    hecho -> R.string.guia_siguiente
                    else -> R.string.guia_saltar
                },
            ),
        )
    }

    private fun textoHecho(): String = getString(
        if (paso == PasoGuia.PRUEBA) R.string.guia_prueba_lista else R.string.guia_listo,
    )

    private fun textoPendiente(atajo: EstadoAtajo): String = when (paso) {
        PasoGuia.BIENVENIDA -> ""
        PasoGuia.SERVICIO -> getString(R.string.guia_servicio_falta)
        PasoGuia.ATAJO -> when (atajo) {
            EstadoAtajo.VARIOS -> getString(R.string.guia_atajo_varios)
            EstadoAtajo.TECLAS_OCUPADAS -> getString(R.string.guia_atajo_teclas)
            else -> getString(R.string.guia_atajo_falta, getString(opcionDelAtajo()))
        }
        PasoGuia.BATERIA -> getString(R.string.guia_bateria_falta)
        PasoGuia.PRUEBA -> getString(R.string.guia_prueba_falta)
    }

    /** Repetir el mismo texto haría que el lector lo anuncie otra vez en cada revisión. */
    private fun poner(vista: TextView, nuevo: String) {
        if (vista.text.toString() != nuevo) vista.text = nuevo
    }

    private fun alTocarAccion() {
        if (paso == PasoGuia.BATERIA) bateria.pedir()
        else abrir(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun abrir(intento: Intent) {
        try {
            startActivity(intento)
        } catch (_: ActivityNotFoundException) {
            poner(estado, getString(R.string.no_se_pudo))
        }
    }

    companion object {
        const val PASO = "paso_guia"
        private const val REVISAR_CADA_MS = 500L
    }
}
