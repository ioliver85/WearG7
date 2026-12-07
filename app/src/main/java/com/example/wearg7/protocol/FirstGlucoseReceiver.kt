package com.example.wearg7.protocol
import com.example.wearg7.logging.*
import com.example.wearg7.bluetooth.*
import com.example.wearg7.glucose.*
import com.example.wearg7.ui.*
import kotlinx.coroutines.*
import kotlinx.coroutines.selects.select
internal class FirstGlucoseReceiver(private val now:()->Long, private val trace: TraceContext = TraceContext.None) {
 suspend fun receive(session:SessionConnection,router:SessionNotificationRouter,attempt:FirstGlucoseAttempt,update:(FirstGlucosePresentation)->Unit):FirstGlucosePresentation=coroutineScope {
  trace.emit(Event.READING_STATE,Phase.READING,Outcome.STARTED)
  val operation=trace.operation()
  session.diagnosticOperation(operation)
  GlucoseEvidence.sink?.begin(attempt.startedElapsedMs,attempt.deadlineElapsedMs)
  router.glucose();session.glucoseBudget(attempt)
  update(FirstGlucosePresentation(GlucosePhase.Preparing))
  val policy=GlucoseAdmissionPolicy(trace);var candidate:ValidatedReading?=null;var confirmed=false
  val writing=async {
   session.prepareGlucose();router.openWindow()
   trace.emit(Event.READING_STATE,Phase.READING,Outcome.PENDING)
   val completed=CompletableDeferred<Long>()
   session.writeWithCompletion(G7GattUuids.ControlData,byteArrayOf(0x4e)){val at=now();GlucoseEvidence.sink?.confirmed(at);completed.complete(at)}
   check(completed.isCompleted){"Falta callback de escritura"}
   completed.await()
  }
  try {
   val value=withTimeoutOrNull(attempt.remainingMs().coerceAtLeast(1)) {
    while(true) {
     select<Unit> {
      if(!confirmed) writing.onAwait { at ->
       if(at>=attempt.deadlineElapsedMs)throw ConnectionFailure(ConnectionStage.ReceivingGlucose,FailureCategory.Timeout)
       confirmed=true
      }
      router.glucoseQueue.onReceive { n ->
       if(n.receivedElapsedMs!=null && n.receivedElapsedMs>=attempt.startedElapsedMs && n.receivedElapsedMs<attempt.deadlineElapsedMs) {
        policy.accept(n,attempt.generation)?.let{candidate=it}
       }
      }
     }
     if(attempt.remainingMs()==0L)return@withTimeoutOrNull null
     val r=candidate
     if(confirmed && r!=null && ReadingFreshness.classify(r,now())==Freshness.Current && attempt.finish(GlucoseTerminal.Received))
      { GlucoseEvidence.sink?.admitted(now());return@withTimeoutOrNull FirstGlucosePresentation(GlucosePhase.Received,r, freshness=Freshness.Current) }
     update(FirstGlucosePresentation(GlucosePhase.Waiting,if(confirmed)r else null,policy.availability,r?.let{ReadingFreshness.classify(it,now())}?:Freshness.Unknown))
    }
    @Suppress("UNREACHABLE_CODE") null
   }
   value ?: run {
    attempt.finish(GlucoseTerminal.TimedOut)
    val phase=when(attempt.terminal) {
     GlucoseTerminal.Cancelled -> GlucosePhase.Cancelled
     GlucoseTerminal.Failed -> GlucosePhase.Failed
     else -> GlucosePhase.TimedOut
    }
    FirstGlucosePresentation(phase,candidate)
   }
  } catch(e: Exception) {
   trace.emit(Event.READING_STATE,Phase.READING,if(e is CancellationException) Outcome.CANCELLED else Outcome.FAILED,(e as? ConnectionFailure)?.diagnosticReason())
   throw e
  } finally {
   val outcome=when(attempt.terminal) { GlucoseTerminal.Received -> Outcome.COMPLETED; GlucoseTerminal.TimedOut -> Outcome.TIMEOUT; GlucoseTerminal.Cancelled -> Outcome.CANCELLED; else -> Outcome.FAILED }
   operation.end(Event.READING_STATE,Phase.READING,outcome)
   session.diagnosticOperation(null)
   writing.cancel()
  }
 }
}
