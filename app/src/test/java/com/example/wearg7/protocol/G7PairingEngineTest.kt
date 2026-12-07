package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.G7GattUuids
import com.example.wearg7.crypto.G7JPake
import java.util.UUID
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class G7PairingEngineTest {
    @Test
    fun cancellationDuringReceiveStopsMotor() = runTest {
        val writing = CompletableDeferred<Unit>()
        val transport = object : G7Transport {
            override val notifications: Flow<G7Notification> = kotlinx.coroutines.flow.emptyFlow()
            override suspend fun write(characteristic: UUID, data: ByteArray) { writing.complete(Unit) }
        }
        val job = launch { G7PairingEngine().pair(transport, "0123", null, null, {}) }
        writing.await()
        yield()
        job.cancelAndJoin()
        org.junit.Assert.assertTrue(job.isCancelled)
    }
    @Test
    fun cancellationDuringWriteStopsMotorWithoutCredentials() = runTest {
        val writing = CompletableDeferred<Unit>()
        var returned = false
        val transport = object : G7Transport {
            override val notifications: Flow<G7Notification> = kotlinx.coroutines.flow.emptyFlow()
            override suspend fun write(characteristic: UUID, data: ByteArray) {
                writing.complete(Unit)
                awaitCancellation()
            }
        }
        val job = launch {
            G7PairingEngine().pair(transport, "0123", null, null, {})
            returned = true
        }
        writing.await()
        job.cancelAndJoin()
        org.junit.Assert.assertFalse(returned)
        org.junit.Assert.assertTrue(job.isCancelled)
    }
    @Test
    fun pairingEngineConsumesThreeRoundsAndProducesCredentials() = runTest {
        val transport = TestTransport()
        for (round in 1..3) transport.enqueueAuthResponse(com.example.wearg7.support.Next02VectorFixtures.bytes("S$round"))
        val states = mutableListOf<G7ConnectionState>()

        val credentials = G7PairingEngine(createSession = ::fixtureSession).pair(
            transport = transport,
            pin = "0123",
            deviceAddress = "AA:BB",
            deviceName = "DXCM",
            onStateChange = states::add,
        )

        assertEquals(16, credentials.sharedKey.size)
        assertEquals("AA:BB", credentials.deviceAddress)
        assertEquals("DXCM", credentials.deviceName)
        assertTrue(states.contains(G7ConnectionState.JPakeRound1))
        assertTrue(states.contains(G7ConnectionState.JPakeRound2))
        assertTrue(states.contains(G7ConnectionState.JPakeRound3))
        val authWrites = transport.writes.filter { it.characteristic == G7GattUuids.Authentication }
        assertTrue(authWrites[0].payload.contentEquals(G7Commands.StartRound1))
        assertTrue(authWrites[1].payload.contentEquals(G7Commands.StartRound2))
        assertTrue(authWrites[2].payload.contentEquals(G7Commands.StartRound3))
    }
}

private class TestTransport(
) : G7Transport, ConfigurableG7Transport {
    override val payloadSize: Int = 20
    override val notifications: Flow<G7Notification>
        get() = flow

    private val flow = MutableSharedFlow<G7Notification>(extraBufferCapacity = 16)
    private val pendingAuthResponses = ArrayDeque<ByteArray>()
    val writes = mutableListOf<G7Write>()

    override suspend fun write(characteristic: UUID, data: ByteArray) {
        writes += G7Write(characteristic, data.copyOf())
        if (characteristic == G7GattUuids.Authentication) {
            val payload = pendingAuthResponses.removeFirst()
            flow.emit(G7Notification(G7GattUuids.CryptoData, payload))
        }
    }

    fun enqueueAuthResponse(payload: ByteArray) {
        pendingAuthResponses += payload
    }
}
