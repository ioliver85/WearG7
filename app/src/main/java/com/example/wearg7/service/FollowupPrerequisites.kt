package com.example.wearg7.service

import android.Manifest
import android.app.AlarmManager
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.wearg7.protocol.ConnectionPrerequisites
import com.example.wearg7.protocol.Recovery

internal class FollowupPrerequisites(private val context: Context) {
    data class Issue(val message: String, val recovery: Recovery)

    private fun granted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun bluetooth(): ConnectionPrerequisites {
        val modern = Build.VERSION.SDK_INT >= 31
        val allowed = if (modern) granted(Manifest.permission.BLUETOOTH_SCAN) &&
            granted(Manifest.permission.BLUETOOTH_CONNECT) else granted(Manifest.permission.ACCESS_FINE_LOCATION)
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
        val enabled = try { adapter?.isEnabled == true } catch (_: SecurityException) { false }
        return ConnectionPrerequisites(
            granted = allowed, requestedBefore = true, available = adapter != null, enabled = enabled,
            locationEnabled = modern || context.getSystemService(LocationManager::class.java).isLocationEnabled,
        )
    }

    fun issue(allowRadioOff: Boolean = false): Issue? {
        val checks = bluetooth()
        val failure = if (allowRadioOff && checks.available) checks.copy(enabled = true).failure() else checks.failure()
        failure?.let { return Issue(it.userMessage, it.recovery) }
        if (Build.VERSION.SDK_INT == 30 && !granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)) {
            return Issue("Permite la ubicación en segundo plano para buscar el sensor con la pantalla apagada.",
                Recovery.ApplicationSettings)
        }
        if (Build.VERSION.SDK_INT in 31..33 && !context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()) {
            return Issue("Permite las alarmas exactas para despertar el reloj en la ventana del sensor.",
                Recovery.FollowupAlarmSettings)
        }
        return null
    }
}
