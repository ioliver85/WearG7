package com.example.wearg7.ui

import android.os.SystemClock
import android.util.Log
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.wearg7.R
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.wear.compose.material.*
import com.example.wearg7.BuildConfig
import com.example.wearg7.glucose.*
import com.example.wearg7.protocol.Recovery
import kotlinx.coroutines.delay

@Composable
fun PeriodicGlucoseScreen(presentation: PeriodicGlucosePresentation,onRetry:()->Unit, stoppedAction: Recovery?, onNightscout: (() -> Unit)? = null, onPause: (() -> Unit)? = null, onResume: (() -> Unit)? = null, nightscoutStatus: String? = null, onEnableReadingAlerts: (() -> Unit)? = null, onForget: (() -> Unit)? = null) {
    var now by remember { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner,presentation.latestReading) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) { now=android.os.SystemClock.elapsedRealtime();delay(1000) }
        }
    }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=24.dp,vertical=32.dp),
        horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
        val latencyModifier = if (BuildConfig.DEBUG) {
            Modifier.drawWithContent {
                drawContent()
                val latency = presentation.latestReading?.let {
                    PeriodicGlucoseLatency.debug.presented(it, SystemClock.elapsedRealtime())
                }
                if (latency != null) Log.d(PeriodicGlucoseLatency.LOG_TAG, "duration_ms=$latency")
            }
        } else Modifier
        if (presentation.phase == PeriodicPhase.Stopped) {
            Text(presentation.detail.ifBlank { "Seguimiento detenido" })
        }
        if (presentation.phase == PeriodicPhase.Recovering && presentation.detail.isNotBlank()) Text(presentation.detail)
        if (stoppedAction != null && presentation.phase in listOf(PeriodicPhase.Stopped, PeriodicPhase.Paused, PeriodicPhase.Recovering)) {
            Button(onClick=onRetry,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) {
                Text(when (stoppedAction) {
                    Recovery.EditCode -> "Editar código"
                    Recovery.RequestPermissions -> "Dar permisos"
                    com.example.wearg7.protocol.Recovery.ApplicationSettings -> "Permisos en ajustes"
                    com.example.wearg7.protocol.Recovery.FollowupAlarmSettings -> "Permitir alarmas"
                    com.example.wearg7.protocol.Recovery.BluetoothSettings -> "Activar Bluetooth"
                    com.example.wearg7.protocol.Recovery.LocationSettings -> "Activar ubicación"
                    else -> "Reintentar"
                })
            }
        }
        when (presentation.phase) {
            PeriodicPhase.Recovering, PeriodicPhase.Resuming -> Text("Reconectando")
            PeriodicPhase.Pausing -> Text("Pausando conexión")
            PeriodicPhase.Paused -> Text("Conexión pausada")
            else -> Unit
        }
        if (presentation.phase in listOf(PeriodicPhase.Paused, PeriodicPhase.PauseFailed) &&
            presentation.detail.isNotBlank()) Text(presentation.detail)
        if (presentation.phase != PeriodicPhase.Stopped || stoppedAction == null) {
            val reading = presentation.latestReading
            if (reading == null) Text(if (presentation.phase == PeriodicPhase.Recovering) "Esperando lectura" else "Sin lectura disponible")
            else {
                GlucoseReadingContent(reading, now, presentation.changeMgDl, latencyModifier, nightscoutStatus)
                if (ReadingFreshness.classify(reading, now) == Freshness.Stale) Text("Lectura desactualizada")
            }
        }
        val control = presentation.pauseControl()
        if (control != null) {
            val action = if (control.resume) onResume else onPause
            if (action != null) {
                Button(onClick = action, enabled = control.enabled,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Text(if (control.resume) "Reanudar conexión" else "Pausar conexión")
                }
            }
        }
        presentation.windowDiagnosticAt(now)?.let { Text("Última ventana · $it") }
        if (onEnableReadingAlerts != null) {
            NightscoutAction(stringResource(R.string.enable_reading_alerts), action = onEnableReadingAlerts)
        }
        if (onNightscout != null) NightscoutAction("Nightscout", action = onNightscout)
        onForget?.let { ForgetSensorAction(it) }
    }
}
