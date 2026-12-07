package com.example.wearg7.logging

import kotlinx.coroutines.*

/** Estado exclusivamente diagnóstico y acotado, independiente de la selección BLE. */
class ScanDiagnostics(trace: TraceContext) {
    private val context=trace.operation()
    private val seen=mutableSetOf<String>()
    private val gate=Any()
    private var closed=false
    private var count=0
    val enabled=trace.enabled
    fun start() = context.emit(Event.SCAN_START,Phase.SEARCH)
    fun candidate(key: String) {
        if(!enabled) return
        val fresh=synchronized(gate) {
            if(closed) return
            if(count<Int.MAX_VALUE) count++
            seen.size<32 && seen.add(key)
        }
        if(fresh) context.emit(Event.SCAN_CANDIDATE,Phase.SEARCH)
    }
    fun active() = context.emit(Event.SCAN_ACTIVE,Phase.SEARCH,count=synchronized(gate){count})
    suspend fun heartbeat() { while(currentCoroutineContext().isActive) { delay(30_000); active() } }
    fun close() {
        val total=synchronized(gate) { if(closed)return;closed=true;seen.clear();count }
        context.emit(Event.DIAGNOSTIC_SUMMARY,Phase.SEARCH,count=total)
        context.end(Event.SCAN_STOP,Phase.SEARCH,Outcome.COMPLETED)
    }
}
