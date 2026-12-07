package com.example.wearg7.crypto

import java.security.MessageDigest

object Sha256 {
    fun hash(input: ByteArray): ByteArray = MessageDigest.getInstance("SHA-256").digest(input)
}
