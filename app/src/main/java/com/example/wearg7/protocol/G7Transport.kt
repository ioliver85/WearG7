package com.example.wearg7.protocol

import java.util.UUID
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow

interface G7Transport {
    suspend fun write(characteristic: UUID, data: ByteArray)
    suspend fun writeFirstCertificateRequest(data: ByteArray) = write(com.example.wearg7.bluetooth.G7GattUuids.Authentication, data)
    /** El transporte real notifica el callback antes de reanudar al llamador. */
    suspend fun writeWithCompletion(characteristic: UUID, data: ByteArray, completed: (Long) -> Unit) {
        // No sustituir un callback comprobado por el retorno de write de un adaptador desconocido.
        throw ConnectionFailure(ConnectionStage.Confirming, FailureCategory.Incompatible)
    }
    val notifications: Flow<G7Notification>
}

data class G7Notification(
    val characteristic: UUID,
    val payload: ByteArray,
    val sequence: Long = 0,
    val receivedElapsedMs: Long? = null,
    val receivedAt: java.time.Instant? = null,
) { override fun toString() = "G7Notification(redactado)" }

class FakeG7Transport : G7Transport {
    private val scriptedResponses = ArrayDeque<ScriptedResponse>()
    private val _notifications = MutableSharedFlow<G7Notification>(
        replay = 0,
        extraBufferCapacity = 16,
        onBufferOverflow = BufferOverflow.SUSPEND,
    )

    val writes = mutableListOf<G7Write>()

    override suspend fun write(characteristic: UUID, data: ByteArray) {
        writes += G7Write(characteristic, data.copyOf())
        val response = scriptedResponses.removeFirstOrNull() ?: return
        check(response.expectedCharacteristic == characteristic) {
            "Expected write to ${response.expectedCharacteristic}, got $characteristic"
        }
        check(response.expectedPayload.contentEquals(data)) {
            "La escritura no coincide con el guion sintético"
        }
        _notifications.emit(
            G7Notification(
                characteristic = response.responseCharacteristic,
                payload = response.responsePayload.copyOf(),
            ),
        )
    }

    override val notifications: Flow<G7Notification> = _notifications

    fun enqueueResponse(
        expectedCharacteristic: UUID,
        expectedPayload: ByteArray,
        responseCharacteristic: UUID,
        responsePayload: ByteArray,
    ) {
        scriptedResponses += ScriptedResponse(
            expectedCharacteristic = expectedCharacteristic,
            expectedPayload = expectedPayload.copyOf(),
            responseCharacteristic = responseCharacteristic,
            responsePayload = responsePayload.copyOf(),
        )
    }
}

data class G7Write(
    val characteristic: UUID,
    val payload: ByteArray,
)

data class ScriptedResponse(
    val expectedCharacteristic: UUID,
    val expectedPayload: ByteArray,
    val responseCharacteristic: UUID,
    val responsePayload: ByteArray,
)

private fun ByteArray.toHexString(): String = joinToString(separator = "") { "%02x".format(it) }
