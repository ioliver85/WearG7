package com.example.wearg7.bluetooth
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import com.example.wearg7.protocol.ManualSearchBudget

suspend fun selectInitialCandidate(results: Flow<SensorCandidate>, budget: ManualSearchBudget): ScanOutcome {
    return searchWithinBudget(budget) {
        var selected: SensorCandidate? = null
        results.takeWhile { candidate ->
            currentCoroutineContext().ensureActive()
            if (budget.accept()) selected = candidate
            false // La aceptación cierra la búsqueda antes de limpiar la fuente.
        }.collect()
        selected?.let { ScanOutcome.Unique(it) } ?: ScanOutcome.NotFound
    }
}

private const val ENROLLMENT_REPEAT_DELAY_MS = 15_000L
private const val ENROLLMENT_ALTERNATIVE_GRACE_MS = 2_000L

internal suspend fun selectEnrollmentCandidate(
    results: Flow<SensorCandidate>, previous: RecoveryTarget, now: () -> Long,
): ScanOutcome = coroutineScope {
    val repeatAfter = now() + ENROLLMENT_REPEAT_DELAY_MS
    val candidates = results.produceIn(this)
    try {
        for (candidate in candidates) {
            if (candidate.key != previous.endpointKey) return@coroutineScope ScanOutcome.Unique(candidate)
            if (now() < repeatAfter) continue
            val alternative = withTimeoutOrNull(ENROLLMENT_ALTERNATIVE_GRACE_MS) {
                for (other in candidates) {
                    if (other.key != previous.endpointKey) return@withTimeoutOrNull other
                }
                null
            }
            return@coroutineScope ScanOutcome.Unique(alternative ?: candidate)
        }
        ScanOutcome.NotFound
    } finally {
        candidates.cancel()
    }
}

/** La aceptación desarma la cota incluso si la limpieza de la fuente aún está en curso. */
suspend fun searchWithinBudget(budget: ManualSearchBudget, search: suspend () -> ScanOutcome): ScanOutcome = coroutineScope {
    currentCoroutineContext().ensureActive()
    val remaining = budget.remainingMs() ?: return@coroutineScope search()
    if (remaining == 0L && !budget.accepted()) {
        budget.expire()
        return@coroutineScope ScanOutcome.NotFound
    }
    val work = async { search() }
    val timer = launch {
        delay(checkNotNull(budget.remainingMs()))
        if (budget.expire()) work.cancel()
    }
    try {
        val result = work.await()
        currentCoroutineContext().ensureActive()
        if (result is ScanOutcome.Unique && !budget.accepted() && !budget.accept()) ScanOutcome.NotFound else result
    } catch (cancelled: CancellationException) {
        currentCoroutineContext().ensureActive()
        if (budget.expired()) ScanOutcome.NotFound else throw cancelled
    } finally {
        withContext(NonCancellable) { timer.cancelAndJoin() }
    }
}

/** Identity is internal and ephemeral; never use PIN, RSSI or name as identity. */
class SensorCandidate(val key: String, val handle: Any)
/** Continuidad de extremo observada durante un recorrido; no identidad física única. */
class RecoveryTarget(val endpointKey: String, val createdInJourney: Long) {
    override fun toString() = "RecoveryTarget(redactado)"
}
sealed interface ScanOutcome {
    data object NotFound : ScanOutcome
    data object Ambiguous : ScanOutcome
    class Unique(val candidate: SensorCandidate) : ScanOutcome
}
class CandidateSelection {
    private val candidates = linkedMapOf<String, SensorCandidate>()
    fun add(candidate: SensorCandidate) { candidates.putIfAbsent(candidate.key, candidate) }
    val ambiguous: Boolean get() = candidates.size > 1
    fun result(): ScanOutcome = when(candidates.size) {
        0 -> ScanOutcome.NotFound
        1 -> ScanOutcome.Unique(candidates.values.first())
        else -> ScanOutcome.Ambiguous
    }
}

suspend fun selectCandidates(results: Flow<SensorCandidate>, timeoutMs: Long): ScanOutcome {
    val selection = CandidateSelection()
    withTimeoutOrNull(timeoutMs) {
        results.takeWhile { selection.add(it); !selection.ambiguous }.collect()
    }
    return selection.result()
}

internal suspend fun awaitTargetCandidate(results: Flow<SensorCandidate>, target: RecoveryTarget): ScanOutcome =
    results.firstOrNull { it.key == target.endpointKey }?.let { ScanOutcome.Unique(it) } ?: ScanOutcome.NotFound

suspend fun selectTargetCandidates(results: Flow<SensorCandidate>, target: RecoveryTarget, timeoutMs: Long): ScanOutcome {
    var selected: SensorCandidate? = null
    var conflict = false
    withTimeoutOrNull(timeoutMs) {
        results.takeWhile { candidate ->
            if(candidate.key == target.endpointKey) {
                if(selected != null && selected!!.handle != candidate.handle) conflict = true
                else selected = candidate
            }
            !conflict
        }.collect()
    }
    return if(conflict) ScanOutcome.Ambiguous else selected?.let { ScanOutcome.Unique(it) } ?: ScanOutcome.NotFound
}
