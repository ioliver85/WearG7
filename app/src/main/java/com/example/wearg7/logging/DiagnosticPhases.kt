package com.example.wearg7.logging

/** Observador de una secuencia de fases; nunca decide su resultado de negocio. */
class DiagnosticPhases(private val trace: TraceContext, private val operationChanged: (TraceContext?) -> Unit = {}) {
    private var active: Pair<Phase, TraceContext>? = null
    fun enter(phase: Phase) {
        if(active?.first == phase) return
        finish(Outcome.COMPLETED)
        val child=trace.operation()
        active=phase to child
        operationChanged(child)
        child.emit(Event.PHASE_START,phase,Outcome.STARTED)
    }
    fun finish(outcome: Outcome, reason: Reason? = null) {
        val old=active ?: return
        active=null
        old.second.end(Event.PHASE_END,old.first,outcome,reason)
        operationChanged(null)
    }
}
