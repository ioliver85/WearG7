package com.example.wearg7.ui

import com.example.wearg7.protocol.*

enum class RecoveryPhase { Waiting, Attempting, WaitingReading, Exhausted, Cancelled, InterventionRequired }
data class RecoveryPresentation(
    val phase: RecoveryPhase,
    val attempt: Int,
    val nextAttemptAtElapsedMs: Long? = null,
    val detail: String = "",
    val recovery: Recovery = Recovery.Retry,
    val bounded: Boolean = true,
) {
    init { require(attempt in 1..3) }
    val busy: Boolean get() = phase in listOf(RecoveryPhase.Waiting,RecoveryPhase.Attempting,RecoveryPhase.WaitingReading)
    fun text(now: Long): String = listOf(
        when(phase) {
            RecoveryPhase.Waiting, RecoveryPhase.Attempting -> "Reconectando"
            RecoveryPhase.WaitingReading -> "Esperando lectura"
            RecoveryPhase.Exhausted -> "No se ha podido recuperar la conexión"
            RecoveryPhase.Cancelled -> "Reconexión cancelada"
            RecoveryPhase.InterventionRequired -> "Es necesario intervenir"
        },
        if (bounded) "Intento $attempt de 3" else "",
        if(phase == RecoveryPhase.Waiting && bounded) "Próximo intento en ${((nextAttemptAtElapsedMs ?: now)-now).coerceAtLeast(0).let { (it+999)/1000 }} s" else "",
        detail,
    ).filter { it.isNotBlank() }.joinToString("\n")
}
