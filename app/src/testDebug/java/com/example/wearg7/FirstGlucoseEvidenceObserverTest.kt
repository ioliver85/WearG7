package com.example.wearg7
import com.example.wearg7.support.FirstGlucoseFixtures
import org.junit.Assert.*
import org.junit.Test
class FirstGlucoseEvidenceObserverTest {
 private fun observer(b:ByteArray=FirstGlucoseFixtures.packet(),w:Long=4000):FirstGlucoseEvidenceObserver=FirstGlucoseEvidenceObserver().also{it.begin(0,120000);it.packet(b,100);it.confirmed(w);it.admitted(4000)}
 private val text="Recepción finalizada\n100 mg/dL\nHace 0 min\nTendencia no disponible"
 @Test fun independentOracleAcceptsCorrectOutput(){val o=observer();o.presented(text,4000,5900);assertEquals(FirstGlucoseEvidenceObserver.Result.Pass,o.result)}
 @Test fun mutationsOfValueUnitAgeTrendAndLatencyAreDetected(){
  for(output in listOf(text.replace("100 mg","101 mg"),text.replace("mg/dL","mmol/L"),text.replace("Hace 0","Hace 2"),text.replace("no disponible","+5 mg/dL"))) {val o=observer();o.presented(output,4000,5900);assertEquals(FirstGlucoseEvidenceObserver.Result.Fail,o.result)}
  val o=observer();o.presented(text,5001,6901);assertEquals(FirstGlucoseEvidenceObserver.Result.Fail,o.result)
  val wrongAge=observer();wrongAge.presented(text,4000,123900);assertEquals(FirstGlucoseEvidenceObserver.Result.Fail,wrongAge.result)
 }
 @Test fun invalidFlagsStateAndEarlyOrLateConfirmationCannotPass(){
  for(b in listOf(FirstGlucoseFixtures.packet(display=1),FirstGlucoseFixtures.packet(state=7))) {val o=observer(b);o.presented(text,4000,5900);assertEquals(FirstGlucoseEvidenceObserver.Result.Fail,o.result)}
  for(w in listOf(5000L,120000L)){val o=observer(w=w);o.presented(text,4000,5900);assertEquals(FirstGlucoseEvidenceObserver.Result.Fail,o.result)}
 }
 @Test fun ageBoundaryAndUnknownTrendAreChecked(){
  val o=observer(FirstGlucoseFixtures.packet(age=599,trend=127),w=100)
  o.presented("Recepción finalizada\n100 mg/dL\nHace 10 min\nLectura desactualizada\nTendencia no disponible",2100,601000)
  // El primer frame también debe cumplir el plazo; se detecta el retraso artificial.
  assertEquals(FirstGlucoseEvidenceObserver.Result.Fail,o.result)
 }

 @Test fun correctMinuteAndFreshnessBoundaryRemainAccepted() {
  val o=FirstGlucoseEvidenceObserver();o.begin(0,120000);o.packet(FirstGlucoseFixtures.packet(age=599,trend=127),0);o.confirmed(0);o.admitted(0)
  o.presented("Recepción finalizada\n100 mg/dL\nHace 9 min\nTendencia no disponible",0,599000)
  assertEquals(FirstGlucoseEvidenceObserver.Result.Pass,o.result)
  o.presented("Recepción finalizada\n100 mg/dL\nHace 10 min\nLectura desactualizada\nTendencia no disponible",1000,600000)
  assertEquals(FirstGlucoseEvidenceObserver.Result.Pass,o.result)
  o.presented("Recepción finalizada\n100 mg/dL\nHace 10 min\nTendencia no disponible",2000,601000)
  assertEquals(FirstGlucoseEvidenceObserver.Result.Fail,o.result)
 }
}
