package com.example.wearg7.ui

import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.wearg7.protocol.Recovery
import kotlinx.coroutines.delay

@Composable
fun RecoveryScreen(presentation:RecoveryPresentation,onRetry:()->Unit,onCancel:()->Unit,onBack:()->Unit,onForget:(()->Unit)? = null) {
    var now by remember { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }
    val owner=LocalLifecycleOwner.current
    LaunchedEffect(owner,presentation) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while(true) {now=android.os.SystemClock.elapsedRealtime();delay(1000)}
        }
    }
    val action=when(presentation.recovery) {
        Recovery.RequestPermissions -> "Dar permisos"
        Recovery.ApplicationSettings -> "Permisos en ajustes"
        Recovery.BluetoothSettings -> "Activar Bluetooth"
        Recovery.LocationSettings -> "Activar ubicación"
        Recovery.EditCode -> "Editar código"
        else -> "Reintentar"
    }
    ConnectionScreen(G7UiState("Reconexión",presentation.text(now),"",if(presentation.busy)"Cancelar" else action,!presentation.busy,false,presentation.busy,true,presentation.recovery),onRetry,onCancel,onBack,onForget)
}
