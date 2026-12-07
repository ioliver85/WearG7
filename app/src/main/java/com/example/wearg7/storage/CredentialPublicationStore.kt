package com.example.wearg7.storage

/** Puerto de bytes cifrados. Los tests de este puerto no acreditan Android real. */
internal interface PublicationPersistence {
    fun readControl(): PublicationControl?
    fun readRecord(name: String): CredentialRecord?
    fun writeControl(control: PublicationControl): Boolean
    fun clearControl(): Boolean
}

internal class CredentialPublicationStore(private val disk: PublicationPersistence) : CredentialPublicationBackend {
    private var uncertain = false

    override fun recover(): PublicationRecovery {
        if (uncertain) return PublicationRecovery(RecoveryOutcome.Unresolved)
        return try {
            val control = disk.readControl() ?: return PublicationRecovery(RecoveryOutcome.Empty)
            val current = runCatching { disk.readRecord(control.current) }.getOrNull()
            if (current?.trust == CredentialTrust.RemoteAccepted) PublicationRecovery(RecoveryOutcome.ConfirmedHistorical, control, current)
            else {
                val previous = control.previous?.let { runCatching { disk.readRecord(it) }.getOrNull() }
                if (previous?.trust == CredentialTrust.RemoteAccepted)
                    PublicationRecovery(RecoveryOutcome.PreviousRecovered, control, previous)
                else PublicationRecovery(RecoveryOutcome.Unresolved, control)
            }
        } catch (_: Exception) { PublicationRecovery(RecoveryOutcome.Unresolved) }
    }

    override fun forget(): Boolean {
        val committed = runCatching { disk.clearControl() }.getOrDefault(false)
        uncertain = !committed
        return committed
    }

    override fun publish(control: PublicationControl): PublicationReceipt? {
        if (uncertain) return null
        return try {
            val old = disk.readControl()
            val previous = old?.let {
                if (runCatching { disk.readRecord(it.current) }.getOrNull()?.trust == CredentialTrust.RemoteAccepted) it.current
                else it.previous?.takeIf { name -> runCatching { disk.readRecord(name) }.getOrNull()?.trust == CredentialTrust.RemoteAccepted }
            }
            if (old?.sequence == Long.MAX_VALUE || control.sequence != (old?.sequence ?: 0L) + 1 || control.previous != previous)
                return null.also { uncertain = true }
            val record = disk.readRecord(control.current)
            if (record?.trust != CredentialTrust.RemoteAccepted) return null.also { uncertain = true }
            val committed = disk.writeControl(control)
            if (!committed) uncertain = true
            PublicationReceipt.afterCommit(control, committed)
        } catch (_: Exception) {
            uncertain = true
            null
        }
    }
}
