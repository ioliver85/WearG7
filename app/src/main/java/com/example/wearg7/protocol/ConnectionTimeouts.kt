package com.example.wearg7.protocol

import kotlinx.coroutines.*

data class ConnectionTimeouts(
    val scanMs: Long = 12_000, val connectMs: Long = 15_000,
    val servicesMs: Long = 10_000, val operationMs: Long = 5_000,
    val receiveMs: Long = 20_000, val initialMs: Long = 60_000,
    val authenticationMs: Long = 120_000, val persistenceMs: Long = 5_000,
    val manualScanMs: Long? = null,
    val recoveryLimitMs: Long? = null,
) {
    init {
        require(listOf(scanMs, connectMs, servicesMs, operationMs, receiveMs, initialMs,
            authenticationMs, persistenceMs).all { it > 0 })
        require(manualScanMs == null || manualScanMs > 0)
        require(recoveryLimitMs == null || recoveryLimitMs > 0)
    }
}

enum class DiscoveryMode { ManualInitial, Recovery, ContinuousRecovery }

/** Presupuesto efímero compartido por la sesión y el scanner. */
class ManualSearchBudget(private val now: () -> Long, durationMs: Long?) {
    init { require(durationMs == null || durationMs > 0) }
    private val end = durationMs?.let { now() + it }
    private enum class Result { Accepted, Expired }
    private var result: Result? = null
    @Synchronized fun remainingMs(): Long? = end?.let { (it - now()).coerceAtLeast(0) }
    @Synchronized fun accept(): Boolean {
        if (result != null) return false
        if (end != null && now() >= end) { result = Result.Expired; return false }
        result = Result.Accepted
        return true
    }
    @Synchronized fun expire(): Boolean {
        if (result == Result.Accepted) return false
        result = Result.Expired
        return true
    }
    @Synchronized fun accepted(): Boolean = result == Result.Accepted
    @Synchronized fun expired(): Boolean = result == Result.Expired
}
suspend fun <T> bounded(ms: Long, stage: ConnectionStage, block: suspend () -> T): T {
    return withTimeoutOrNull(ms) { Box(block()) }?.value
        ?: throw ConnectionFailure(stage, FailureCategory.Timeout)
}
private class Box<T>(val value: T)
/** Deadline and milestone are arbitrated under the same lock. */
class InitialDeadline(private val now: () -> Long, private val durationMs: Long) {
    private val end = now() + durationMs
    private var result: InitialOutcome? = null
    @Synchronized fun remainingMs(): Long = (end - now()).coerceAtLeast(0)
    @Synchronized fun authenticate(): Boolean {
        if (result != null) return false
        if (now() >= end) { result = InitialOutcome.Failed; return false }
        result = InitialOutcome.AuthenticationStarted
        return true
    }
    @Synchronized fun expire(): Boolean {
        if (result != null) return false
        result = InitialOutcome.Failed
        return true
    }
    @Synchronized fun finish(value: InitialOutcome) { if(result == null) result = value }
    @Synchronized fun outcome(): InitialOutcome? = result
}
