package com.example.wearg7.protocol

import com.example.wearg7.crypto.G7JPake

/** Sin data class/toString de secretos. BigInteger/JVM no garantizan borrado físico. */
internal class ProvisionalSessionMaterial(session: G7JPake.Session, val attemptId: Long = 0) : AutoCloseable {
    var session: G7JPake.Session? = session; private set
    private var acceptedRounds = 0
    fun acceptRound(round: ValidatedRound) {
        if (session == null || round.attemptId != attemptId || round.round != acceptedRounds + 1)
            throw ConnectionFailure(ConnectionStage.Authentication, FailureCategory.UnexpectedMessage)
        acceptedRounds++
    }
    override fun toString() = "ProvisionalSessionMaterial(redactado)"
    private var sharedKey: ByteArray? = null
    private var token: ByteArray? = null
    fun installKey(key: ByteArray) { require(key.size == 16); sharedKey?.fill(0); sharedKey = key.copyOf() }
    fun installToken(value: ByteArray) { require(value.size == 8); token?.fill(0); token = value.copyOf() }
    fun copyKey(): ByteArray = checkNotNull(sharedKey).copyOf()
    fun copyToken(): ByteArray = checkNotNull(token).copyOf()
    override fun close() { sharedKey?.fill(0); token?.fill(0); sharedKey = null; token = null; session = null; acceptedRounds = 0 }
}
