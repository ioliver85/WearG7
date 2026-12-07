package com.example.wearg7.storage

/** Copia efímera de una credencial confirmada; nunca es prueba de autenticación actual. */
internal class ConfirmedCredentialCache {
    private var current: G7Credentials? = null
    @Synchronized fun install(record: CredentialRecord) {
        if (record.trust != CredentialTrust.RemoteAccepted) return
        current?.sharedKey?.fill(0)
        current = record.credentials.copy(sharedKey = record.credentials.sharedKey.copyOf())
    }
    @Synchronized fun endpoint(): String? = current?.deviceAddress

    @Synchronized fun copyFor(endpoint: String): G7Credentials? = current
        ?.takeIf { it.deviceAddress == endpoint }
        ?.let { it.copy(sharedKey = it.sharedKey.copyOf()) }
    @Synchronized fun invalidate(endpoint: String) {
        if (current?.deviceAddress == endpoint) clear()
    }
    @Synchronized fun clear() {
        current?.sharedKey?.fill(0)
        current = null
    }

    override fun toString()="ConfirmedCredentialCache(redactado)"
}
