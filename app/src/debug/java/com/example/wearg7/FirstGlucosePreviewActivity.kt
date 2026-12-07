package com.example.wearg7
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.wear.compose.material.*
import com.example.wearg7.ui.*
import com.example.wearg7.glucose.*
import com.example.wearg7.protocol.G7Notification
import com.example.wearg7.bluetooth.G7GattUuids
import java.time.Instant
/** Pantalla sintética aislada, sin acceso Bluetooth. */
class FirstGlucosePreviewActivity:ComponentActivity() {
 override fun onCreate(savedInstanceState:Bundle?) {
  super.onCreate(savedInstanceState)
  val b=ByteArray(19).also{it[0]=78;it[2]=16;it[3]=14;it[12]=100;it[14]=6;it[15]=127}
  val current=GlucoseAdmissionPolicy().accept(G7Notification(G7GattUuids.ControlData,b,1,android.os.SystemClock.elapsedRealtime(),Instant.now()),1)
  val old=GlucoseAdmissionPolicy().accept(G7Notification(G7GattUuids.ControlData,b.copyOf().also{it[10]=88;it[11]=2},2,android.os.SystemClock.elapsedRealtime(),Instant.now()),1)
  setContent { G7Theme {
   var index by remember{mutableIntStateOf(0)}
   val states=listOf(FirstGlucosePresentation(GlucosePhase.Waiting),FirstGlucosePresentation(GlucosePhase.Waiting,sensorAvailability="Sensor en calentamiento"),FirstGlucosePresentation(GlucosePhase.Waiting,sensorAvailability="Estado del sensor no interpretable"),FirstGlucosePresentation(GlucosePhase.Received,current),FirstGlucosePresentation(GlucosePhase.Waiting,old),FirstGlucosePresentation(GlucosePhase.TimedOut),FirstGlucosePresentation(GlucosePhase.Cancelled),FirstGlucosePresentation(GlucosePhase.Failed))
   Column(Modifier.fillMaxSize()) {
    Button(onClick={index=(index+1)%states.size},modifier=Modifier.fillMaxWidth().heightIn(min=48.dp)){Text("SINTÉTICO · ${index+1}/${states.size}")}
    Box(Modifier.weight(1f)){GlucoseScreen(states[index],{index=(index+1)%states.size},{index=(index+1)%states.size},{index=(index+1)%states.size})}
   }
  } }
 }
}
