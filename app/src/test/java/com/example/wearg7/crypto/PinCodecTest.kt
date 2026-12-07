package com.example.wearg7.crypto

import java.math.BigInteger
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test

class PinCodecTest {
    @org.junit.Test fun rejectsUnicodeDigitsAndKeepsLeadingZero() {
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { PinCodec.asciiBytes("١٢٣٤") }
        org.junit.Assert.assertArrayEquals(byteArrayOf(48, 49, 50, 51), PinCodec.asciiBytes("0123"))
    }
    @Test
    fun convertsPinToAsciiBigInteger() {
        assertArrayEquals(byteArrayOf(0x31, 0x31, 0x35, 0x35), PinCodec.asciiBytes("1155"))
        assertEquals(BigInteger("31313535", 16), PinCodec.toBigInteger("1155"))
    }

    @Test
    fun normalizesBigIntegerTo32Bytes() {
        val bytes = BigInteger("1234ABCD", 16).toFixedLength32()
        assertEquals(32, bytes.size)
        assertEquals("1234abcd", bytes.takeLast(4).joinToString("") { "%02x".format(it) })
    }
}
