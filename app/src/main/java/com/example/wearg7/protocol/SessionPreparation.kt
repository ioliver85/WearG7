package com.example.wearg7.protocol

import java.util.concurrent.FutureTask
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

/**
 * Cancel the wait immediately even when a finite native computation ignores interruption.
 * One admitted calculation. The executor slot only hands off a new calculation
 * after the previous calculation has finished; work cannot queue behind busy math.
 */
class SessionPreparation internal constructor(private val beforeCompute: () -> Unit = {}) {
    private val admitted = AtomicReference<Any?>(null)
    private val executor = ThreadPoolExecutor(
        1, 1, 5, TimeUnit.SECONDS, ArrayBlockingQueue<Runnable>(1),
        { task -> Thread(task, "WearG7-preparation").apply { isDaemon = true } },
        ThreadPoolExecutor.AbortPolicy(),
    ).apply { allowCoreThreadTimeOut(true) }

    suspend fun <T> compute(onDiscard: (T) -> Unit = {}, block: () -> T): T = suspendCancellableCoroutine { continuation ->
        val ticket = Any()
        if (!admitted.compareAndSet(null, ticket)) {
            continuation.resumeWithException(ConnectionFailure(ConnectionStage.Preparing, FailureCategory.Platform))
            return@suspendCancellableCoroutine
        }
        val task = FutureTask<Unit> {
            val outcome = runCatching {
                beforeCompute()
                block()
            }
            // La aritmética ya terminó: permitir el siguiente cálculo aunque el
            // executor aún esté retornando de este Runnable. Nunca admite durante E/S retenida.
            admitted.compareAndSet(ticket, null)
            outcome.fold(
                onSuccess = { value -> continuation.resume(value) { _, discarded, _ -> onDiscard(discarded) } },
                onFailure = continuation::resumeWithException,
            )
        }
        continuation.invokeOnCancellation { task.cancel(true) }
        if (task.isCancelled) admitted.compareAndSet(ticket, null)
        else {
            try { executor.execute {
                try { task.run() }
                finally { admitted.compareAndSet(ticket, null) }
            } }
            catch (_: RejectedExecutionException) {
                admitted.compareAndSet(ticket, null)
                continuation.resumeWithException(ConnectionFailure(ConnectionStage.Preparing, FailureCategory.Platform))
            }
        }
    }
    companion object { val shared = SessionPreparation() }
}
