package com.example.wearg7.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.*
@Composable
fun ConnectionScreen(uiState:G7UiState,onRetryClick:()->Unit,onCancel:()->Unit,onEdit:()->Unit,onForget:(()->Unit)? = null) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=24.dp,vertical=32.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)) {
        Text(uiState.title)
        Text(uiState.body)
        if(uiState.isBusy) {
            CircularProgressIndicator(Modifier.size(32.dp))
            Button(onClick=onCancel,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) { Text("Cancelar") }
        } else {
            uiState.connectionPrimaryLabel?.let { label ->
                Button(
                    onClick = onRetryClick,
                    enabled = uiState.canConnect,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) { Text(label) }
            }
            Button(onClick=onEdit,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) { Text(if(uiState.canConnect) "Editar código" else "Volver") }
            onForget?.let { ForgetSensorAction(it) }
        }
    }
}
