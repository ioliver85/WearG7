package com.example.wearg7

import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewModelScope
import com.example.wearg7.bluetooth.*
import com.example.wearg7.protocol.*
import com.example.wearg7.storage.*
import com.example.wearg7.support.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

@OptIn(ExperimentalCoroutinesApi::class)
class AuthenticationLifecycleTest {
    @Test fun secondMachineCannotEnterDuringRecoveryPause() = runTest {
        val session=GlucoseSession({testScheduler.currentTime})
        val fixture=RecoveryFixture({testScheduler.currentTime},listOf(session))
        val first=launch{fixture.machine.startDiscovery("0123",ConnectionPrerequisites(granted=true))}
        runCurrent();session.disconnect();runCurrent()
        val other=G7StateMachine(fixture.scanner,fixture.connector,fixture.writer,now={testScheduler.currentTime})
        other.startDiscovery("0123",ConnectionPrerequisites(granted=true))
        assertEquals(G7ConnectionState.AdmissionBlocked,other.state.value)
        assertEquals(1,fixture.connects)
        fixture.machine.cancel();first.join()
        assertEquals(1,fixture.releases)
    }
    @Test fun reservationRejectsASecondMachineBeforeSearchingOrCreatingGatt() = runBlocking {
        val process = CoroutineScope(SupervisorJob()+Dispatchers.IO)
        val provider = AuthenticationProcessProvider(object:CredentialPublicationBackend {
            override fun recover()=PublicationRecovery(RecoveryOutcome.Empty)
            override fun publish(control:PublicationControl):PublicationReceipt?=error("No debe guardar")
        },CredentialCandidateStager(CredentialCandidateBackend { error("No debe preparar") }),process)
        val entered = CompletableDeferred<Unit>()
        val scans = AtomicInteger()
        val scanner = object:com.example.wearg7.support.TestCandidateScanner() {
            override suspend fun findSensor():ScanOutcome { scans.incrementAndGet(); entered.complete(Unit); awaitCancellation() }
        }
        val connector = object:GattConnector {
            override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection=error("Sin GATT")
        }
        val first = G7StateMachine(scanner,connector,provider)
        val other = G7StateMachine(scanner,connector,provider)
        val job = launch { first.startDiscovery("0123",ConnectionPrerequisites(granted=true)) }
        try {
            withTimeout(2_000) { entered.await() }
            other.startDiscovery("0123",ConnectionPrerequisites(granted=true))
            assertEquals(1,scans.get())
            assertEquals(G7ConnectionState.AdmissionBlocked,other.state.value)
            assertEquals(StorageStatus.Active,provider.status.value)
        } finally { first.cancel(); job.cancelAndJoin(); process.cancel() }
    }
    @Test fun stoppingClearingAndRecreatingViewModelDoesNotCreateAnotherWriterOrSuccess() = runBlocking {
        retainedPublication(false)
    }
    @Test fun unknownCommitOutcomeKeepsAllEntryPointsBlockedAfterRecreation() = runBlocking {
        retainedPublication(true)
    }

    @Test fun forgetWaitsForAnOutstandingCredentialPublication() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val writing = CompletableDeferred<Unit>()
        val releaseWrite = CountDownLatch(1)
        val erased = CompletableDeferred<Unit>()
        val backend = object : CredentialPublicationBackend {
            override fun recover() = PublicationRecovery(RecoveryOutcome.Empty)
            override fun publish(control: PublicationControl): PublicationReceipt? {
                writing.complete(Unit)
                check(releaseWrite.await(5, TimeUnit.SECONDS))
                return PublicationReceipt.afterCommit(control, true)
            }
            override fun forget(): Boolean {
                assertEquals(0L, releaseWrite.count)
                erased.complete(Unit)
                return true
            }
        }
        val stager = CredentialCandidateStager(CredentialCandidateBackend {
            CredentialCandidateSlot("wearg7_prepared_${UUID.randomUUID()}")
        })
        val provider = AuthenticationProcessProvider(backend, stager, scope)
        val publishing = launch {
            assertTrue(provider.acquire())
            val result = acceptedResult(81)
            try {
                provider.publish(ConfirmedPublication(result, AuthenticationAttempt(81)))
            } finally {
                result.close()
                provider.release()
            }
        }
        try {
            withTimeout(2_000) { writing.await() }
            publishing.cancelAndJoin()
            val forgetting = async(start = CoroutineStart.UNDISPATCHED) { provider.forgetSensor() }
            assertFalse(provider.acquire())
            assertFalse(erased.isCompleted)
            releaseWrite.countDown()
            assertTrue(withTimeout(2_000) { forgetting.await() })
            assertTrue(erased.isCompleted)
            assertEquals(StorageStatus.Ready, provider.status.value)
            assertNull(provider.confirmedSensor())
        } finally {
            releaseWrite.countDown()
            publishing.cancelAndJoin()
            scope.cancel()
        }
    }

    private suspend fun retainedPublication(fail: Boolean) = coroutineScope {
        Dispatchers.setMain(Dispatchers.Unconfined)
        val process = CoroutineScope(SupervisorJob()+Dispatchers.IO)
        val entered = CountDownLatch(1)
        val release = CountDownLatch(1)
        val publications = AtomicInteger()
        val scans = AtomicInteger()
        val platforms = mutableListOf<FakeGattPlatform>()
        val backend = object: CredentialPublicationBackend {
            override fun recover() = PublicationRecovery(RecoveryOutcome.Empty)
            override fun publish(control: PublicationControl): PublicationReceipt? {
                publications.incrementAndGet(); entered.countDown()
                check(release.await(5,TimeUnit.SECONDS))
                return PublicationReceipt.afterCommit(control,!fail)
            }
        }
        val stager = CredentialCandidateStager(CredentialCandidateBackend {
            CredentialCandidateSlot("wearg7_prepared_${UUID.randomUUID()}")
        })
        val provider = AuthenticationProcessProvider(backend,stager,process)
        val scanner = object:com.example.wearg7.support.TestCandidateScanner() {
            override suspend fun findSensor(): ScanOutcome { scans.incrementAndGet(); return ScanOutcome.Unique(SensorCandidate("synthetic",Any())) }
        }
        val connector = object: GattConnector {
            override suspend fun connect(candidate:SensorCandidate,progress:(ConnectionStage)->Unit):SessionConnection {
                val platform = FakeGattPlatform(); platforms += platform
                return GattSession(platform).also { it.open(progress) }
            }
        }
        val createdModels=mutableListOf<MainViewModel>()
        fun viewModel(): Pair<MainViewModel,G7StateMachine> {
            val machine = G7StateMachine(scanner,connector,provider,pair={_,_,attempt,_ -> acceptedResult(attempt.attemptId)})
            return MainViewModel(scanner,connector,provider,machine).also {
                createdModels.add(it)
                it.onPinChanged("0123"); it.refresh(ConnectionPrerequisites(granted=true))
            } to machine
        }
        val store = ViewModelStore()
        var second: MainViewModel? = null
        try {
            withTimeout(2_000) { provider.status.first { it == StorageStatus.Ready } }
            val (first,machine) = viewModel()
            store.put("first",first)
            first.startDiscovery()
            withContext(Dispatchers.IO) { check(entered.await(2,TimeUnit.SECONDS)) }
            val began = System.nanoTime()
            first.stop() // mismo método de onStop
            store.clear() // ejecuta onCleared y cancela viewModelScope
            withTimeout(2_000) { machine.state.first { it == G7ConnectionState.StoragePending } }
            assertTrue((System.nanoTime()-began)/1_000_000 < 2_000)
            assertEquals(G7ConnectionState.StoragePending,machine.state.value)
            assertEquals(1,platforms.single().closes)
            val (next,_) = viewModel(); second = next
            next.startDiscovery(); next.retry(); next.primaryAction(ConnectionPrerequisites(granted=true))
            assertEquals(1,scans.get())
            assertFalse(platforms.any { platform -> platform.writtenValues.any { it.contentEquals(byteArrayOf(0x4e)) } })
            assertEquals(1,publications.get())
            assertNotEquals(G7ConnectionState.Authenticated,next.state.value)
            release.countDown()
            withTimeout(2_000) { provider.status.first { it == if(fail) StorageStatus.Unresolved else StorageStatus.HistoricalConfirmed } }
            assertEquals(G7ConnectionState.StoragePending,machine.state.value)
            assertNotEquals(G7ConnectionState.Authenticated,next.state.value)
            if (fail) {
                next.startDiscovery()
                assertEquals(1,scans.get())
            } else {
                next.refresh(ConnectionPrerequisites(granted=true)); next.startDiscovery()
                withTimeout(2_000) { next.state.first { it is G7ConnectionState.Glucose && it.presentation.phase == com.example.wearg7.ui.GlucosePhase.Waiting } }
                assertEquals(2,scans.get()); assertEquals(2,publications.get())
            }
        } finally {
            release.countDown(); second?.stop(); store.clear()
            try {
                createdModels.forEach { it.viewModelScope.coroutineContext[Job]?.cancelAndJoin() }
                process.coroutineContext[Job]?.cancelAndJoin()
            } finally { Dispatchers.resetMain() }
        }
    }
}
