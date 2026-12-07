package com.example.wearg7.protocol
import com.example.wearg7.bluetooth.*
import com.example.wearg7.storage.*
import com.example.wearg7.support.*
import com.example.wearg7.ui.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import java.util.UUID
import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FirstGlucoseFlowTest {
 @Test fun synchronousReplyWaitsForWriteAndClosesOnce()=runTest {
  val s=GlucoseSession({testScheduler.currentTime},reply=FirstGlucoseFixtures.packet(),writeDelay=4000)
  val machine=fixtureMachine(s,{testScheduler.currentTime})
  val job=launch {machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))};runCurrent()
  assertTrue((machine.state.value as G7ConnectionState.Glucose).presentation.busy)
  advanceTimeBy(3999);runCurrent();assertFalse(job.isCompleted)
  advanceTimeBy(1);runCurrent();job.join()
  val result=(machine.state.value as G7ConnectionState.Glucose).presentation
  assertEquals(GlucosePhase.Received,result.phase);assertEquals(0L,result.latestReading!!.receivedElapsedMs);assertEquals(1,s.closes);assertEquals(1,s.requests)
 }
 @Test fun storageFailureDoesNotPrepareControl()=runTest {
  val s=GlucoseSession({testScheduler.currentTime},FirstGlucoseFixtures.packet())
  val machine=fixtureMachine(s,{testScheduler.currentTime},CredentialWriter{throw ConnectionFailure(ConnectionStage.Persisting,FailureCategory.StorageFailure)})
  machine.startDiscovery("0123",ConnectionPrerequisites(granted=true));assertEquals(0,s.prepares);assertEquals(0,s.requests)
 }
 @Test fun cancelAfterAuthCannotBecomeAuthenticated()=runTest {
  val s=GlucoseSession({testScheduler.currentTime});val machine=fixtureMachine(s,{testScheduler.currentTime})
  val job=launch{machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))};runCurrent();machine.cancel();job.join()
  assertEquals(GlucosePhase.Cancelled,(machine.state.value as G7ConnectionState.Glucose).presentation.phase);assertEquals(1,s.closes)
 }
 @Test fun silenceEndsAt120SecondsAndOldReadingDoesNotSucceed()=runTest {
  val s=GlucoseSession({testScheduler.currentTime},FirstGlucoseFixtures.packet(age=700));val machine=fixtureMachine(s,{testScheduler.currentTime})
  val job=launch{machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))};runCurrent();advanceTimeBy(119999);runCurrent();assertFalse(job.isCompleted)
  advanceTimeBy(1);runCurrent();job.join();assertEquals(GlucosePhase.TimedOut,(machine.state.value as G7ConnectionState.Glucose).presentation.phase);assertEquals(1,s.closes)
 }
 @Test fun invalidAndDuplicateOldDataDoNotRenewWait()=runTest {
  val s=GlucoseSession({testScheduler.currentTime});val m=fixtureMachine(s,{testScheduler.currentTime})
  val j=launch{m.startDiscovery("0123",ConnectionPrerequisites(granted=true))};runCurrent()
  repeat(4){advanceTimeBy(20000);s.send(FirstGlucoseFixtures.packet(age=700));s.send(FirstGlucoseFixtures.packet(status=3));runCurrent()}
  advanceTimeBy(40000);runCurrent();j.join();assertEquals(120000L,testScheduler.currentTime)
  assertEquals(GlucosePhase.TimedOut,(m.state.value as G7ConnectionState.Glucose).presentation.phase)
 }
 @Test fun oldThenNewAndWarmingNeverFabricatesAGlucose()=runTest {
  val s=GlucoseSession({testScheduler.currentTime});val m=fixtureMachine(s,{testScheduler.currentTime})
  val j=launch{m.startDiscovery("0123",ConnectionPrerequisites(granted=true))};runCurrent()
  s.send(FirstGlucoseFixtures.packet(state=2));runCurrent();assertNull((m.state.value as G7ConnectionState.Glucose).presentation.latestReading)
  s.send(FirstGlucoseFixtures.packet(age=700,sequence=12));runCurrent();assertFalse(j.isCompleted)
  s.send(FirstGlucoseFixtures.packet(age=2,sequence=13));runCurrent();j.join()
  assertEquals(GlucosePhase.Received,(m.state.value as G7ConnectionState.Glucose).presentation.phase)
 }

}
internal class GlucoseSession(val now:()->Long,val reply:ByteArray?=null,val writeDelay:Long=0,val failWrite:Boolean=false):SessionConnection {
 private val input=MutableSharedFlow<G7Notification>()
 override val notifications=input.asSharedFlow()
 override val disconnected=CompletableDeferred<ConnectionFailure>()
 override val payloadSize=20
 var prepares=0;var requests=0;var closes=0;var seq=0L
 override suspend fun prepareAuthentication(){}
 override suspend fun prepareGlucose(){prepares++}
 override suspend fun write(characteristic:UUID,data:ByteArray){}
 override suspend fun writeWithCompletion(characteristic:UUID,data:ByteArray,completed:(Long)->Unit) {
  requests++;reply?.let{send(it)};delay(writeDelay)
  if(failWrite)throw ConnectionFailure(ConnectionStage.ReceivingGlucose,FailureCategory.Platform)
  completed(++seq)
 }
 suspend fun send(b:ByteArray){input.emit(G7Notification(G7GattUuids.ControlData,b,++seq,now(),Instant.EPOCH))}
 fun disconnect(){disconnected.complete(ConnectionFailure(ConnectionStage.ReceivingGlucose,FailureCategory.Disconnected))}
 override fun close(){if(closes==0){closes++;disconnect()}}
}
internal fun fixtureMachine(session:SessionConnection,now:()->Long,writer:CredentialWriter=CredentialWriter{completePublication(it)},
    onReadingAdmitted: (String, com.example.wearg7.glucose.ValidatedReading, Long) -> Unit = { _, _, _ -> },
):G7StateMachine = G7StateMachine(
 object:com.example.wearg7.support.TestCandidateScanner() {override suspend fun findSensor()=ScanOutcome.Unique(SensorCandidate("synthetic",Any()))},
 object:GattConnector{override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit)=session},writer,now=now,pair={_,_,a,_->acceptedResult(a.attemptId)},automaticRecovery=false,onReadingAdmitted=onReadingAdmitted)
