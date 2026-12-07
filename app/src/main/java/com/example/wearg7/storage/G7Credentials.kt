package com.example.wearg7.storage

data class G7Credentials(
    val sharedKey: ByteArray,
    val deviceAddress: String?,
    val deviceName: String?,
) {
    override fun toString(): String = "G7Credentials(redactado)"
}

enum class CredentialTrust { LegacyUnconfirmed, RemoteAccepted }

class CredentialRecord private constructor(val credentials: G7Credentials, val trust: CredentialTrust) {
    val schemaVersion: Int = 2
    companion object {
        fun decode(credentials: G7Credentials, version: Int?, storedTrust: String?): CredentialRecord {
            require(credentials.sharedKey.size == 16)
            require(version == null || version == 2) { "Versión de credenciales desconocida" }
            val trust = if (version == null || storedTrust == null) CredentialTrust.LegacyUnconfirmed else {
                require(storedTrust in CredentialTrust.entries.map { it.name })
                CredentialTrust.valueOf(storedTrust)
            }
            return CredentialRecord(credentials.copy(sharedKey = credentials.sharedKey.copyOf()), trust)
        }
    }
}
