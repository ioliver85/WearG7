package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.*
import com.example.wearg7.logging.TraceContext

/** Observa sin alterar el despacho ni los resultados del scanner existente. */
class FollowupTargetTracker(private val delegate: CandidateScanner): DiagnosticCandidateScanner {
    var generation = 0L; private set
    private var key: String? = null
    @Synchronized fun begin(value: Long) { generation = value; key = null }
    @Synchronized fun target(value: Long): RecoveryTarget? =
        if (value == generation) key?.let { RecoveryTarget(it, value) } else null
    @Synchronized private fun capture(value: Long, result: ScanOutcome, replaceFrom: String? = null): ScanOutcome {
        if (value == generation && result is ScanOutcome.Unique && (key == replaceFrom || key == result.candidate.key))
            key = result.candidate.key
        return result
    }
    override suspend fun findInitialSensor(budget: ManualSearchBudget): ScanOutcome {
        val g = generation; return capture(g, delegate.findInitialSensor(budget))
    }
    override suspend fun findSensor(): ScanOutcome {
        val g = generation; return capture(g, delegate.findSensor())
    }
    override suspend fun findSensor(target: RecoveryTarget): ScanOutcome {
        val g = generation; return capture(g, delegate.findSensor(target))
    }
    override suspend fun findInitialSensor(budget: ManualSearchBudget, trace: TraceContext): ScanOutcome {
        val g = generation; return capture(g, delegate.searchInitial(budget, trace))
    }
    override suspend fun findEnrollmentRetry(previous: RecoveryTarget, trace: TraceContext): ScanOutcome {
        val g = generation
        return capture(g, delegate.findEnrollmentRetry(previous, trace), replaceFrom = previous.endpointKey)
    }
    override suspend fun findSensor(trace: TraceContext): ScanOutcome {
        val g = generation; return capture(g, delegate.search(trace))
    }
    override suspend fun findSensor(target: RecoveryTarget, trace: TraceContext): ScanOutcome {
        val g = generation; return capture(g, delegate.search(target, trace))
    }
    override suspend fun awaitSensor(target: RecoveryTarget, trace: TraceContext): ScanOutcome {
        val g = generation; return capture(g, delegate.awaitSensor(target, trace))
    }
}
