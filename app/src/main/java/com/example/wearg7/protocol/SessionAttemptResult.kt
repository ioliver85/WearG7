package com.example.wearg7.protocol

import com.example.wearg7.ui.FirstGlucosePresentation

internal sealed interface SessionAttemptResult {
    class ReadingReceived(val presentation: FirstGlucosePresentation): SessionAttemptResult
    class Failed(val failure: ConnectionFailure, val observedElapsedMs: Long): SessionAttemptResult
    data object Cancelled: SessionAttemptResult
    data object StoragePending: SessionAttemptResult
    data object AdmissionBlocked: SessionAttemptResult
    data object AuthenticationOnly: SessionAttemptResult
}
