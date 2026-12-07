package com.example.wearg7.bluetooth

import com.example.wearg7.protocol.*
import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class G7BondManagerTest {
    @Test fun inheritedBondCanFinishOrBeReplacedWithOneNewRequest() = runTest {
        for (previousResult in listOf(BondState.None, BondState.Bonded)) {
            val platform = Platform().apply { value = BondState.Bonding; apiLevel = 36 }
            val controller = ObservedBondController(platform)
            val first = launch { controller.ensureBonded() }
            val concurrent = launch { controller.ensureBonded() }
            runCurrent()
            assertEquals(0, platform.requests)
            platform.emit(previousResult)
            runCurrent()
            assertEquals(if (previousResult == BondState.None) 1 else 0, platform.requests)
            if (previousResult == BondState.None) {
                assertFalse(first.isCompleted)
                platform.emit(BondState.Bonded)
            }
            first.join()
            concurrent.join()
            controller.close()
        }
    }

    @Test fun closeChecksOwnRequestEvenIfBondingBroadcastHasNotArrived() = runTest {
        val platform = Platform().apply { delayBondingState = true }
        val controller = ObservedBondController(platform)
        val waiter = launch { controller.ensureBonded() }
        runCurrent()
        assertEquals(BondState.None, controller.state.value)
        platform.value = BondState.Bonding
        controller.close()
        waiter.join()
        assertEquals(1, platform.cancelled)
    }

    @Test fun diagnosticCloseRecordsFailureButStillReleasesObserver()=runTest {
        val f=com.example.wearg7.support.DiagnosticFixtures()
        val platform=Platform().apply{cancelFails=true}
        val controller=ObservedBondController(platform,f.root.journey().attempt())
        val waiter=launch{controller.ensureBonded()};runCurrent()
        controller.close();waiter.join()
        assertEquals(1,platform.closes)
        assertTrue(f.events.any{it.event==com.example.wearg7.logging.Event.RESOURCE_CLOSE&&it.outcome==com.example.wearg7.logging.Outcome.FAILED})
    }
    @Test fun bondingReturningToNoneFailsWithoutWaitingForDeadline() = runTest {
        val platform = Platform()
        val controller = ObservedBondController(platform)
        var failure: ConnectionFailure? = null
        val waiter = launch { try { controller.ensureBonded() } catch (error: ConnectionFailure) { failure = error } }
        runCurrent()
        platform.emit(BondState.None)
        runCurrent()
        assertEquals(FailureCategory.BondFailed, failure?.category)
        controller.close(); waiter.join()
    }
    private class Platform : BondPlatform {
        var value = BondState.None
        var reads = 0; var requests = 0; var closes = 0
        var cancelled = 0
        var apiLevel = 37
        var cancelFails = false
        var delayBondingState = false
        var allowed = true; var denied = false
        lateinit var failed: (Exception)->Unit
        lateinit var callback: (BondState)->Unit
        override fun observe(changed: (BondState)->Unit, failed: (Exception)->Unit): AutoCloseable {
            this.failed = failed
            check(reads == 0); callback = changed
            return AutoCloseable { closes++ }
        }
        override fun read(): BondState { reads++; if(denied) throw SecurityException(); return value }
        override fun request(): Boolean {
            requests++; if (!allowed) return false
            if (!delayBondingState) emit(BondState.Bonding)
            return true
        }
        fun emit(value: BondState) { this.value = value; callback(value) }
        override fun cancelOwnRequest() { if (apiLevel >= 37) { if(cancelFails) throw SecurityException(); cancelled++ } }
    }
    @Test fun observeBeforeReadAndRequestOnceUntilBonded() = runTest {
        val platform = Platform(); val controller = ObservedBondController(platform)
        val first = launch { controller.ensureBonded() }; val second = launch { controller.ensureBonded() }
        runCurrent()
        assertEquals(1, platform.requests)
        assertFalse(first.isCompleted)
        platform.emit(BondState.Bonded); runCurrent()
        first.join(); second.join(); controller.close(); controller.close()
        assertEquals(1,platform.closes)
        platform.emit(BondState.None)
        assertEquals(BondState.Bonded, controller.state.value)
    }
    @Test fun existingBondDoesNotRequestAndCloseCancelsPendingWait() = runTest {
        val bonded = Platform().apply { value = BondState.Bonded }
        ObservedBondController(bonded).also { it.ensureBonded(); it.close() }
        assertEquals(0,bonded.requests)
        val platform = Platform(); val controller = ObservedBondController(platform)
        val waiter = launch { controller.ensureBonded() }; runCurrent()
        controller.close(); waiter.join()
        assertTrue(waiter.isCancelled); assertEquals(1,platform.closes)
    }
    @Test fun refusedRequestAndPermissionsAreTypedAndObserverIsReleased() = runTest {
        val platform = Platform().apply { allowed = false }
        val controller = ObservedBondController(platform)
        val error = runCatching { controller.ensureBonded() }.exceptionOrNull() as ConnectionFailure
        assertEquals(FailureCategory.BondFailed,error.category); controller.close()
        val denied = Platform().apply { this.denied = true }
        val permissions = runCatching { ObservedBondController(denied) }.exceptionOrNull() as ConnectionFailure
        assertEquals(FailureCategory.Permissions,permissions.category)
        assertEquals(1,denied.closes)
    }
    @Test fun permissionLossFromBroadcastFailsTheWaitWithoutCrashingTheReceiver() = runTest {
        val platform = Platform(); val controller = ObservedBondController(platform)
        var failure: ConnectionFailure? = null
        val waiter = launch {
            try { controller.ensureBonded() } catch (error: ConnectionFailure) { failure = error }
        }
        runCurrent()
        platform.failed(SecurityException())
        runCurrent(); waiter.join(); controller.close()
        assertEquals(FailureCategory.Permissions,failure?.category)
        assertEquals(1,platform.closes)
    }
    @Test fun observedFailurePreventsStartingAnotherBondRequest() = runTest {
        val platform = Platform(); val controller = ObservedBondController(platform)
        platform.failed(SecurityException())
        val error = runCatching { controller.ensureBonded() }.exceptionOrNull() as ConnectionFailure
        assertEquals(FailureCategory.Permissions,error.category)
        assertEquals(0,platform.requests)
        controller.close()
    }
    @Test fun closeCancelsOnlyOwnPendingRequestAndUnregistersOnce() = runTest {
        val own = Platform()
        val controller = ObservedBondController(own)
        val waiting = launch { controller.ensureBonded() }; runCurrent()
        controller.close(); controller.close(); waiting.join()
        assertEquals(1,own.cancelled); assertEquals(1,own.closes)
        val foreign = Platform().apply { value = BondState.Bonding }
        val observing = ObservedBondController(foreign)
        val existing = launch { observing.ensureBonded() }; runCurrent()
        observing.close(); existing.join()
        assertEquals(0,foreign.cancelled); assertEquals(0,foreign.requests); assertEquals(1,foreign.closes)
    }
    @Test fun unsupportedOrDeniedSystemCancellationNeverPreventsLocalClose() = runTest {
        for ((api,denied) in listOf(30 to false,36 to false,37 to true)) {
            val platform = Platform().apply { apiLevel=api; cancelFails=denied }
            val controller = ObservedBondController(platform)
            val waiter = launch { controller.ensureBonded() }; runCurrent()
            controller.close(); waiter.join()
            assertEquals(1,platform.closes); assertEquals(0,platform.cancelled)
        }
    }
}
