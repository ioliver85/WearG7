package com.example.wearg7.protocol
import com.example.wearg7.logging.*
import com.example.wearg7.bluetooth.G7GattUuids
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
/** Único ingreso físico; transición de fase sin replay de datos previos. */
internal class SessionNotificationRouter(source:Flow<G7Notification>,scope:CoroutineScope,private val trace:TraceContext=TraceContext.None) {
 private enum class Phase { Auth, Publication, Glucose, Closed }
 private val gate=Any()
 private var phase=Phase.Auth
 private var window=false
 private var lastSequence=0L
 private var boundary=0L
 private val discarded=java.util.concurrent.atomic.AtomicInteger()
 private val queue=Channel<G7Notification>(32)
 private val problem=MutableStateFlow<ConnectionFailure?>(null)
 val failure=problem.asStateFlow()
 val glucoseQueue:kotlinx.coroutines.channels.ReceiveChannel<G7Notification> get()=queue
 val authenticationMessages:Flow<G7Notification> get()=queue.receiveAsFlow()
 val glucoseMessages:Flow<G7Notification> get()=queue.receiveAsFlow()
 private val job=scope.launch(start=CoroutineStart.UNDISPATCHED) {
  source.collect { item -> synchronized(gate) {
   lastSequence=maxOf(lastSequence,item.sequence)
   if(phase==Phase.Closed || phase==Phase.Publication){discarded.incrementAndGet();return@synchronized}
   if(phase==Phase.Glucose && (!window || item.characteristic!=G7GattUuids.ControlData || item.sequence<=boundary || item.payload.size!=19))return@synchronized
   if(item.payload.size>160 || queue.trySend(item.copy(payload=item.payload.copyOf())).isFailure) {
    val error=ConnectionFailure(if(phase==Phase.Auth)ConnectionStage.Authentication else ConnectionStage.ReceivingGlucose,FailureCategory.ReceiveOverflow)
    problem.value=error;queue.close(error);phase=Phase.Closed
   }
  } }
 }
 private fun drain() { while(queue.tryReceive().isSuccess){} }
 fun publication()=synchronized(gate) { phase=Phase.Publication;window=false;drain() }
 fun glucose()=synchronized(gate) { check(phase==Phase.Publication);drain();phase=Phase.Glucose;window=false }
 fun openWindow()=synchronized(gate) { check(phase==Phase.Glucose);boundary=lastSequence;window=true }
 fun close() { trace.emit(Event.DIAGNOSTIC_SUMMARY,com.example.wearg7.logging.Phase.READING,count=discarded.get()); synchronized(gate) {phase=Phase.Closed;queue.cancel()};job.cancel() }
}
