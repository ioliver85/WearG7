package com.example.wearg7.protocol

enum class AuthPhase { Challenge, Acceptance }

sealed interface AuthMessage {
    class Challenge(tokenHash: ByteArray, challenge: ByteArray) : AuthMessage {
        private val tokenHash = tokenHash.copyOf()
        private val challenge = challenge.copyOf()
        fun copyTokenHash() = tokenHash.copyOf()
        fun copyChallenge() = challenge.copyOf()
        fun close() { tokenHash.fill(0); challenge.fill(0) }
    }
    data class Status(val auth: Int, val bond: Int) : AuthMessage
    data object BondReady : AuthMessage
}

object AuthMessageCodec {
    fun request(token: ByteArray): ByteArray {
        require(token.size == 8)
        return byteArrayOf(2) + token + byteArrayOf(2)
    }
    fun response(hash: ByteArray): ByteArray {
        require(hash.size == 8)
        return byteArrayOf(4) + hash
    }
    fun parse(bytes: ByteArray, phase: AuthPhase): AuthMessage {
        val stage = if (phase == AuthPhase.Challenge) ConnectionStage.VerifyingRemoteKey else ConnectionStage.Confirming
        fun fail(category: FailureCategory): Nothing = throw ConnectionFailure(stage, category)
        if (bytes.isEmpty()) fail(FailureCategory.InvalidMessage)
        return when (bytes[0].toInt() and 255) {
            3 -> {
                if (bytes.size != 17) fail(FailureCategory.InvalidMessage)
                if (phase != AuthPhase.Challenge) fail(FailureCategory.UnexpectedMessage)
                AuthMessage.Challenge(bytes.copyOfRange(1, 9), bytes.copyOfRange(9, 17))
            }
            5 -> {
                if (bytes.size != 3) fail(FailureCategory.InvalidMessage)
                if (phase != AuthPhase.Acceptance) fail(FailureCategory.UnexpectedMessage)
                AuthMessage.Status(bytes[1].toInt() and 255, bytes[2].toInt() and 255)
            }
            6, 255 -> {
                val ready = bytes.contentEquals(byteArrayOf(6, 25)) || bytes.contentEquals(byteArrayOf(6, 0)) || bytes.contentEquals(byteArrayOf(-1, 6, 1))
                if (!ready) fail(FailureCategory.UnsupportedRemoteStatus)
                if (phase != AuthPhase.Acceptance) fail(FailureCategory.UnexpectedMessage)
                AuthMessage.BondReady
            }
            else -> fail(FailureCategory.UnsupportedRemoteStatus)
        }
    }
}
