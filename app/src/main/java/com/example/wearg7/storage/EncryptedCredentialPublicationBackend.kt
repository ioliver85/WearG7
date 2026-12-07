package com.example.wearg7.storage

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.io.*
import java.util.UUID

/** Adaptador aislado. No sustituye CredentialStore ni se habilita antes de G-ANDROID. */
internal class EncryptedCredentialPublicationBackend(context: Context) : CredentialPublicationBackend {
    private val context = context.applicationContext
    private fun encrypted(name: String) = EncryptedSharedPreferences.create(
        context, name, MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )
    private val prefs by lazy { encrypted("wearg7_publication_control") }
    private val store = CredentialPublicationStore(object : PublicationPersistence {
        override fun readControl(): PublicationControl? =
            prefs.getString("control", null)?.let { PublicationControlCodec.decode(Base64.decode(it, Base64.NO_WRAP)) }
        override fun readRecord(name: String): CredentialRecord? {
            require(PreparedCandidateCatalog.validName(name))
            val source = encrypted(name)
            if (source.getString("candidate_state", null) != "prepared") return null
            if (!source.contains("credential_schema") || !source.contains("credential_trust")) return null
            val key = source.getString("shared_key", null)?.let { Base64.decode(it, Base64.NO_WRAP) } ?: return null
            try {
                return CredentialRecord.decode(
                    G7Credentials(key, source.getString("device_address", null), source.getString("device_name", null)),
                    source.getInt("credential_schema", 0), source.getString("credential_trust", null),
                )
            } finally { key.fill(0) }
        }
        override fun writeControl(control: PublicationControl): Boolean =
            prefs.edit().putString("control", Base64.encodeToString(PublicationControlCodec.encode(control), Base64.NO_WRAP)).commit()

        override fun clearControl(): Boolean = prefs.edit().remove("control").commit()
    })
    override fun recover() = store.recover()
    override fun publish(control: PublicationControl) = store.publish(control)

    override fun forget(): Boolean {
        if (!context.deleteSharedPreferences("wearg7_credentials") || !store.forget()) return false
        // Sin selector, el catálogo puede eliminar las copias cifradas abandonadas.
        runCatching { EncryptedCredentialCandidateBackend(context).recoverAbandoned() }
        return true
    }
}

/** Perfil local, no trama remota. Rechazo estricto de extensiones y versiones. */
internal object PublicationControlCodec {
    fun encode(control: PublicationControl): ByteArray = ByteArrayOutputStream().use { bytes ->
        DataOutputStream(bytes).use { out ->
            out.writeInt(1); out.writeLong(control.sequence); out.writeUTF(control.current)
            out.writeBoolean(control.previous != null); control.previous?.let(out::writeUTF)
            out.writeLong(control.operation.mostSignificantBits); out.writeLong(control.operation.leastSignificantBits)
        }
        bytes.toByteArray()
    }
    fun decode(bytes: ByteArray): PublicationControl {
        require(bytes.size in 1..512)
        return DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            require(input.readInt() == 1)
            val sequence = input.readLong()
            val current = input.readUTF()
            val previous = if (input.readBoolean()) input.readUTF() else null
            val operation = UUID(input.readLong(), input.readLong())
            require(input.available() == 0)
            PublicationControl(sequence, current, previous, operation)
        }
    }
}
