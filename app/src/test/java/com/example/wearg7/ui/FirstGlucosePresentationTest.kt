package com.example.wearg7.ui
import org.junit.Assert.*
import org.junit.Test
class FirstGlucosePresentationTest {
 @Test fun statesHaveExplanationsAndNoFakeNumber() {
  for(p in GlucosePhase.entries) {val text=FirstGlucosePresentation(p).text(0);assertTrue(text.isNotBlank());assertFalse(text.contains("mg/dL"))}
  assertTrue(FirstGlucosePresentation(GlucosePhase.Waiting,sensorAvailability="Sensor en calentamiento").text(0).contains("calentamiento"))
 }
}
