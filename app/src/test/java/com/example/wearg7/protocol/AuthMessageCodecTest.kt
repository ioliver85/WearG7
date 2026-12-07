package com.example.wearg7.protocol

import org.junit.Assert.*
import org.junit.Test

class AuthMessageCodecTest {
    @Test fun exactSizesAndPhaseAreRequired() {
        val token = ByteArray(8) { it.toByte() }
        assertEquals(10, AuthMessageCodec.request(token).size)
        assertEquals(9, AuthMessageCodec.response(token).size)
        val challenge = AuthMessageCodec.parse(byteArrayOf(3) + token + token, AuthPhase.Challenge) as AuthMessage.Challenge
        assertArrayEquals(token, challenge.copyTokenHash())
        assertArrayEquals(token, challenge.copyChallenge())
        for (size in listOf(0, 1, 16, 18)) {
            assertNotNull(runCatching { AuthMessageCodec.parse(ByteArray(size) { if(it == 0) 3 else 0 }, AuthPhase.Challenge) }.exceptionOrNull())
        }
        val early = runCatching { AuthMessageCodec.parse(byteArrayOf(5, 1, 1), AuthPhase.Challenge) }.exceptionOrNull() as ConnectionFailure
        assertEquals(FailureCategory.UnexpectedMessage, early.category)
        for (bytes in listOf(byteArrayOf(5, 1), byteArrayOf(5, 1, 1, 0))) {
            assertEquals(FailureCategory.InvalidMessage, (runCatching { AuthMessageCodec.parse(bytes, AuthPhase.Acceptance) }.exceptionOrNull() as ConnectionFailure).category)
        }
    }

    @Test fun bondReadyIsExactAndNotAcceptance() {
        for (bytes in listOf(byteArrayOf(6, 25), byteArrayOf(-1, 6, 1), byteArrayOf(6, 0))) {
            assertEquals(AuthMessage.BondReady, AuthMessageCodec.parse(bytes, AuthPhase.Acceptance))
            assertEquals(FailureCategory.UnexpectedMessage, (runCatching { AuthMessageCodec.parse(bytes, AuthPhase.Challenge) }.exceptionOrNull() as ConnectionFailure).category)
        }
        assertEquals(FailureCategory.UnsupportedRemoteStatus, (runCatching { AuthMessageCodec.parse(byteArrayOf(9), AuthPhase.Acceptance) }.exceptionOrNull() as ConnectionFailure).category)
    }
}
