package com.example.wearg7.glucose

import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class G7EgvParserTest {
    @Test
    fun parsesEgvPayload() {
        val receivedAt = Instant.parse("2026-08-13T10:00:00Z")
        val packet = byteArrayOf(
            0x4E,
            0x00,
            0x78, 0x56, 0x34, 0x12,
            0x22, 0x11,
            0x00, 0x00,
            0x02, 0x00,
            0x96.toByte(), 0x10,
            0x05,
            0x0A,
            0x97.toByte(), 0x00,
            0x00,
        )

        val reading = G7EgvParser.parse(packet, receivedAt)

        assertEquals(150, reading.glucoseMgDl)
        assertEquals(1.0, reading.trendRate!!, 0.0)
        assertEquals(151, reading.predictedGlucose)
        assertEquals(5, reading.algorithmState)
        org.junit.Assert.assertTrue(reading.displayOnly)
        assertEquals(Instant.parse("2026-08-13T09:59:58Z"), reading.timestamp)
    }

    @Test
    fun handlesUnknownTrend() {
        val packet = byteArrayOf(
            0x4E,
            0x00,
            0, 0, 0, 0,
            0, 0,
            0, 0,
            0, 0,
            0x64, 0x00,
            0x00,
            0x7F,
            0x00, 0x00,
            0x01,
        )

        val reading = G7EgvParser.parse(packet, Instant.parse("2026-08-13T10:00:00Z"))
        assertNull(reading.trendRate)
        assertFalse(reading.displayOnly)
    }
}
