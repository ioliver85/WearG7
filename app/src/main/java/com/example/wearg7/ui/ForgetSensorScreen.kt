package com.example.wearg7.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.Button
import androidx.wear.compose.material.CircularProgressIndicator
import androidx.wear.compose.material.OutlinedButton
import androidx.wear.compose.material.Text
import com.example.wearg7.R

@Composable
internal fun ForgetSensorAction(onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(stringResource(R.string.forget_sensor), textAlign = TextAlign.Center)
    }
}

@Composable
internal fun ForgetSensorProgress(failed: Boolean, onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        Text(stringResource(if (failed) R.string.forget_sensor_failed else R.string.forget_sensor_working),
            textAlign = TextAlign.Center)
        if (failed) {
            Button(onClick = onRetry, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.forget_sensor_retry))
            }
        } else {
            CircularProgressIndicator()
        }
    }
}

@Composable
internal fun ForgetSensorResult(onOpenBluetooth: () -> Unit) {
    Text(stringResource(R.string.forget_sensor_done), textAlign = TextAlign.Center)
    Text(stringResource(R.string.forget_sensor_bluetooth_hint), textAlign = TextAlign.Center)
    OutlinedButton(onClick = onOpenBluetooth, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(stringResource(R.string.forget_sensor_bluetooth_settings), textAlign = TextAlign.Center)
    }
}
