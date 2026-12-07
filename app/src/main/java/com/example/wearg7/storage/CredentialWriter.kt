package com.example.wearg7.storage

import com.example.wearg7.logging.*
import com.example.wearg7.protocol.AuthenticatedSessionResult
import com.example.wearg7.protocol.AuthenticationAttempt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class ConfirmedPublication(val result: AuthenticatedSessionResult, val attempt: AuthenticationAttempt, val trace: TraceContext = TraceContext.None)
enum class StorageStatus { Recovering, Ready, Active, Pending, Unresolved, HistoricalConfirmed, PreviousRecovered }
private val readyStorage = MutableStateFlow(StorageStatus.Ready)

class ConfirmedSensor internal constructor(val endpoint: String, internal val reference: String) {
    override fun toString() = "ConfirmedSensor(redactado)"
}

/** La única entrada de producción exige resultado remoto; una clave libre ya no es aceptable. */
fun interface CredentialWriter {
    suspend fun publish(publication: ConfirmedPublication)
    suspend fun acquire(trace: TraceContext): Boolean = acquire()
    suspend fun acquire(): Boolean = true
    fun release() {}
    suspend fun confirmedSensor(): ConfirmedSensor? = null
    suspend fun confirmedEndpoint(): String? = null
    suspend fun resume(endpoint: String): G7Credentials? = null
    fun invalidateResume(endpoint: String) {}
    suspend fun forgetSensor(): Boolean = false
    val status: StateFlow<StorageStatus> get() = readyStorage
}
