package com.example.wearg7.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.example.wearg7.R
import com.example.wearg7.glucose.ValidatedReading
import com.example.wearg7.protocol.G7ConnectionState
import com.example.wearg7.protocol.Recovery
import com.example.wearg7.service.SensorForgetState

@Composable
internal fun G7App(
    state: G7ConnectionState,
    uiState: G7UiState,
    onPinChange: (String) -> Unit,
    onConnect: () -> Unit,
    onCancel: () -> Unit,
    onEdit: () -> Unit,
    periodic: PeriodicGlucosePresentation?,
    onFirstPresented: (ValidatedReading) -> Unit,
    stoppedAction: Recovery?,
    onNightscout: () -> Unit,
    onPauseFollowup: () -> Unit,
    onResumeFollowup: () -> Unit,
    nightscoutStatus: String?,
    onEnableReadingAlerts: (() -> Unit)?,
    forgetState: SensorForgetState,
    onForgetSensor: () -> Unit,
    canForgetSensor: Boolean,
    onOpenBluetooth: () -> Unit,
) {
    if (forgetState == SensorForgetState.Working || forgetState == SensorForgetState.Failed) {
        ForgetSensorProgress(failed = forgetState == SensorForgetState.Failed, onRetry = onForgetSensor)
        return
    }

    val canPause = if (periodic != null) {
        periodic.pauseControl()?.let { it.enabled && !it.resume } == true
    } else {
        state is G7ConnectionState.Glucose && state.presentation.phase == GlucosePhase.Received &&
            state.presentation.latestReading != null
    }
    var confirmingPause by remember(canPause) { mutableStateOf(false) }
    var confirmingForget by remember(canForgetSensor, forgetState) { mutableStateOf(false) }
    val requestPause = { if (canPause) confirmingPause = true }
    val requestForget = if (canForgetSensor) ({ confirmingForget = true }) else null
    val forgetResult: @Composable (() -> Unit)? = if (forgetState == SensorForgetState.Done) {
        { ForgetSensorResult(onOpenBluetooth) }
    } else null

    when {
        periodic != null -> PeriodicGlucoseScreen(periodic, onConnect, stoppedAction, onNightscout,
            requestPause, onResumeFollowup, nightscoutStatus, onEnableReadingAlerts, requestForget)
        state is G7ConnectionState.Recovering -> RecoveryScreen(state.presentation, onConnect, onCancel,
            onEdit, requestForget)
        state is G7ConnectionState.Glucose -> GlucoseScreen(state.presentation, onConnect, onCancel,
            onEdit, onFirstPresented, requestPause, nightscoutStatus, requestForget)
        state == G7ConnectionState.Idle -> PairingScreen(uiState, onPinChange, onConnect, onNightscout,
            requestForget, forgetResult)
        else -> ConnectionScreen(uiState, onConnect, onCancel, onEdit, requestForget)
    }

    if (confirmingPause) {
        SensorConnectionConfirmation(
            message = "¿Pausar la conexión con el sensor?",
            confirmLabel = "Pausar conexión",
            onConfirm = {
                if (confirmingPause) {
                    confirmingPause = false
                    onPauseFollowup()
                }
            },
            onCancel = { confirmingPause = false },
        )
    }
    if (confirmingForget) {
        SensorConnectionConfirmation(
            message = stringResource(R.string.forget_sensor_confirm),
            confirmLabel = stringResource(R.string.forget_sensor),
            onConfirm = {
                if (confirmingForget) {
                    confirmingForget = false
                    onForgetSensor()
                }
            },
            onCancel = { confirmingForget = false },
        )
    }
}
