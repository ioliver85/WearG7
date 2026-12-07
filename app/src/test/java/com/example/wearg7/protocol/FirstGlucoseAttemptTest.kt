package com.example.wearg7.protocol
import org.junit.Assert.*
import org.junit.Test
class FirstGlucoseAttemptTest {
 @Test fun equalityExpiresAndTerminalCannotChange() { var t=0L;val a=FirstGlucoseAttempt(1,{t});t=119999;assertEquals(1L,a.remainingMs(5000));t=120000;assertFalse(a.finish(GlucoseTerminal.Received));assertEquals(GlucoseTerminal.TimedOut,a.terminal);assertFalse(a.finish(GlucoseTerminal.Cancelled)) }
 @Test fun cancellationIsImmutable() { val a=FirstGlucoseAttempt(1,{0L});assertTrue(a.finish(GlucoseTerminal.Cancelled));assertFalse(a.finish(GlucoseTerminal.Received)) }
}
