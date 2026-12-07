package com.example.wearg7.protocol
import com.example.wearg7.bluetooth.G7GattUuids
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
@OptIn(ExperimentalCoroutinesApi::class)
class SessionNotificationRouterTest {
 @Test fun publicationIsDiscardedAndOneIngressLivesUntilClose()=runTest {
  val source=MutableSharedFlow<G7Notification>();val r=SessionNotificationRouter(source,backgroundScope)
  assertEquals(1,source.subscriptionCount.value);r.publication()
  source.emit(G7Notification(G7GattUuids.ControlData,ByteArray(19),1));runCurrent();r.glucose();r.openWindow()
  val received=async { r.glucoseMessages.first() };runCurrent()
  source.emit(G7Notification(G7GattUuids.ControlData,ByteArray(19),2));runCurrent();assertEquals(2L,received.await().sequence)
  r.close();runCurrent();assertEquals(0,source.subscriptionCount.value)
 }
 @Test fun overflowIsExplicit()=runTest {
  val source=MutableSharedFlow<G7Notification>();val r=SessionNotificationRouter(source,backgroundScope)
  repeat(33) { source.emit(G7Notification(G7GattUuids.Authentication,byteArrayOf(1),it+1L));runCurrent() }
  assertEquals(FailureCategory.ReceiveOverflow,r.failure.value?.category);r.close()
 }
}
