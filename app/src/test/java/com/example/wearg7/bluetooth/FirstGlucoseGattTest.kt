package com.example.wearg7.bluetooth
import com.example.wearg7.protocol.*
import com.example.wearg7.support.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)
class FirstGlucoseGattTest {
 @Test fun controlHasExactCapabilitiesAndNoIndicationFallback() {
  assertTrue(G7ChannelPolicy.supported(G7GattUuids.ControlData,8 or 16,true))
  assertFalse(G7ChannelPolicy.supported(G7GattUuids.ControlData,8 or 32,true))
  assertFalse(G7ChannelPolicy.supported(G7GattUuids.ControlData,8 or 16,false))
  assertEquals(GattWritePolicy.WithResponse,G7ChannelPolicy.writePolicy(G7GattUuids.ControlData))
 }
 @Test fun completedAuthenticationBudgetIsReplacedAndOperationsRemainBounded()=runTest {
  val p=FakeGattPlatform();val s=GattSession(p);s.open{};val auth=AuthenticationAttempt(1,{testScheduler.currentTime})
  completePublication(com.example.wearg7.storage.ConfirmedPublication(acceptedResult(1),auth));s.authenticationBudget(auth)
  s.glucoseBudget(FirstGlucoseAttempt(1,{testScheduler.currentTime}));s.prepareGlucose();assertEquals(1,p.subscriptions)
  p.automatic=false
  val job=async{runCatching{s.write(G7GattUuids.ControlData,byteArrayOf(0x4e))}};runCurrent();advanceTimeBy(5000);runCurrent()
  assertTrue(job.await().isFailure);assertEquals(1,p.closes);assertEquals(0,s.pendingCount)
 }
}
