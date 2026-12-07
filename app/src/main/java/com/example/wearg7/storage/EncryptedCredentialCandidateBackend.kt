package com.example.wearg7.storage

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.io.IOException
import java.io.File

/**
 * Preparación exclusivamente: fichero cifrado nuevo por candidato, sin puntero
 * activo ni operación de publicación. CredentialStore.load() no busca estos ficheros.
 * UUID de almacenamiento, no attemptId ni identidad del sensor. No hay PIN/token.
 * No habilitar en el flujo hasta cerrar publicación, recuperación y limpieza T032/T033.
 */
internal class EncryptedCredentialCandidateBackend(context: Context) : CredentialCandidateBackend {
    private val context = context.applicationContext
    private val catalog = PreparedCandidateCatalog(File(this.context.filesDir, "wearg7_candidate_catalog"))
    override fun abandon(slot: CredentialCandidateSlot) = catalog.abandon(slot)
    fun recoverAbandoned(maxEntries: Int = 32): CandidateRecovery {
        // Si no se puede leer el selector, no borrar datos potencialmente activos.
        val recovery = EncryptedCredentialPublicationBackend(context).recover()
        if (recovery.outcome == RecoveryOutcome.Unresolved) return CandidateRecovery(0, 0, 0)
        val protected = setOfNotNull(recovery.control?.current, recovery.control?.previous)
        return catalog.recover(maxEntries, protected) { context.deleteSharedPreferences(it.storageName) }
    }

    override fun stage(record: CredentialRecord): CredentialCandidateSlot {
        require(record.trust == CredentialTrust.RemoteAccepted && record.credentials.sharedKey.size == 16)
        recoverAbandoned()
        val slot = catalog.reserve()
        try {
            val name = slot.storageName
            val prefs = EncryptedSharedPreferences.create(
                context, name,
                MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
            if (prefs.contains("candidate_state")) throw IOException("Espacio de preparación ocupado")
            val stored = prefs.edit()
                .putString("candidate_state", "prepared")
                .putInt("credential_schema", record.schemaVersion)
                .putString("credential_trust", record.trust.name)
                .putString("shared_key", Base64.encodeToString(record.credentials.sharedKey, Base64.NO_WRAP))
                .putString("device_address", record.credentials.deviceAddress)
                .putString("device_name", record.credentials.deviceName)
                .commit()
            if (!stored) throw IOException("No se pudo preparar el candidato cifrado")
            return slot
        } catch (failure: Exception) {
            catalog.abandon(slot)
            throw failure
        }
    }
}
