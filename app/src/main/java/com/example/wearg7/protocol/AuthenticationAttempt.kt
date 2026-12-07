package com.example.wearg7.protocol

enum class AuthenticationTerminal { Succeeded, Failed, Cancelled, StoragePending }

/** El reloj y la generación son locales; nunca se serializan como identidad remota. */
class AuthenticationAttempt(
    val attemptId: Long,
    private val now: () -> Long = { System.nanoTime() / 1_000_000 },
    val startedAtMs: Long = now(),
    private val durationMs: Long = 120_000,
    private val persistenceMs: Long = 5_000,
) {
    init { require(durationMs > 0 && persistenceMs > 0) }
    private var publicationOperation: java.util.UUID? = null
    private val deadline = startedAtMs + durationMs
    private var persistenceDeadline: Long? = null
    var phase: ConnectionStage = ConnectionStage.Authentication; private set
    @Volatile var terminal: AuthenticationTerminal? = null; private set

    @Synchronized fun enter(stage: ConnectionStage) {
        check(terminal == null) { "El intento ya terminó" }
        require(stage != ConnectionStage.Persisting) { "Usar beginPersistence" }
        phase = stage
    }

    @Synchronized fun beginPersistence() {
        check(terminal == null && persistenceDeadline == null)
        val at = now()
        ensureWithinDeadline(at)
        phase = ConnectionStage.Persisting
        persistenceDeadline = minOf(deadline, at + persistenceMs)
    }

    @Synchronized fun remainingMs(limit: Long): Long {
        require(limit > 0)
        val at = now()
        ensureWithinDeadline(at)
        return minOf(limit, deadline - at, (persistenceDeadline ?: deadline) - at)
    }

    @Synchronized fun cancel(): Boolean {
        if (terminal != null) return false
        terminal = if (publicationOperation != null) AuthenticationTerminal.StoragePending else if (expiredCategory() != null) AuthenticationTerminal.Failed else AuthenticationTerminal.Cancelled
        return true
    }

    /** Compatibilidad de fuente: un número nunca prueba publicación durable. */
    @Suppress("UNUSED_PARAMETER")
    @Synchronized fun publishSuccess(receiptAttemptId: Long): Boolean = false

    @Synchronized internal fun beginFinalPublication(operation: java.util.UUID): Boolean {
        if (terminal != null || persistenceDeadline == null || publicationOperation != null) return false
        if (expiredCategory() != null) { terminal = AuthenticationTerminal.Failed; return false }
        publicationOperation = operation
        return true
    }

    @Synchronized internal fun publishSuccess(receipt: com.example.wearg7.storage.PublicationReceipt): Boolean {
        if (terminal != null || receipt.control.operation != publicationOperation) return false
        if (expiredCategory() != null) { terminal = AuthenticationTerminal.StoragePending; return false }
        terminal = AuthenticationTerminal.Succeeded
        return true
    }

    @Synchronized internal fun markStoragePending() {
        if (terminal == null && publicationOperation != null) terminal = AuthenticationTerminal.StoragePending
    }

    @Synchronized internal fun persistenceWaitMs(): Long {
        if (terminal != null) return 0
        return minOf(deadline, persistenceDeadline ?: deadline).minus(now()).coerceAtLeast(0)
    }

    @Synchronized fun fail() { if (terminal == null) terminal = if (publicationOperation != null) AuthenticationTerminal.StoragePending else AuthenticationTerminal.Failed }

    private fun expiredCategory(at: Long = now()): FailureCategory? = when {
        at >= deadline -> FailureCategory.AuthenticationTimeout
        persistenceDeadline?.let { at >= it } == true -> FailureCategory.StorageTimeout
        else -> null
    }

    private fun ensureWithinDeadline(at: Long) {
        if (terminal == AuthenticationTerminal.Cancelled) throw kotlinx.coroutines.CancellationException("Intento cancelado")
        check(terminal == null) { "El intento ya terminó" }
        val category = expiredCategory(at)
        if (category != null) {
            terminal = if (publicationOperation != null) AuthenticationTerminal.StoragePending else AuthenticationTerminal.Failed
            throw ConnectionFailure(phase, category)
        }
    }
}
