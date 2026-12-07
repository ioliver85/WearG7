package com.example.wearg7.support
import com.example.wearg7.logging.*
import java.util.Collections

class DiagnosticFixtures(clock:()->Long = { 0L }) {
    val events: MutableList<DiagnosticEvent> = Collections.synchronizedList(mutableListOf())
    val root=TraceContext.create(true,DiagnosticSink { events.add(it) },clock)
    fun lines()=events.map { it.line() }
}
