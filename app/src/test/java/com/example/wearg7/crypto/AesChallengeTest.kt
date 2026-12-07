package com.example.wearg7.crypto

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AesChallengeTest {
    @Test fun wrongHashKeyTokenAndLengthNeverVerify() {
        val key = ByteArray(16) { it.toByte() }
        val token = ByteArray(8) { (it + 16).toByte() }
        val expected = byteArrayOf(0xda.toByte(), 0x7f, 0x3d, 0xf3.toByte(), 0x89.toByte(), 0x3d, 0xa7.toByte(), 0xc0.toByte())
        org.junit.Assert.assertFalse(AesChallenge.verify(key, token, expected.copyOf().apply { this[0] = (this[0].toInt() xor 1).toByte() }))
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { AesChallenge.verify(ByteArray(17),token,expected) }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { AesChallenge.verify(key,ByteArray(7),expected) }
        org.junit.Assert.assertFalse(AesChallenge.verify(key, token, expected.copyOf(7)))
        org.junit.Assert.assertFalse(AesChallenge.verify(key, token, expected.copyOf(9)))
        org.junit.Assert.assertFalse(AesChallenge.verify(key.copyOf().apply {this[0] = 42}, token, expected))
        org.junit.Assert.assertFalse(AesChallenge.verify(key, token.copyOf().apply {this[0] = 42}, expected))
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { AesChallenge.response(ByteArray(15), token) }
        org.junit.Assert.assertThrows(IllegalArgumentException::class.java) { AesChallenge.response(key, ByteArray(9)) }
    }
    @Test
    fun encryptsKnownVectorWithoutPadding() {
        val key = byteArrayOf(
            0x00, 0x01, 0x02, 0x03,
            0x04, 0x05, 0x06, 0x07,
            0x08, 0x09, 0x0A, 0x0B,
            0x0C, 0x0D, 0x0E, 0x0F,
        )
        val random8 = byteArrayOf(
            0x10, 0x11, 0x12, 0x13,
            0x14, 0x15, 0x16, 0x17,
        )

        val response = AesChallenge.response(key, random8)

        assertArrayEquals(
            byteArrayOf(
                0xDA.toByte(), 0x7F, 0x3D, 0xF3.toByte(),
                0x89.toByte(), 0x3D, 0xA7.toByte(), 0xC0.toByte(),
            ),
            response,
        )
        assertTrue(AesChallenge.verify(key, random8, response))
    }
}
