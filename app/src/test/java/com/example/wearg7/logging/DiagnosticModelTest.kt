package com.example.wearg7.logging
import org.junit.Assert.*
import org.junit.Test

class DiagnosticModelTest {
    @Test fun sequenceOrdersConcurrentEmitters() {
        val events=java.util.Collections.synchronizedList(mutableListOf<DiagnosticEvent>())
        val root=TraceContext.create(true,DiagnosticSink{events.add(it)},{0L})
        val threads=List(4){ Thread { val t=root.journey();repeat(100){t.emit(Event.JOURNEY_REQUEST,Phase.ADMISSION)} } }
        threads.forEach{it.start()};threads.forEach{it.join(2000)}
        assertTrue(threads.none{it.isAlive});assertEquals(400,events.size)
        assertEquals(events.map{it.sequence}.sorted(),events.map{it.sequence})
        assertEquals(400,events.map{it.sequence}.distinct().size)
    }
    @Test fun hierarchyAndClosedActivity() {
        val events = mutableListOf<DiagnosticEvent>()
        val root = TraceContext.create(true, DiagnosticSink { events.add(it) }, { 123L }).journey().attempt()
        val scan = root.operation()
        scan.emit(Event.SCAN_START, Phase.SEARCH)
        scan.end(Event.SCAN_STOP, Phase.SEARCH, Outcome.COMPLETED)
        scan.emit(Event.SCAN_ACTIVE, Phase.SEARCH)
        scan.end(Event.SCAN_STOP, Phase.SEARCH, Outcome.COMPLETED)
        assertEquals(listOf(Event.SCAN_START, Event.SCAN_STOP), events.map { it.event })
        assertTrue(events.all { it.journey != null && it.attempt != null && it.operation != null })
        assertTrue(events[1].sequence > events[0].sequence)
    }
    @Test fun disabledAndThrowingSinkDoNotAffectFlow() {
        var calls = 0
        TraceContext.create(false, DiagnosticSink { calls++ }).journey().emit(Event.JOURNEY_REQUEST, Phase.ADMISSION)
        assertEquals(0, calls)
        TraceContext.create(true, DiagnosticSink { throw IllegalStateException("synthetic-secret") })
            .journey().emit(Event.JOURNEY_REQUEST, Phase.ADMISSION)
    }
    @Test fun invalidCountersAreRejectedWithoutEmission() {
        val events = mutableListOf<DiagnosticEvent>()
        TraceContext.create(true, DiagnosticSink { events.add(it) }).journey()
            .emit(Event.DIAGNOSTIC_SUMMARY, Phase.SEARCH, count = -1)
        assertTrue(events.isEmpty())
    }
}
