package com.example.wearg7
import com.example.wearg7.protocol.*
import com.example.wearg7.bluetooth.*
import com.example.wearg7.storage.*
import com.example.wearg7.support.*
import com.example.wearg7.ui.*
import androidx.lifecycle.ViewModelStore
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)
class FirstGlucoseLifecycleTest {
 @Test fun hidingManualSearchKeepsItRunningUntilCancel() = runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler))
  val scanner = ManualSearchScanner(kotlinx.coroutines.flow.flow { awaitCancellation() })
  val fixture = ManualSearchFixture({ testScheduler.currentTime }, scanner)
  val vm = MainViewModel(scanner, fixture.connector, fixture.writer, fixture.machine)
  val store = ViewModelStore()
  store.put("manual-search", vm)
  try {
   vm.onPinChanged("0123")
   vm.refresh(ConnectionPrerequisites(granted = true))
   vm.startDiscovery()
   runCurrent()
   assertEquals(G7ConnectionState.Scanning, vm.state.value)
   vm.onHostStopped()
   advanceTimeBy(720_000)
   runCurrent()
   vm.onHostStarted()
   assertEquals(G7ConnectionState.Scanning, vm.state.value)
   assertEquals(1, scanner.searches)
   vm.cancel()
   runCurrent()
   assertEquals(G7ConnectionState.Idle, vm.state.value)
   assertEquals(1, scanner.closes)
   assertEquals(1, fixture.releases)
   assertEquals(0, fixture.connections)
  } finally {
   store.clear()
   runCurrent()
   Dispatchers.resetMain()
  }
 }
 @Test fun minimizingAfterReadingKeepsScreenAndOriginalAge()=runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler))
  val session=GlucoseSession({testScheduler.currentTime},FirstGlucoseFixtures.packet())
  val machine=fixtureMachine(session,{testScheduler.currentTime})
  val scanner=object:TestCandidateScanner(){override suspend fun findSensor():ScanOutcome=error("sin nueva búsqueda")}
  val connector=object:GattConnector{override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection=error("sin nuevo GATT")}
  val vm=MainViewModel(scanner,connector,CredentialWriter{},machine)
  val store=ViewModelStore();store.put("vm",vm)
  try {
   vm.onPinChanged("0123");vm.refresh(ConnectionPrerequisites(granted=true));vm.startDiscovery();runCurrent()
   val received=vm.state.value as G7ConnectionState.Glucose
   assertEquals(GlucosePhase.Received,received.presentation.phase)
   repeat(3) {
    vm.onHostStopped();runCurrent();advanceTimeBy(240_000);runCurrent()
    vm.onHostStarted();vm.refresh(ConnectionPrerequisites(granted=true));runCurrent()
    assertEquals(received,vm.state.value)
   }
   assertTrue(received.presentation.text(testScheduler.currentTime).contains("Lectura desactualizada"))
   assertEquals(1,session.requests);assertEquals(1,session.closes)
   vm.stop();runCurrent();assertEquals(G7ConnectionState.Idle,vm.state.value)
  } finally {store.clear();runCurrent();Dispatchers.resetMain()}
 }
 @Test fun minimizingWhileWaitingClosesWithoutRestartOnReturn()=runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler))
  val session=GlucoseSession({testScheduler.currentTime})
  val f=RecoveryFixture({testScheduler.currentTime},listOf(session))
  val vm=MainViewModel(f.scanner,f.connector,f.writer,f.machine)
  val store=ViewModelStore();store.put("vm",vm)
  try {
   vm.onPinChanged("0123");vm.refresh(ConnectionPrerequisites(granted=true));vm.startDiscovery();runCurrent()
   vm.onHostStopped();runCurrent();vm.onHostStarted();runCurrent()
   assertEquals(GlucosePhase.Cancelled,(vm.state.value as G7ConnectionState.Glucose).presentation.phase)
   advanceTimeBy(600_000);runCurrent()
   assertEquals(1,session.closes);assertEquals(1,f.connects);assertEquals(1,f.releases)
  } finally {store.clear();runCurrent();Dispatchers.resetMain()}
 }
 @Test fun stopAndClearDuringRecoveryPauseDoNotRestoreTheCycle()=runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler))
  val s=GlucoseSession({testScheduler.currentTime})
  val f=RecoveryFixture({testScheduler.currentTime},listOf(s))
  val vm=MainViewModel(f.scanner,f.connector,f.writer,f.machine)
  val store=ViewModelStore();store.put("recovery",vm)
  try {
   vm.onPinChanged("0123");vm.refresh(ConnectionPrerequisites(granted=true));vm.startDiscovery()
   runCurrent();s.disconnect();runCurrent()
   assertTrue(vm.state.value is G7ConnectionState.Recovering)
   vm.stop();store.clear();runCurrent();advanceTimeBy(600000);runCurrent()
   assertEquals(1,f.connects);assertEquals(1,f.releases)
   val fresh=MainViewModel(f.scanner,f.connector,f.writer)
   fresh.refresh(ConnectionPrerequisites(granted=true));runCurrent()
   assertEquals(G7ConnectionState.Idle,fresh.state.value)
   val other=ViewModelStore();other.put("fresh",fresh);other.clear()
  } finally {store.clear();Dispatchers.resetMain()}
 }
 @Test fun tenCyclesReleaseEverySessionAndNeverCrossReadings()=runTest {
  repeat(10) { i ->
   val s=GlucoseSession({testScheduler.currentTime},if(i%3==0)FirstGlucoseFixtures.packet(glucose=100+i) else null)
   val m=fixtureMachine(s,{testScheduler.currentTime});val j=launch{m.startDiscovery("0123",ConnectionPrerequisites(granted=true))};runCurrent()
   if(i%3==1)m.cancel()
   if(i%3==2)advanceTimeBy(120000)
   runCurrent();j.join();assertEquals(1,s.closes)
   val result=(m.state.value as G7ConnectionState.Glucose).presentation
   assertEquals(if(i%3==0)GlucosePhase.Received else if(i%3==1)GlucosePhase.Cancelled else GlucosePhase.TimedOut,result.phase)
   if(i%3==0)assertEquals(100+i,result.latestReading!!.glucoseMgDl)
   m.discardReading();assertFalse(m.state.value is G7ConnectionState.Glucose && (m.state.value as G7ConnectionState.Glucose).presentation.latestReading!=null)
  }
 }
 @Test fun stopClearAndRecreationDoNotRestartReceiving()=runTest {
  Dispatchers.setMain(StandardTestDispatcher(testScheduler))
  val s=GlucoseSession({testScheduler.currentTime});val m=fixtureMachine(s,{testScheduler.currentTime})
  val scanner=object:com.example.wearg7.support.TestCandidateScanner() {override suspend fun findSensor():ScanOutcome=error("no nueva búsqueda")}
  val connector=object:com.example.wearg7.bluetooth.GattConnector {override suspend fun connect(c:SensorCandidate,p:(ConnectionStage)->Unit):com.example.wearg7.bluetooth.SessionConnection=error("no nuevo GATT")}
  val store=ViewModelStore();val vm=MainViewModel(scanner,connector,CredentialWriter{},m);store.put("vm",vm)
  try {
   vm.onPinChanged("0123");vm.refresh(ConnectionPrerequisites(granted=true));vm.startDiscovery();runCurrent();vm.stop();runCurrent();store.clear();runCurrent()
   assertEquals(1,s.requests);assertEquals(1,s.closes)
   val fresh=MainViewModel(scanner,connector,CredentialWriter{});fresh.refresh(ConnectionPrerequisites(granted=true));runCurrent();assertEquals(G7ConnectionState.Idle,fresh.state.value)
   val extra=ViewModelStore();extra.put("fresh",fresh);extra.clear()
  } finally {store.clear();Dispatchers.resetMain()}
 }
 @Test fun reservationLastsUntilGattCloseAndRejectsSecondMachine()=runTest {
  var held=false;var releases=0
  val s=GlucoseSession({testScheduler.currentTime})
  val writer=object:CredentialWriter {
   override suspend fun acquire():Boolean {if(held)return false;held=true;return true}
   override suspend fun publish(p:ConfirmedPublication){completePublication(p)}
   override fun release(){assertEquals(1,s.closes);held=false;releases++}
  }
  val a=fixtureMachine(s,{testScheduler.currentTime},writer);val otherSession=GlucoseSession({testScheduler.currentTime})
  val b=fixtureMachine(otherSession,{testScheduler.currentTime},writer)
  val j=launch{a.startDiscovery("0123",ConnectionPrerequisites(granted=true))};runCurrent();b.startDiscovery("0123",ConnectionPrerequisites(granted=true))
  assertEquals(G7ConnectionState.AdmissionBlocked,b.state.value);assertEquals(0,otherSession.requests);assertTrue(held)
  a.cancel();j.join();assertFalse(held);assertEquals(1,releases)
 }
}
