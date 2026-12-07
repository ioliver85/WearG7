package com.example.wearg7.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.*
@Composable
fun PairingScreen(uiState:G7UiState,onPinChange:(String)->Unit,onPairClick:()->Unit,onNightscout: (() -> Unit)? = null,
    onForget: (() -> Unit)? = null, forgetResult: @Composable (() -> Unit)? = null) {
    val keyboard=LocalSoftwareKeyboardController.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=24.dp,vertical=32.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(12.dp)) {
        forgetResult?.invoke()
        Text(uiState.title)
        Text(uiState.body)
        BasicTextField(value=uiState.pin,onValueChange=onPinChange,singleLine=true,
            textStyle=MaterialTheme.typography.title3.copy(color=MaterialTheme.colors.onBackground),
            keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.NumberPassword,imeAction=ImeAction.Done),
            keyboardActions=KeyboardActions(onDone={keyboard?.hide()}),
            decorationBox={ inner -> Box(Modifier.padding(12.dp)) { if(uiState.pin.isEmpty()) Text("••••",color=MaterialTheme.colors.onSurface.copy(alpha=0.5f)); inner() } },
            modifier=Modifier.fillMaxWidth().heightIn(min=48.dp).border(1.dp,MaterialTheme.colors.primary,RoundedCornerShape(8.dp)).semantics { contentDescription="Código del sensor, cuatro cifras" })
        Button(onClick={keyboard?.hide();onPairClick()},enabled=uiState.canConnect,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)) { Text("Conectar sensor") }
        if (onNightscout != null) NightscoutAction("Nightscout", action = onNightscout)
        onForget?.let { ForgetSensorAction(it) }
    }
}
