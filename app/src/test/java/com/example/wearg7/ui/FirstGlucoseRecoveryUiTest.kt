package com.example.wearg7.ui
import org.junit.Assert.*
import org.junit.Test
class FirstGlucoseRecoveryUiTest {
 @Test fun endingsNeverSuggestAnActiveConnection() {
  assertEquals("Recepción cancelada",FirstGlucosePresentation(GlucosePhase.Cancelled).text(0))
  assertEquals("No se ha recibido una lectura actual",FirstGlucosePresentation(GlucosePhase.TimedOut).text(0))
  assertTrue(FirstGlucosePresentation(GlucosePhase.Failed,sensorAvailability="Faltan permisos").text(0).contains("permisos"))
  assertFalse(FirstGlucosePresentation(GlucosePhase.Failed).busy)
 }
}
