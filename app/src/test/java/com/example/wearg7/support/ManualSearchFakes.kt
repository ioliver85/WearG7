package com.example.wearg7.support

import com.example.wearg7.bluetooth.*
import com.example.wearg7.protocol.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/** Adaptación explícita de fixtures antiguos; nunca se usa en producción. */
abstract class TestCandidateScanner : CandidateScanner {
    override suspend fun findInitialSensor(budget: ManualSearchBudget): ScanOutcome {
        val result = findSensor()
        return if (result is ScanOutcome.Unique && !budget.accept()) ScanOutcome.NotFound else result
    }
}

class ManualSearchScanner(var results: Flow<SensorCandidate>) : CandidateScanner {
    var searches = 0
    var closes = 0
    override suspend fun findInitialSensor(budget: ManualSearchBudget): ScanOutcome {
        searches++
        return selectInitialCandidate(results.onCompletion { closes++ }, budget)
    }
    override suspend fun findSensor(): ScanOutcome = error("No usar búsqueda libre antigua")
}

class ManualSearchFixture(
    now: () -> Long,
    val scanner: CandidateScanner,
    automaticRecovery: Boolean = false,
    beforePrepare: suspend () -> Unit = {},
    val timeouts: ConnectionTimeouts = ConnectionTimeouts(),
) {
    var connections = 0
    var acquires = 0
    var releases = 0
    var active = false
    val platform = FakeGattPlatform()
    val writer = object : com.example.wearg7.storage.CredentialWriter {
        override suspend fun acquire(): Boolean {
            if (active) return false
            active = true; acquires++; return true
        }
        override fun release() { active = false; releases++ }
        override suspend fun publish(publication: com.example.wearg7.storage.ConfirmedPublication) = error("No guardar")
    }
    val connector = object : GattConnector {
        override suspend fun connect(candidate: SensorCandidate, progress: (ConnectionStage) -> Unit): SessionConnection {
            connections++
            val session = GattSession(platform, timeouts)
            session.open(progress)
            return object : SessionConnection by session {
                override suspend fun prepareAuthentication() { beforePrepare(); session.prepareAuthentication() }
            }
        }
    }
    val machine = G7StateMachine(scanner, connector, writer, timeouts, now,
        pair = { _, _, _, _ -> awaitCancellation() }, receiveGlucose = false, automaticRecovery = automaticRecovery)
}
