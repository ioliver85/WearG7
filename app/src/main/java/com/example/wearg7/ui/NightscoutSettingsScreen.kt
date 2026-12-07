package com.example.wearg7.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.*
import com.example.wearg7.nightscout.ConnectionResult
import com.example.wearg7.nightscout.NightscoutForm
import com.example.wearg7.nightscout.NightscoutMode
import com.example.wearg7.nightscout.NightscoutSettingsViewModel

@Composable
internal fun NightscoutSettingsScreen(form: NightscoutForm, model: NightscoutSettingsViewModel, back: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colors.background).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text("Nightscout", style = MaterialTheme.typography.title3)
        Text(if (form.enabled) "Envío activado" else "Envío desactivado")
        NightscoutField("URL base HTTPS", form.url, false, !form.saving) { model.edit(it, form.token) }
        val v1 = form.mode == NightscoutMode.ApiSecretV1
        NightscoutAction(if (v1) "Modo: API v1" else "Modo: API v3", !form.saving, model::switchMode)
        NightscoutField(if (v1) "API_SECRET" else "Token de acceso", form.token, true, !form.saving) {
            model.edit(form.url, it)
        }
        form.notice?.let { Text(it) }
        form.result?.let { Text(it.label()) }
        NightscoutAction("Probar conexión", !form.saving && form.result != ConnectionResult.Checking, model::test)
        NightscoutAction("Guardar", !form.saving) { model.save() }
        if (form.enabled) NightscoutAction("Desactivar envío", !form.saving, model::deactivate)
        else NightscoutAction("Activar envío", !form.saving) { model.save(true) }
        NightscoutAction("Borrar configuración", !form.saving, model::clear)
        NightscoutAction("Volver", true, back)
    }
}

@Composable
private fun NightscoutField(label: String, value: String, secret: Boolean, enabled: Boolean, change: (String) -> Unit) {
    Text(label)
    BasicTextField(
        value = value, onValueChange = change, enabled = enabled, singleLine = true,
        visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = if (secret) KeyboardType.Password else KeyboardType.Uri),
        textStyle = MaterialTheme.typography.body2.copy(color = MaterialTheme.colors.onBackground),
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
            .border(1.dp, MaterialTheme.colors.primary, RoundedCornerShape(8.dp))
            .padding(10.dp).semantics { contentDescription = label },
    )
}

@Composable
internal fun NightscoutAction(label: String, enabled: Boolean = true, action: () -> Unit) {
    Button(onClick = action, enabled = enabled, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(label)
    }
}

private fun ConnectionResult.label() = when (this) {
    ConnectionResult.Checking -> "Comprobando conexión…"
    ConnectionResult.Confirmed -> "Conexión correcta. El token permite guardar lecturas."
    ConnectionResult.InvalidUrl -> "Revisa la URL base HTTPS."
    ConnectionResult.MissingToken -> "Introduce una credencial válida."
    ConnectionResult.Unreachable -> "Nightscout no responde. Revisa la red, el certificado y la URL."
    ConnectionResult.Incompatible -> "Destino incompatible. Revisa la URL y el modo de API."
    ConnectionResult.TokenRejected -> "Nightscout rechazó el token. Revisa la credencial."
    ConnectionResult.InsufficientPermission -> "El token no puede crear lecturas. Revisa sus permisos."
    ConnectionResult.ReachableWithoutWriteCheck -> "Servidor accesible. Permiso de escritura sin confirmar."
    ConnectionResult.Unconfirmed -> "Permiso sin confirmar. Revisa la seguridad de la API v3."
}
