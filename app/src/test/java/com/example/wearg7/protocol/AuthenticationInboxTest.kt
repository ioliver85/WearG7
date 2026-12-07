package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.G7GattUuids
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class AuthenticationInboxTest {
    @Test fun equalFragmentsAreCopiedAndNotDeduplicated() = runTest {
        val messages = MutableSharedFlow<G7Notification>()
        val inbox = AuthenticationInbox(messages, this)
        try {
            inbox.beginReceive(ConnectionStage.Round1, G7GattUuids.CryptoData)
            val bytes = byteArrayOf(7)
            repeat(2) { messages.emit(G7Notification(G7GattUuids.CryptoData, bytes)) }
            bytes[0] = 9
            repeat(2) { assertArrayEquals(byteArrayOf(7), inbox.receive(G7GattUuids.CryptoData).payload) }
            inbox.ensureRoundBoundary(ConnectionStage.Round1)
        } finally { inbox.close() }
    }

    @Test fun outsideWindowFailureCannotBeClearedByOpeningTheNextRound() = runTest {
        val messages = MutableSharedFlow<G7Notification>()
        val inbox = AuthenticationInbox(messages, this)
        try {
            inbox.beginReceive(ConnectionStage.Round1, G7GattUuids.CryptoData)
            inbox.ensureRoundBoundary(ConnectionStage.Round1)
            messages.emit(G7Notification(G7GattUuids.CryptoData, byteArrayOf(1)))
            val failure = runCatching { inbox.beginReceive(ConnectionStage.Round2, G7GattUuids.CryptoData) }.exceptionOrNull() as ConnectionFailure
            assertEquals(ConnectionStage.Round1, failure.stage)
            assertEquals(FailureEvidence.OutsideReceiveWindow, failure.evidence)
        } finally { inbox.close() }
    }

    @Test fun closingOneInboxDoesNotTransferItsEventsToANewAttempt() = runTest {
        val oldMessages = MutableSharedFlow<G7Notification>()
        val newMessages = MutableSharedFlow<G7Notification>()
        val old = AuthenticationInbox(oldMessages, this)
        old.beginReceive(ConnectionStage.Round1, G7GattUuids.CryptoData)
        old.close(); old.close()
        kotlinx.coroutines.yield()
        assertEquals(0, oldMessages.subscriptionCount.value)
        val current = AuthenticationInbox(newMessages, this)
        try {
            current.beginReceive(ConnectionStage.Round1, G7GattUuids.CryptoData)
            oldMessages.emit(G7Notification(G7GattUuids.Authentication, byteArrayOf(5)))
            newMessages.emit(G7Notification(G7GattUuids.CryptoData, byteArrayOf(7)))
            assertArrayEquals(byteArrayOf(7), current.receive(G7GattUuids.CryptoData).payload)
        } finally { current.close() }
    }

    @Test fun subscribedBeforeFirstEmissionAndRejectsWrongChannel() = runTest {
        val messages = MutableSharedFlow<G7Notification>()
        val inbox = AuthenticationInbox(messages, this)
        assertEquals(1, messages.subscriptionCount.value)
        inbox.beginReceive(ConnectionStage.Round1, G7GattUuids.CryptoData)
        messages.emit(G7Notification(G7GattUuids.Authentication, byteArrayOf(5, 1, 1)))
        val failure = runCatching { inbox.receive(G7GattUuids.CryptoData) }.exceptionOrNull() as ConnectionFailure
        assertEquals(FailureCategory.UnexpectedMessage, failure.category)
        assertEquals(ConnectionStage.Round1, failure.stage)
        assertEquals(FailureEvidence.WrongChannel, failure.evidence)
        inbox.close()
    }

    @Test fun overflowIsAnExplicitFailureAndCloseReleasesSubscriber() = runTest {
        val messages = MutableSharedFlow<G7Notification>()
        val inbox = AuthenticationInbox(messages, this)
        inbox.beginReceive(ConnectionStage.Round2, G7GattUuids.CryptoData)
        repeat(33) { messages.emit(G7Notification(G7GattUuids.CryptoData, byteArrayOf(1))) }
        // El error invalida también los mensajes previamente encolados.
        val failure = runCatching { inbox.receive(G7GattUuids.CryptoData) }.exceptionOrNull() as ConnectionFailure
        assertEquals(FailureCategory.ReceiveOverflow, failure.category)
        assertEquals(ConnectionStage.Round2, failure.stage)
        assertEquals(FailureEvidence.ReceiveQueueFull, failure.evidence)
        inbox.close()
        kotlinx.coroutines.yield()
        assertEquals(0, messages.subscriptionCount.value)
    }
}
