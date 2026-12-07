package com.example.wearg7.ui

import com.example.wearg7.glucose.ValidatedReading
import com.example.wearg7.protocol.Recovery

enum class PeriodicPhase { Starting, Waiting, Acquiring, Recovering, Stopping, Stopped, Pausing, Paused, Resuming, PauseFailed }
data class PeriodicGlucosePresentation(
    val generation: Long,
    val phase: PeriodicPhase,
    val latestReading: ValidatedReading?,
    val nextDueElapsedMs: Long? = null,
    val detail: String = "",
    val recovery: Recovery = Recovery.Retry,
    val changeMgDl: Int? = null,
    val lastWindowResult: String? = null,
    val pendingWindowClosesElapsedMs: Long? = null,
) {
    override fun toString() = "PeriodicGlucosePresentation(redactado)"
}

internal fun PeriodicGlucosePresentation.windowDiagnosticAt(now: Long): String? =
    if (pendingWindowClosesElapsedMs?.let { now >= it } == true) "Venció sin inicio de escaneo registrado"
    else lastWindowResult

internal data class PauseControl(val resume: Boolean, val enabled: Boolean = true)

internal fun PeriodicGlucosePresentation.pauseControl(): PauseControl? = when (phase) {
    PeriodicPhase.Paused -> PauseControl(resume = true)
    PeriodicPhase.Pausing -> PauseControl(resume = false, enabled = false)
    PeriodicPhase.Resuming -> PauseControl(resume = true, enabled = false)
    PeriodicPhase.Stopped, PeriodicPhase.Stopping -> null
    else -> PauseControl(resume = false)
}
