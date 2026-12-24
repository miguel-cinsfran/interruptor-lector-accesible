package com.miguelcinsfran.interruptorlector

import android.app.Activity
import android.database.ContentObserver
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.Button
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView

class MainActivity : Activity() {
    private val lectores: Lectores by lazy { Lectores(this) }
    private val manejador = Handler(Looper.getMainLooper())
    private var actualizando = false
    private lateinit var raiz: ScrollView
    private lateinit var estado: TextView
    private lateinit var boton: Button
    private lateinit var gesto: Switch
    private lateinit var explicacion: TextView
    private lateinit var observador: ContentObserver

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        raiz = findViewById(R.id.raiz)
        estado = findViewById(R.id.estado)
        boton = findViewById(R.id.boton)
        gesto = findViewById(R.id.gesto)
        explicacion = findViewById(R.id.explicacion)
        observador = object : ContentObserver(manejador) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                refrescar()
            }
        }
        boton.setOnClickListener {
            val cambio = lectores.cambiarLector()
            refrescar()
            if (!cambio.logrado) marcarFallo()
        }
        gesto.setOnCheckedChangeListener { _, activar ->
            if (actualizando) return@setOnCheckedChangeListener
            val ok = lectores.cambiarGesto(activar)
            refrescar()
            if (!ok) marcarFallo()
        }
    }

    override fun onResume() {
        super.onResume()
        contentResolver.registerContentObserver(
            Settings.Secure.getUriFor(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES),
            false, observador
        )
        refrescar()
    }

    override fun onPause() {
        contentResolver.unregisterContentObserver(observador)
        super.onPause()
    }

    private fun marcarFallo() {
        estado.text = getString(R.string.no_se_pudo) + " " + estado.text
    }

    private fun refrescar() {
        val actual = lectores.estado()
        lectores.guardarUltimoVisto()
        val oscuro = resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
            Configuration.UI_MODE_NIGHT_YES
        raiz.background = FondoEstado(actual.encendido, oscuro)
        val colorTexto = ColoresEstado.texto(actual.encendido, oscuro)
        estado.setTextColor(colorTexto)
        gesto.setTextColor(colorTexto)
        explicacion.setTextColor(colorTexto)
        val texto = textoEstado(actual)
        if (estado.text.toString() != texto) estado.text = texto
        boton.text = getString(if (actual.encendido) R.string.boton_apagar else R.string.boton_encender)
        boton.isEnabled = actual.permiso && actual.lector != null
        actualizando = true
        gesto.isChecked = actual.gestoActivo
        actualizando = false
        gesto.isEnabled = actual.permiso
    }

    private fun textoEstado(actual: EstadoLector): String {
        val base = when {
            actual.lector == null -> getString(R.string.sin_lector)
            actual.encendido -> getString(R.string.estado_encendido, actual.lector.nombre)
            else -> getString(R.string.estado_apagado, actual.lector.nombre)
        }
        return if (!actual.permiso) "$base ${getString(R.string.sin_permiso)}" else base
    }
}
