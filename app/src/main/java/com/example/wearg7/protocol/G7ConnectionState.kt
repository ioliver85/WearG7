package com.example.wearg7.protocol

sealed interface G7ConnectionState {
    data class Recovering(val presentation: com.example.wearg7.ui.RecoveryPresentation): G7ConnectionState
    data class Glucose(val presentation:com.example.wearg7.ui.FirstGlucosePresentation):G7ConnectionState
    data object Idle : G7ConnectionState
    data object Scanning : G7ConnectionState
    data class SensorFound(val name: String?, val address: String) : G7ConnectionState
    data object Connecting : G7ConnectionState
    data object DiscoveringServices : G7ConnectionState
    data class DexcomServicesReady(val name: String?, val address: String) : G7ConnectionState
    data object StartingJPake : G7ConnectionState
    data object JPakeRound1 : G7ConnectionState
    data object JPakeRound2 : G7ConnectionState
    data object JPakeRound3 : G7ConnectionState
    data object DerivingSharedKey : G7ConnectionState
    data class AuthenticationProgress(val stage: ConnectionStage) : G7ConnectionState
    data class SharedKeyReady(val name: String?, val address: String) : G7ConnectionState
    data object RemoteAccepted : G7ConnectionState
    data object Persisting : G7ConnectionState
    data object Authenticated : G7ConnectionState
    data object StoragePending : G7ConnectionState
    data object AdmissionBlocked : G7ConnectionState
    data class Error(
        val message: String,
        val recovery: Recovery = Recovery.Retry,
        val stage: ConnectionStage? = null,
        val category: FailureCategory? = null,
        val evidence: FailureEvidence? = null,
    ) : G7ConnectionState {
        constructor(failure: ConnectionFailure) : this(
            failure.userMessage, failure.recovery, failure.stage, failure.category, failure.evidence,
        )
    }
}
