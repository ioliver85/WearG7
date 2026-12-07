package com.example.wearg7.support

import com.example.wearg7.bluetooth.*
import com.example.wearg7.storage.G7Credentials
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthenticationFakesTest {
    @Test fun tenSessionsCountResourcesAndOldCallbacksWithoutReopening() = runTest {
        repeat(10) {
            val platform = FakeGattPlatform()
            val session = GattSession(platform)
            session.open {}
            session.prepareAuthentication()
            val bytes = byteArrayOf(1)
            session.write(G7GattUuids.Authentication, bytes)
            bytes[0] = 9
            val late = platform.captureCallback { it.connected() }
            session.close(); session.close(); late()
            assertEquals(2, platform.subscriptions)
            assertEquals(1, platform.writes)
            assertArrayEquals(byteArrayOf(1), platform.writtenValues.single())
            assertEquals(6, platform.callbacks)
            assertEquals(1, platform.lateCallbacks)
            assertEquals(1, platform.connections)
            assertEquals(1, platform.disconnects)
            assertEquals(1, platform.closes)
            assertEquals(0, session.pendingCount)
        }
    }

    @Test fun bondWaitersShareRequestAndReleaseSubscriptionsOnClose() = runTest {
        val bond = FakeBondController()
        val first = async { bond.ensureBonded() }
        val second = async { bond.ensureBonded() }
        runCurrent()
        assertFalse(first.isCompleted)
        assertEquals(1, bond.requests)
        assertEquals(1, bond.registrations)
        assertEquals(2, bond.state.subscriptionCount.value)
        bond.emitBond(BondState.Bonded)
        first.await(); second.await()
        bond.close(); bond.close()
        bond.emitBond(BondState.None)
        assertEquals(BondState.Bonded, bond.state.value)
        assertEquals(2, bond.callbacks)
        assertEquals(1, bond.lateCallbacks)
        assertEquals(1, bond.closes)
        assertEquals(1, bond.unregisters)
        assertEquals(0, bond.state.subscriptionCount.value)
    }

    @Test fun barrierAllowsCancellationBeforeAnySyntheticSave() = runTest {
        val barrier = AuthenticationEventProbe()
        val writer = CountingCredentialWriter()
        val job = launch {
            barrier.hold()
            writer.publish(com.example.wearg7.storage.ConfirmedPublication(acceptedResult(1), com.example.wearg7.protocol.AuthenticationAttempt(1)))
        }
        barrier.entered.await()
        job.cancelAndJoin()
        barrier.release.complete(Unit)
        assertEquals(0, writer.saves)
        writer.publish(com.example.wearg7.storage.ConfirmedPublication(acceptedResult(2), com.example.wearg7.protocol.AuthenticationAttempt(2)))
        assertEquals(1, writer.saves)
    }

    @Test fun closingBondReleasesAnUnfinishedWaiter() = runTest {
        val bond = FakeBondController()
        val waiting = async { bond.ensureBonded() }
        runCurrent()
        bond.close()
        runCurrent()
        assertTrue(waiting.isCancelled)
        assertEquals(0, bond.state.subscriptionCount.value)
        assertEquals(1, bond.unregisters)
    }
}
