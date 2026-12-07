/* Protocol adapted from Juggluco, Copyright (C) 2021 Jaap Korthals Altes.
 * GPL-3.0-or-later. See resources/juggluco/LICENSE.txt and NOTICE.txt. */
package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.G7GattUuids
import com.example.wearg7.crypto.G7CertificateAuthenticator
import com.example.wearg7.crypto.G7CertificateIdentity
import com.example.wearg7.logging.*
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.security.SecureRandom
import java.security.cert.X509Certificate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

internal class CertificateExchange(
    private val identity: G7CertificateIdentity,
    private val trace: TraceContext = TraceContext.None,
    private val random: SecureRandom = SecureRandom(),
    private val timeoutMs: Long = 20_000,
) {
    suspend fun run(transport: G7Transport, inbox: AuthenticationInbox, response: ResponseCompletion,
        acceptanceReceivedMs: Long?,
        change: (ConnectionStage) -> Unit): CertificateCompletion {
        var stage = ConnectionStage.Certificates
        fun fail(category: FailureCategory = FailureCategory.InvalidMessage, evidence: FailureEvidence? = null): Nothing = throw ConnectionFailure(stage, category, evidence=evidence)
        suspend fun write(auth: Boolean, bytes: ByteArray, traceFirstRequest: Boolean = false) {
            inbox.checkHealthy()
            val characteristic = if (auth) G7GattUuids.Authentication else G7GattUuids.CryptoData
            if (traceFirstRequest && trace.enabled) {
                val operation = trace.operation()
                operation.emit(Event.CERTIFICATE_REQUEST_WRITE, Phase.CERTIFICATES, Outcome.STARTED,
                    channel = DiagnosticChannel.AUTHENTICATION, opcode = 0x0b,
                    durationMs = trace.elapsedSince(acceptanceReceivedMs))
                var outcome = Outcome.COMPLETED
                var reason: Reason? = null
                try {
                    transport.writeFirstCertificateRequest(bytes)
                } catch (error: Exception) {
                    reason = when (error) {
                        is TimeoutCancellationException -> Reason.TIMEOUT
                        is ConnectionFailure -> error.diagnosticReason()
                        is CancellationException -> null
                        else -> Reason.PLATFORM
                    }
                    outcome = when {
                        reason == Reason.TIMEOUT -> Outcome.TIMEOUT
                        error is CancellationException -> Outcome.CANCELLED
                        else -> Outcome.FAILED
                    }
                    throw error
                } finally {
                    operation.emit(Event.CERTIFICATE_REQUEST_WRITE, Phase.CERTIFICATES, outcome, reason,
                        channel = DiagnosticChannel.AUTHENTICATION, opcode = 0x0b)
                }
            } else if (traceFirstRequest) {
                transport.writeFirstCertificateRequest(bytes)
            } else {
                transport.write(characteristic, bytes)
            }
            inbox.checkHealthy()
        }
        suspend fun fragments(bytes: ByteArray) {
            val size = minOf(20, (transport as? ConfigurableG7Transport)?.payloadSize ?: 20)
            if (size <= 0) fail(FailureCategory.Incompatible)
            for ((index, part) in bytes.asList().chunked(size).withIndex()) {
                if (index > 0) delay(40)
                write(false, part.toByteArray())
            }
        }
        suspend fun next() = inbox.receiveCertificate().also {
            trace.emit(Event.AUTH_CONTROL, stage.diagnosticPhase(), Outcome.COMPLETED,
                channel = it.characteristic.diagnosticChannel(), messageLength = it.payload.size,
                opcode = if (it.characteristic == G7GattUuids.Authentication) it.payload.firstOrNull()?.toInt()?.and(255) else null)
        }
        suspend fun auth(): ByteArray {
            val value = next()
            if (value.characteristic != G7GattUuids.Authentication) fail(FailureCategory.UnexpectedMessage)
            return value.payload
        }
        suspend fun certificateBytes(index: Int): ByteArray {
            val result = java.io.ByteArrayOutputStream()
            var announced: Int? = null
            while (true) {
                val value = next()
                val bytes = value.payload
                try {
                    if (value.characteristic == G7GattUuids.Authentication) {
                        if (announced != null || bytes.size != 7 || bytes[0] != 0x0b.toByte() ||
                            bytes[1] != 0.toByte() || bytes[2] != index.toByte()) fail(evidence=FailureEvidence.CertificateMetadata)
                        announced = ByteBuffer.wrap(bytes,3,4).order(ByteOrder.LITTLE_ENDIAN).int
                        if (announced !in 1..4096) fail(evidence=FailureEvidence.CertificateLength)
                    } else {
                        if (bytes.isEmpty() || bytes.size > 4096 - result.size()) fail(evidence=FailureEvidence.CertificateLength)
                        result.write(bytes)
                    }
                    val accumulated = result.toByteArray()
                    val length = try { CertificateDerLength.read(accumulated) }
                        catch (_: IllegalArgumentException) { fail(evidence=FailureEvidence.CertificateLength) }
                    if (announced != null && (accumulated.size > announced!! || length != null && length != announced))
                        fail(evidence=FailureEvidence.CertificateLength)
                    if (length != null) {
                        if (accumulated.size > length) fail(evidence=FailureEvidence.CertificateLength)
                        if (accumulated.size == length) return accumulated
                    }
                } finally { bytes.fill(0) }
            }
        }
        inbox.beginCertificates()
        change(stage)
        val remote = mutableListOf<X509Certificate>()
        for (index in 0..1) {
            val completed = withTimeoutOrNull(timeoutMs) {
                val own = identity.certificates[index]
                val request = ByteBuffer.allocate(6).order(ByteOrder.LITTLE_ENDIAN)
                    .put(0x0b.toByte()).put(index.toByte()).putInt(own.size).array()
                write(true, request, traceFirstRequest = index == 0)
                val der = certificateBytes(index)
                val certificate = try { G7CertificateAuthenticator.parseCertificate(der) }
                    catch (_: Exception) { fail(evidence=FailureEvidence.CertificateEncoding) } finally { der.fill(0) }
                remote += certificate
                fragments(own)
                true
            }
            if (completed != true) fail(FailureCategory.Timeout)
        }
        // Check the received chain's internal consistency; trust still requires J-PAKE/AES.
        try {
            remote[1].verify(remote[0].publicKey)
        } catch (_: Exception) { fail(FailureCategory.InvalidProof) }
        stage = ConnectionStage.CertificateChallenge
        inbox.certificateStage(stage)
        change(stage)
        val nonce = ByteArray(16).also(random::nextBytes)
        val signature = ByteArray(64)
        var challenge: ByteArray? = null
        try {
            val completed = withTimeoutOrNull(timeoutMs) {
                write(true, byteArrayOf(0x0c) + nonce)
                var count = 0
                while (count < 64 || challenge == null) {
                    val value = next()
                    val data = value.payload
                    if (value.characteristic == G7GattUuids.CryptoData) {
                        if (data.isEmpty() || data.size > 64 - count) fail()
                        data.copyInto(signature, count); count += data.size
                    } else {
                        // Upstream native getchallenge hashes the 16 bytes after opcode/status.
                        if (challenge != null || data.size != 18 || data[0] != 0x0c.toByte() || data[1] != 0.toByte()) fail()
                        challenge = data.copyOfRange(2, 18)
                    }
                    data.fill(0)
                }
                val valid = try { G7CertificateAuthenticator.verifyChallenge(remote[1].publicKey, nonce, signature) }
                    finally { signature.fill(0) }
                if (!valid) { challenge?.fill(0); fail(FailureCategory.InvalidProof) }
                val answer = try { identity.signer.signChallenge(checkNotNull(challenge)) } finally { challenge?.fill(0) }
                try { fragments(answer) } finally { answer.fill(0) }
                write(true, byteArrayOf(0x0d, 0, 2))
                val ready = auth()
                fun bondReady(bytes: ByteArray) = bytes.contentEquals(byteArrayOf(6,25)) ||
                    bytes.contentEquals(byteArrayOf(6,0)) || bytes.contentEquals(byteArrayOf(0xff.toByte(),6,1))
                try {
                    val alreadyReady = bondReady(ready)
                    // The observed 0D + 8 opaque bytes is a phase completion notification,
                    // not a decoded success status. Never log or interpret its opaque tail.
                    val completionFrame = ready.contentEquals(byteArrayOf(0x0d,0)) ||
                        ready.contentEquals(byteArrayOf(0x0d,0,2)) || (ready.size == 9 && ready[0] == 0x0d.toByte())
                    if (!alreadyReady && !completionFrame) fail(evidence=FailureEvidence.CertificateReady)
                    if (alreadyReady) {
                        inbox.resumeAcceptance()
                        write(true, byteArrayOf(6,25))
                    } else {
                        write(true, byteArrayOf(6,25))
                        val confirmation = auth()
                        try {
                            if (!bondReady(confirmation)) fail(FailureCategory.UnexpectedMessage,FailureEvidence.CertificateReady)
                        } finally { confirmation.fill(0) }
                        inbox.resumeAcceptance()
                    }
                } finally { ready.fill(0) }
                true
            }
            if (completed != true) fail(FailureCategory.Timeout)
        } finally { nonce.fill(0); signature.fill(0); challenge?.fill(0) }
        return CertificateCompletion.afterVerifiedExchange(response)
    }
}

/** Only the outer DER SEQUENCE length; certificate semantics are checked separately. */
internal object CertificateDerLength {
    fun read(bytes: ByteArray): Int? {
        if (bytes.isEmpty()) return null
        require(bytes[0] == 0x30.toByte())
        if (bytes.size < 2) return null
        val first = bytes[1].toInt() and 255
        if (first < 128) return (2 + first).also { require(first > 0) }
        val count = first and 127
        require(count in 1..2) // no indefinite length, no oversized length prefix
        if (bytes.size < 2 + count) return null
        require(bytes[2] != 0.toByte())
        var content = 0
        for (index in 2 until 2 + count) content = (content shl 8) or (bytes[index].toInt() and 255)
        require(content >= 128 && (count == 1 || content >= 256))
        return (2 + count + content).also { require(it <= 4096) }
    }
}

/** Capability returned only after the bounded certificate/challenge exchange succeeds. */
internal class CertificateCompletion private constructor(val response: ResponseCompletion) {
    companion object {
        internal fun afterVerifiedExchange(response: ResponseCompletion) = CertificateCompletion(response)
    }
    override fun toString() = "CertificateCompletion(redactado)"
}
