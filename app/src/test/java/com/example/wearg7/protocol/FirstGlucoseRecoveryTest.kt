package com.example.wearg7.protocol
import com.example.wearg7.ui.*
import com.example.wearg7.support.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)
class FirstGlucoseRecoveryTest {
 @Test fun failedRequestCannotPublishReceivedPayload()=runTest {
  val s=GlucoseSession({testScheduler.currentTime},FirstGlucoseFixtures.packet(),failWrite=true);val m=fixtureMachine(s,{testScheduler.currentTime})
  m.startDiscovery("0123",ConnectionPrerequisites(granted=true));assertEquals(GlucosePhase.Failed,(m.state.value as G7ConnectionState.Glucose).presentation.phase)
 }
 @Test fun disconnectAfterSuccessfulAuthenticationIsAReadingError()=runTest {
  val s=GlucoseSession({testScheduler.currentTime});val m=fixtureMachine(s,{testScheduler.currentTime})
  val j=launch{m.startDiscovery("0123",ConnectionPrerequisites(granted=true))};runCurrent();s.disconnect();j.join()
  assertEquals(GlucosePhase.Failed,(m.state.value as G7ConnectionState.Glucose).presentation.phase)
 }

 @Test fun permissionFailureAndLatePayloadCannotBecomeSuccess()=runTest {
  val s=GlucoseSession({testScheduler.currentTime});val m=fixtureMachine(s,{testScheduler.currentTime})
  val j=launch{m.startDiscovery("0123",ConnectionPrerequisites(granted=true))};runCurrent()
  m.cancel(ConnectionFailure(ConnectionStage.ReceivingGlucose,FailureCategory.Permissions,Recovery.ApplicationSettings));j.join()
  s.send(FirstGlucoseFixtures.packet())
  val p=(m.state.value as G7ConnectionState.Glucose).presentation
  assertEquals(GlucosePhase.Failed,p.phase);assertEquals(Recovery.ApplicationSettings,p.recovery);assertNull(p.latestReading)
 }
 @Test fun confirmationAtDeadlineCannotTurnPayloadIntoSuccess()=runTest {
  val s=GlucoseSession({testScheduler.currentTime},FirstGlucoseFixtures.packet(),writeDelay=120000);val m=fixtureMachine(s,{testScheduler.currentTime})
  val j=launch{m.startDiscovery("0123",ConnectionPrerequisites(granted=true))};runCurrent();advanceTimeBy(120000);runCurrent();j.join()
  assertEquals(GlucosePhase.TimedOut,(m.state.value as G7ConnectionState.Glucose).presentation.phase)
 }
}
