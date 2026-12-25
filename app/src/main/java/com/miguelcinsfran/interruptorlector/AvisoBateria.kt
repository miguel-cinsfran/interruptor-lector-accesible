package com.miguelcinsfran.interruptorlector

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings

object DecisionBateria {
    fun mostrar(gestoActivo: Boolean, exento: Boolean): Boolean = gestoActivo && !exento
    fun pedir(activando: Boolean, exento: Boolean): Boolean = activando && !exento
}

class AvisoBateria(private val actividad: Activity) {
    fun exento(): Boolean {
        val poder = actividad.getSystemService(Context.POWER_SERVICE) as? PowerManager
        return poder?.isIgnoringBatteryOptimizations(actividad.packageName) ?: false
    }

    fun pedir() {
        val uri = Uri.parse("package:" + actividad.packageName)
        try {
            actividad.startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, uri),
            )
        } catch (_: ActivityNotFoundException) {
            try {
                actividad.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (_: ActivityNotFoundException) {
                return
            }
        }
    }
}
