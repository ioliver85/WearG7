package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.BondState
import com.example.wearg7.crypto.AesChallenge
import com.example.wearg7.storage.G7Credentials

class RemoteKeyProof private constructor(val attemptId: Long, val checkedAtMs: Long, private val keyFingerprint: ByteArray) {
    val tokenCheckPassed: Boolean get() = true
    internal fun matches(key: ByteArray): Boolean = java.security.MessageDigest.isEqual(keyFingerprint, java.security.MessageDigest.getInstance("SHA-256").digest(key))
    companion object {
        internal fun verify(attemptId: Long, sharedKey: ByteArray, token: ByteArray, response: ByteArray, now: () -> Long): RemoteKeyProof {
            if (!AesChallenge.verify(sharedKey, token, response)) throw ConnectionFailure(ConnectionStage.VerifyingRemoteKey, FailureCategory.RemoteRejected, evidence = FailureEvidence.TokenHashMismatch)
            return RemoteKeyProof(attemptId, now(), java.security.MessageDigest.getInstance("SHA-256").digest(sharedKey))
        }
    }
}

class RemoteAcceptance private constructor(
    val attemptId: Long, val authStatus: Int, val bondStatus: Int,
    val receiptPhase: AuthPhase,
    internal val completion: ResponseCompletion?,
    internal val certificates: CertificateCompletion? = null,
) {
    val policyBranch: String get() = if (certificates != null) "certificate-bond" else if (bondStatus == 1) "existing-bond" else "reference-existing-bond"
    internal fun withCertificates(receipt: CertificateCompletion): RemoteAcceptance {
        if (completion == null || receipt.response !== completion)
            throw ConnectionFailure(ConnectionStage.Confirming, FailureCategory.UnexpectedMessage)
        return RemoteAcceptance(attemptId,authStatus,bondStatus,receiptPhase,completion,receipt)
    }
    companion object {
        internal fun receive(attemptId: Long, status: AuthMessage.Status, phase: AuthPhase, completion: ResponseCompletion? = null): RemoteAcceptance {
            if (phase != AuthPhase.Acceptance) throw ConnectionFailure(ConnectionStage.Confirming, FailureCategory.UnexpectedMessage)
            return RemoteAcceptance(attemptId, status.auth, status.bond, phase, completion)
        }
    }
}

/** Capacidad interna ligada a la prueba del intento, nunca un booleano del parser. */
internal class ResponseCompletion private constructor(internal val proof: RemoteKeyProof) {
    internal companion object {
        fun afterWrite(proof: RemoteKeyProof) = ResponseCompletion(proof)
    }
    override fun toString() = "ResponseCompletion(redactado)"
}

class AuthenticatedSessionResult private constructor(
    private val credential: G7Credentials,
    val remoteKeyProof: RemoteKeyProof,
    val remoteAcceptance: RemoteAcceptance,
) {
    val attemptId: Long get() = remoteKeyProof.attemptId
    val bondSatisfied: Boolean get() = true
    internal fun copyCredentials() = credential.copy(sharedKey = credential.sharedKey.copyOf())
    companion object {
        internal fun confirm(credentials: G7Credentials, proof: RemoteKeyProof, acceptance: RemoteAcceptance, bond: BondState): AuthenticatedSessionResult {
            require(credentials.sharedKey.size == 16)
            val certificatesVerified = acceptance.certificates?.let { it.response === acceptance.completion && it.response.proof === proof } == true
            if (proof.attemptId != acceptance.attemptId || acceptance.completion?.proof !== proof || !proof.matches(credentials.sharedKey) || RemoteAcceptancePolicy.evaluate(acceptance.authStatus, acceptance.bondStatus, bond, proof.tokenCheckPassed, true,certificatesVerified) != AcceptanceDecision.Accepted) {
                throw ConnectionFailure(ConnectionStage.Confirming, FailureCategory.UnexpectedMessage)
            }
            return AuthenticatedSessionResult(credentials.copy(sharedKey = credentials.sharedKey.copyOf()), proof, acceptance)
        }
    }
    internal fun close() { credential.sharedKey.fill(0) }
    override fun toString() = "AuthenticatedSessionResult(redactado)"
}
