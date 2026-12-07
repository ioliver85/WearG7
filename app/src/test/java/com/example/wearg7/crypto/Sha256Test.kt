package com.example.wearg7.crypto

import org.junit.Assert.assertEquals
import org.junit.Test

class Sha256Test {
    @Test
    fun hashesKnownVector() {
        val digest = Sha256.hash("abc".encodeToByteArray())
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            digest.joinToString("") { "%02x".format(it) },
        )
    }
}
