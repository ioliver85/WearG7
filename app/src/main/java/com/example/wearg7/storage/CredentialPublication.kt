package com.example.wearg7.storage

import java.util.UUID

internal enum class PublicationWaitOutcome { Completed, Failed, Cancelled, StoragePending }
internal enum class PublicationResolution { Preparing, Prepared, FinalWriteInFlight, Confirmed, Failed, Unresolved }
internal enum class RecoveryOutcome { ConfirmedHistorical, PreviousRecovered, Unresolved, Empty, LegacyUnconfirmed }

/** Las referencias son opacas y locales. Nunca se registran mediante toString. */
internal class PublicationControl(
    val sequence: Long,
    val current: String,
    val previous: String?,
    val operation: UUID,
) {
    val schemaVersion = 1
    init {
        require(sequence > 0)
        require(PreparedCandidateCatalog.validName(current))
        require(previous == null || PreparedCandidateCatalog.validName(previous))
        require(current != previous)
    }
    override fun toString() = "PublicationControl(redactado)"
    fun matches(other: PublicationControl) = sequence == other.sequence && current == other.current &&
        previous == other.previous && operation == other.operation
}

/** Solo se emite después de que el backend confirme la escritura del control concreto. */
internal class PublicationReceipt private constructor(internal val control: PublicationControl) {
    override fun toString() = "PublicationReceipt(redactado)"
    companion object {
        internal fun afterCommit(control: PublicationControl, committed: Boolean): PublicationReceipt? =
            if (committed) PublicationReceipt(control) else null
    }
}

internal class PublicationRecovery(
    val outcome: RecoveryOutcome,
    val control: PublicationControl? = null,
    val record: CredentialRecord? = null,
) {
    override fun toString() = "PublicationRecovery(redactado)"
}

internal interface CredentialPublicationBackend {
    /** Solo se llama antes de admitir operaciones; nunca inferir durable desde caché tras un fallo. */
    fun recover(): PublicationRecovery
    fun publish(control: PublicationControl): PublicationReceipt?
    fun forget(): Boolean = false
}
