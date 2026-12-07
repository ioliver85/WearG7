package com.example.wearg7.ui
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.drawWithContent
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.wear.compose.material.*
import com.example.wearg7.glucose.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal fun ValidatedReading.glucoseValueText(): String = glucoseMgDl?.toString() ?: "BAJO"

internal fun glucoseChangeText(changeMgDl: Int): String =
    if (changeMgDl > 0) "+$changeMgDl" else changeMgDl.toString()

internal fun ValidatedReading.glucoseAgeText(now: Long): String? {
    val minutes = ReadingFreshness.ageMs(this, now)?.div(60_000) ?: return null
    return if (minutes == 1L) "Hace 1 minuto" else "Hace $minutes minutos"
}

@Composable
internal fun GlucoseReadingContent(
    reading: ValidatedReading,
    now: Long,
    changeMgDl: Int? = null,
    modifier: Modifier = Modifier,
    nightscoutStatus: String? = null,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                reading.glucoseValueText(),
                style = MaterialTheme.typography.display1.copy(fontSize = 42.sp),
                maxLines = 1,
            )
            changeMgDl?.let { Text(glucoseChangeText(it), style = MaterialTheme.typography.title3) }
        }
        reading.glucoseAgeText(now)?.let { Text(it, style = MaterialTheme.typography.body2) }
        nightscoutStatus?.let { Text(it, style = MaterialTheme.typography.body2, textAlign = TextAlign.Center) }
    }
}

fun FirstGlucosePresentation.text(now:Long):String {
 val phaseText=when(phase) {
  GlucosePhase.Preparing -> "Preparando recepción"
  GlucosePhase.Waiting -> "Esperando lectura"
  GlucosePhase.Received -> "Recepción finalizada"
  GlucosePhase.TimedOut -> "No se ha recibido una lectura actual"
  GlucosePhase.Cancelled -> "Recepción cancelada"
  GlucosePhase.Failed -> "Error de recepción"
 }
 val reading=latestReading ?: return listOf(phaseText,sensorAvailability).filter{it.isNotBlank()}.joinToString("\n")
 val age=ReadingFreshness.ageMs(reading,now)
 val warning=when(ReadingFreshness.classify(reading,now)) {
  Freshness.Current -> ""
  Freshness.Stale -> "Lectura desactualizada"
  Freshness.Unknown -> "Vigencia desconocida"
 }
 return listOf(phaseText,reading.glucoseText(),age?.let{"Hace ${it/60000} min"}?:"Antigüedad no disponible",warning,
  trendText(null),sensorAvailability).filter{it.isNotBlank()}.joinToString("\n")
}
@Composable
fun GlucoseScreen(presentation:FirstGlucosePresentation,onRetry:()->Unit,onCancel:()->Unit,onBack:()->Unit,onFirstPresented:(ValidatedReading)->Unit = {}, onPause: (() -> Unit)? = null, nightscoutStatus: String? = null, onForget: (() -> Unit)? = null) {
 var now by remember { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }
 val owner=LocalLifecycleOwner.current
 var signalled by remember(presentation.latestReading) { mutableStateOf(false) }
 val scope = rememberCoroutineScope()
 val presented by rememberUpdatedState(onFirstPresented)
 LaunchedEffect(owner,presentation.latestReading) {
  owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
   while(true) {now=android.os.SystemClock.elapsedRealtime();delay(1000)}
  }
 }
 val reading = presentation.latestReading?.takeIf { presentation.phase == GlucosePhase.Received }
 Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal=24.dp,vertical=32.dp),horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=if (reading != null) Arrangement.Center else Arrangement.spacedBy(12.dp)) {
  val rendered=presentation.text(now)
  val evidenceModifier = Modifier.drawWithContent {
   drawContent()
   if (!signalled && reading != null) {
    signalled = true
    val callback = presented
    scope.launch { callback(reading) }
   }
   val at=android.os.SystemClock.elapsedRealtime()
   GlucoseEvidence.sink?.presented(rendered,at,presentation.latestReading?.let{ReadingFreshness.ageMs(it,at)})
  }
  if (reading != null) {
   GlucoseReadingContent(reading, now, modifier = evidenceModifier, nightscoutStatus = nightscoutStatus)
   if (onPause != null) Button(onClick = onPause, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
    Text("Pausar conexión")
   }
  } else {
   Text("Glucosa")
   Text(rendered, evidenceModifier)
  }
  if(presentation.busy) {
   CircularProgressIndicator(Modifier.size(24.dp))
   Button(onClick=onCancel,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text("Cancelar")}
  } else if(presentation.phase!=GlucosePhase.Received) {
   Button(onClick=onRetry,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text(if(presentation.recovery==com.example.wearg7.protocol.Recovery.ApplicationSettings)"Permisos en ajustes" else "Reintentar")}
   Button(onClick=onBack,modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text("Volver")}
  }
  onForget?.let { ForgetSensorAction(it) }
 }
}
