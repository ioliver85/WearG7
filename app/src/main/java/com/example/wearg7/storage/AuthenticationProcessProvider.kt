package com.example.wearg7.storage

import com.example.wearg7.logging.*
import android.content.Context
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

/** Propietario de proceso: nunca retiene Activity/ViewModel ni hereda su Job. */
internal class AuthenticationProcessProvider(
    backend: CredentialPublicationBackend,
    private val stager: CredentialCandidateStager,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) : CredentialWriter {
    private val gate = Any()
    private val coordinator = CredentialPublicationCoordinator(backend, scope)
    private val resumable = ConfirmedCredentialCache()
    private var installedReference: String? = null
    private var initialized = false
    private var reserved = false
    private var recoveryOutcome = RecoveryOutcome.Empty
    private val mutableStatus = MutableStateFlow(StorageStatus.Recovering)
    override val status = mutableStatus.asStateFlow()
    private val recovery = scope.async {
        val recovered = coordinator.recover(G7Logger.root.operation())
        recovered.record?.let { record ->
            try {
                synchronized(gate) {
                    resumable.install(record)
                    installedReference = coordinator.confirmedReference()
                }
            } finally { record.credentials.sharedKey.fill(0) }
        }
        synchronized(gate) { recoveryOutcome = recovered.outcome; initialized = true; update() }
    }
    init {
        scope.launch {
            recovery.await()
            coordinator.resolution.collect { synchronized(gate) { update() } }
        }
    }
    private fun update() {
        mutableStatus.value = when {
            !initialized -> StorageStatus.Recovering
            !coordinator.canAdmit -> if (coordinator.resolution.value == PublicationResolution.FinalWriteInFlight) StorageStatus.Pending else StorageStatus.Unresolved
            reserved -> StorageStatus.Active
            coordinator.resolution.value == PublicationResolution.Confirmed || recoveryOutcome == RecoveryOutcome.ConfirmedHistorical -> StorageStatus.HistoricalConfirmed
            recoveryOutcome == RecoveryOutcome.PreviousRecovered -> StorageStatus.PreviousRecovered
            else -> StorageStatus.Ready
        }
    }
    override suspend fun acquire(trace: TraceContext): Boolean {
        val admitted=acquire()
        trace.emit(Event.STORAGE_STATE,Phase.STORAGE,if(admitted) Outcome.COMPLETED else Outcome.REJECTED,if(admitted) null else Reason.STORAGE_BLOCKED)
        return admitted
    }
    override suspend fun acquire(): Boolean {
        recovery.await()
        return synchronized(gate) {
            if (reserved || !coordinator.canAdmit) false
            else { reserved = true; update(); true }
        }
    }
    override suspend fun confirmedEndpoint(): String? {
        recovery.await()
        return synchronized(gate) {
            resumable.endpoint().takeIf { installedReference == coordinator.confirmedReference() }
        }
    }

    override suspend fun confirmedSensor(): ConfirmedSensor? {
        recovery.await()
        return synchronized(gate) {
            val endpoint = resumable.endpoint() ?: return@synchronized null
            installedReference?.takeIf { it == coordinator.confirmedReference() }?.let { ConfirmedSensor(endpoint, it) }
        }
    }

    override suspend fun resume(endpoint: String): G7Credentials? {
        recovery.await()
        return synchronized(gate) {
            if (!reserved || !initialized || !coordinator.canAdmit ||
                installedReference != coordinator.confirmedReference()) null else resumable.copyFor(endpoint)
        }
    }
    override fun invalidateResume(endpoint: String) { resumable.invalidate(endpoint) }
    override suspend fun publish(publication: ConfirmedPublication) {
        synchronized(gate) { check(reserved && initialized) }
        val candidate = stager.stage(publication.result, publication.attempt,publication.trace)
        val credentials = publication.result.copyCredentials()
        try {
            credentials.deviceAddress?.let(resumable::invalidate)
            coordinator.publish(candidate, publication.attempt,publication.trace)
            if (publication.attempt.terminal == com.example.wearg7.protocol.AuthenticationTerminal.Succeeded) {
                val record = CredentialRecord.decode(credentials,2,CredentialTrust.RemoteAccepted.name)
                try {
                    synchronized(gate) {
                        resumable.install(record)
                        installedReference = coordinator.confirmedReference()
                    }
                } finally { record.credentials.sharedKey.fill(0) }
            }
        }
        finally { credentials.sharedKey.fill(0); synchronized(gate) { update() } }
    }
    override suspend fun forgetSensor(): Boolean {
        recovery.await()
        synchronized(gate) {
            if (reserved) return false
            reserved = true
            resumable.clear()
            installedReference = null
            update()
        }
        return scope.async {
            try {
                val committed = coordinator.forget()
                if (committed) synchronized(gate) { recoveryOutcome = RecoveryOutcome.Empty }
                committed
            } finally {
                release()
            }
        }.await()
    }

    override fun release() = synchronized(gate) { reserved = false; update() }

    companion object {
        @Volatile private var instance: AuthenticationProcessProvider? = null
        fun get(context: Context): AuthenticationProcessProvider = instance ?: synchronized(this) {
            instance ?: context.applicationContext.let { app ->
                AuthenticationProcessProvider(EncryptedCredentialPublicationBackend(app), CredentialCandidateStager(EncryptedCredentialCandidateBackend(app)))
            }.also { instance = it }
        }
    }
}
