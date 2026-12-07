package com.example.wearg7.logging
import com.example.wearg7.support.DiagnosticFixtures
import org.junit.Assert.*
import org.junit.Test

class DiagnosticPrivacyTest {
    @Test fun serializedSchemaHasOnlyAllowedFields() {
        val f=DiagnosticFixtures(); val t=f.root.journey().attempt().operation()
        Event.entries.forEach { t.emit(it,Phase.AUTHENTICATION,Outcome.FAILED,Reason.AUTHENTICATION,status=133) }
        val allowed=setOf("v","event","process","seq","elapsedMs","phase","journey","attempt","operation","cycle","outcome","reason","status","channel","durationMs","waitMs","count","retry","evidence","expectedChannel","receivedChannel","controlType","opcode","messageLength")
        f.lines().forEach { line ->
            assertFalse(line.contains('\n'))
            assertTrue(line.split(' ').all { it.substringBefore('=') in allowed })
        }
        assertTrue(DiagnosticEvent::class.java.declaredFields.none{Throwable::class.java.isAssignableFrom(it.type)||it.type==ByteArray::class.java})
    }
    @Test fun exceptionTextNeverEscapesThroughSinkFailure() {
        val secret="synthetic-secret-certificate-payload"
        val t=TraceContext.create(true,DiagnosticSink{throw IllegalStateException(secret)}).journey()
        t.emit(Event.JOURNEY_REQUEST,Phase.ADMISSION)
        t.end(Event.JOURNEY_END,Phase.ADMISSION,Outcome.FAILED)
    }
}
