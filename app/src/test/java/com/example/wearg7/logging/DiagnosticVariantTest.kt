package com.example.wearg7.logging
import com.example.wearg7.BuildConfig
import org.junit.Assert.*
import org.junit.Test

class DiagnosticVariantTest {
    @Test fun productionWiringFollowsVariant() { assertEquals(BuildConfig.DEBUG,G7Logger.root.enabled) }
    @Test fun disabledDoesNotReadClockOrEmit() {
        var calls=0
        val t=TraceContext.create(false,DiagnosticSink{calls++},{error("Clock must not be read")}).journey().attempt()
        Event.entries.forEach { t.emit(it,Phase.SEARCH) }
        t.end(Event.ATTEMPT_END,Phase.SEARCH,Outcome.CANCELLED)
        assertEquals(0,calls)
        assertFalse(ScanDiagnostics(t).enabled)
    }
}
