package com.example.wearg7.glucose

import java.time.Instant
import org.junit.Assert.*
import org.junit.Test

class FirstGlucoseParserRegressionTest {
    private fun packet() = ByteArray(19).also { it[0]=0x4e; it[10]=2; it[12]=100; it[14]=6 }
    @Test fun ageIsSeconds() {
        val at=Instant.parse("2026-01-01T00:00:00Z")
        assertEquals(at.minusSeconds(2), G7EgvParser.parse(packet(),at).timestamp)
    }
    @Test fun displayOnlyComesFromHighNibble() {
        assertTrue(G7EgvParser.parse(packet().also { it[13]=0x10 }).displayOnly)
        assertFalse(G7EgvParser.parse(packet().also { it[18]=1 }).displayOnly)
    }
}
