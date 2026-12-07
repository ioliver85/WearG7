package com.example.wearg7.logging

import java.util.concurrent.atomic.AtomicLong
import com.example.wearg7.protocol.FailureEvidence
import com.example.wearg7.protocol.ControlType

/** Contexto efímero; no contiene referencias a datos de dominio ni objetos Android. */
class TraceContext private constructor(
    private val session: Session, private val journeyId: Long? = null,
    private val attemptId: Long? = null, private val operationId: Long? = null,
    private val cycleId: Long? = null,
) {
    private class Session(val enabled: Boolean, val sink: DiagnosticSink, val clock: () -> Long) {
        val process = java.util.UUID.randomUUID().toString()
        val ids = AtomicLong()
        val sequence = AtomicLong()
        val gate = Any()
    }
    private var closed = false
    val enabled get() = session.enabled
    internal fun elapsedSince(startMs: Long?): Long? =
        if (enabled && startMs != null) runCatching { session.clock() - startMs }.getOrNull()?.takeIf { it >= 0 }
        else null
    fun journey() = child(journey = session.ids.incrementAndGet(), attempt = null, operation = null, cycle = null)
    fun attempt(): TraceContext { check(journeyId != null); return child(attempt = session.ids.incrementAndGet(), operation = null) }
    fun operation() = child(operation = session.ids.incrementAndGet())
    fun cycle() = child(cycle = session.ids.incrementAndGet(), operation = null)
    fun withoutOperation() = child(operation = null)
    private fun child(journey: Long? = journeyId, attempt: Long? = attemptId, operation: Long? = operationId, cycle: Long? = cycleId) =
        TraceContext(session, journey, attempt, operation, cycle)

    fun emit(event: Event, phase: Phase, outcome: Outcome? = null, reason: Reason? = null,
        status: Int? = null, channel: DiagnosticChannel? = null, durationMs: Long? = null,
        waitMs: Long? = null, count: Int? = null, retry: Int? = null,
        evidence: FailureEvidence? = null, expectedChannel: DiagnosticChannel? = null,
        receivedChannel: DiagnosticChannel? = null, controlType: ControlType? = null,
        opcode: Int? = null, messageLength: Int? = null, authStatus: Int? = null, bondStatus: Int? = null) {
        send(false,event,phase,outcome,reason,status,channel,durationMs,waitMs,count,retry,evidence,expectedChannel,receivedChannel,controlType,opcode,messageLength,authStatus,bondStatus)
    }
    fun end(event: Event, phase: Phase, outcome: Outcome, reason: Reason? = null) {
        send(true,event,phase,outcome,reason,null,null,null,null,null,null)
    }
    private fun send(terminal: Boolean, event: Event, phase: Phase, outcome: Outcome?, reason: Reason?,
        status: Int?, channel: DiagnosticChannel?, durationMs: Long?, waitMs: Long?, count: Int?, retry: Int?,
        evidence: FailureEvidence? = null, expectedChannel: DiagnosticChannel? = null,
        receivedChannel: DiagnosticChannel? = null, controlType: ControlType? = null,
        opcode: Int? = null, messageLength: Int? = null, authStatus: Int? = null, bondStatus: Int? = null) {
        if (!enabled) return
        try {
            if (durationMs != null && durationMs < 0 || waitMs != null && waitMs < 0 ||
                count != null && count < 0 || retry != null && retry !in 0..3) return
            if(opcode != null && opcode !in 0..255 || messageLength != null && messageLength < 0) return
            if(authStatus != null && authStatus !in 0..255 || bondStatus != null && bondStatus !in 0..255) return
            synchronized(session.gate) {
                if (closed) return
                if (terminal) closed = true
                val severity = when {
                    outcome == Outcome.FAILED -> Severity.ERROR
                    outcome in listOf(Outcome.REJECTED,Outcome.TIMEOUT,Outcome.CANCELLED,Outcome.PENDING,Outcome.UNRESOLVED) -> Severity.WARN
                    event in listOf(Event.SCAN_ACTIVE,Event.DIAGNOSTIC_SUMMARY,Event.CALLBACK_DISCARDED,Event.CALLBACK_OBSERVED) -> Severity.DEBUG
                    else -> Severity.INFO
                }
                session.sink.emit(DiagnosticEvent(session.process,session.sequence.incrementAndGet(),session.clock(),
                    journeyId,attemptId,operationId,cycleId,event,phase,outcome,reason,status,channel,durationMs,waitMs,count,retry,severity,evidence,expectedChannel,receivedChannel,controlType,opcode,messageLength,authStatus,bondStatus))
            }
        } catch (_: Exception) { /* Un fallo de diagnóstico nunca decide el protocolo. */ }
    }
    companion object {
        fun create(enabled: Boolean, sink: DiagnosticSink, clock: () -> Long = { android.os.SystemClock.elapsedRealtime() }) =
            TraceContext(Session(enabled,sink,clock))
        val None = create(false, DiagnosticSink {})
    }
}
