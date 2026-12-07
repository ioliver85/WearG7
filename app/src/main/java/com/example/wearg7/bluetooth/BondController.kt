package com.example.wearg7.bluetooth

import kotlinx.coroutines.flow.StateFlow

enum class BondState { None, Bonding, Bonded }
enum class BondRequirement { NotRequired, ExistingRequired, AwaitingReady, Required }

/** El adaptador conserva la identidad del objetivo; el motor solo ve estado. */
interface BondController {
    val state: StateFlow<BondState>
    suspend fun ensureBonded()
    fun close()
}

/** Evita serializar el handle o exponerlo mediante data-class.toString(). */
internal class BondObservation(
    val target: Any,
    val attemptId: Long,
    val state: BondState,
    val initiatedByAttempt: Boolean,
)
