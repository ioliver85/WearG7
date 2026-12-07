package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.*
import com.example.wearg7.storage.CredentialWriter

/** Un fallo aquí termina la conexión; el propietario crea la siguiente sesión dirigida. */
suspend fun authenticateWithSavedCredentials(
    session: SessionConnection, pin: String, attempt: AuthenticationAttempt, writer: CredentialWriter,
    change: (G7ConnectionState) -> Unit,
    engine: G7PairingEngine = G7PairingEngine(trace=session.diagnostic),
    savedOnly: Boolean = false,
): AuthenticatedSessionResult {
    val endpoint = session.deviceAddress
    val borrowed = if (endpoint != null && session.bondController?.state?.value == BondState.Bonded)
        writer.resume(endpoint) else null
    val saved = borrowed?.takeIf { it.deviceAddress == endpoint && it.sharedKey.size == 16 }
    try {
        return engine.authenticate(session,pin,endpoint,session.deviceName,attempt,session.bondController,change,
            savedCredentials=saved, savedOnly=savedOnly)
    } catch (failure: ConnectionFailure) {
        if (endpoint != null && PairingRecoveryPolicy.retryable(failure)) writer.invalidateResume(endpoint)
        if (savedOnly && failure.evidence == FailureEvidence.SavedCredentialRejected) {
            throw ConnectionFailure(failure.stage, failure.category, Recovery.EditCode, failure.evidence)
        }
        throw failure
    } finally { borrowed?.sharedKey?.fill(0) }
}

object PairingRecoveryPolicy {
    fun isLocalVerificationMismatch(failure: ConnectionFailure): Boolean =
        failure.category == FailureCategory.RemoteRejected && failure.stage == ConnectionStage.VerifyingRemoteKey &&
            failure.evidence == FailureEvidence.TokenHashMismatch

    fun retryable(failure: ConnectionFailure): Boolean = when {
        failure.category == FailureCategory.RemoteRefreshRequired -> true
        failure.category != FailureCategory.RemoteRejected -> false
        isLocalVerificationMismatch(failure) -> true
        failure.stage == ConnectionStage.Confirming -> failure.evidence == FailureEvidence.SavedCredentialRejected
        else -> false
    }
}