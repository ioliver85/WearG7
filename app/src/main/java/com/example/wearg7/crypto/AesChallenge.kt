package com.example.wearg7.crypto

import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec

object AesChallenge {
    fun response(sharedKey: ByteArray, random8: ByteArray): ByteArray {
        require(sharedKey.size == 16) { "AES-128 requires a 16-byte shared key." }
        require(random8.size == 8) { "Dexcom fast auth challenge requires exactly 8 random bytes." }

        val cipher = Cipher.getInstance("AES/ECB/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(sharedKey, "AES"))
        val encrypted = cipher.doFinal(random8 + random8)
        return encrypted.copyOfRange(0, 8)
    }

    fun verify(sharedKey: ByteArray, random8: ByteArray, response: ByteArray): Boolean {
        if (response.size != 8) return false
        val expected = this.response(sharedKey, random8)
        return try { java.security.MessageDigest.isEqual(expected, response) }
        finally { expected.fill(0) }
    }
}
