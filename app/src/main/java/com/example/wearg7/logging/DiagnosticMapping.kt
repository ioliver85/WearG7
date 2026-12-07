package com.example.wearg7.logging

import com.example.wearg7.protocol.*
import com.example.wearg7.bluetooth.G7GattUuids
fun java.util.UUID.diagnosticChannel(): DiagnosticChannel? = when(this) {
    G7GattUuids.Authentication -> DiagnosticChannel.AUTHENTICATION
    G7GattUuids.CryptoData -> DiagnosticChannel.CRYPTO_DATA
    G7GattUuids.ControlData -> DiagnosticChannel.CONTROL_DATA
    else -> null
}
fun ConnectionFailure.diagnosticReason(): Reason = when(category) {
    FailureCategory.InvalidCode -> Reason.INVALID_INPUT
    FailureCategory.Permissions -> Reason.PERMISSIONS
    FailureCategory.BluetoothOff -> Reason.BLUETOOTH_OFF
    FailureCategory.BluetoothUnavailable -> Reason.BLUETOOTH_UNAVAILABLE
    FailureCategory.LocationOff -> Reason.LOCATION_OFF
    FailureCategory.NotFound -> Reason.NOT_FOUND
    FailureCategory.Ambiguous -> Reason.AMBIGUOUS
    FailureCategory.Disconnected -> Reason.DISCONNECTED
    FailureCategory.Timeout, FailureCategory.InitialDeadline, FailureCategory.AuthenticationTimeout, FailureCategory.StorageTimeout -> Reason.TIMEOUT
    FailureCategory.StorageFailure -> Reason.STORAGE
    FailureCategory.Incompatible -> Reason.INCOMPATIBLE
    FailureCategory.InvalidProof -> Reason.INVALID_PROOF
    FailureCategory.InvalidMessage -> Reason.INVALID_MESSAGE
    FailureCategory.UnexpectedMessage -> Reason.UNEXPECTED_MESSAGE
    FailureCategory.ReceiveOverflow -> Reason.OVERFLOW
    FailureCategory.RemoteRejected -> if (evidence == FailureEvidence.TokenHashMismatch) Reason.LOCAL_TOKEN_HASH_MISMATCH else Reason.REMOTE_REJECTED
    FailureCategory.RemoteRefreshRequired -> Reason.REMOTE_REFRESH_REQUIRED
    FailureCategory.UnsupportedAuthenticationPath -> Reason.UNSUPPORTED_AUTHENTICATION_PATH
    FailureCategory.UnsupportedRemoteStatus -> Reason.UNSUPPORTED_REMOTE_STATUS
    FailureCategory.InconsistentBondState -> Reason.INCONSISTENT_BOND_STATE
    FailureCategory.BondFailed -> Reason.BOND_FAILED
    else -> Reason.PLATFORM
}
fun ConnectionStage.diagnosticPhase(): Phase = when(this) {
    ConnectionStage.Input, ConnectionStage.Prerequisites -> Phase.ADMISSION
    ConnectionStage.Scanning -> Phase.SEARCH
    ConnectionStage.Connecting -> Phase.CONNECTING
    ConnectionStage.Services -> Phase.SERVICES
    ConnectionStage.Preparing -> Phase.PREPARING
    ConnectionStage.Round1 -> Phase.AUTH_ROUND1
    ConnectionStage.Round2 -> Phase.AUTH_ROUND2
    ConnectionStage.Round3 -> Phase.AUTH_ROUND3
    ConnectionStage.VerifyingRemoteKey -> Phase.VERIFYING
    ConnectionStage.Confirming -> Phase.CONFIRMING
    ConnectionStage.Certificates -> Phase.CERTIFICATES
    ConnectionStage.CertificateChallenge -> Phase.CERTIFICATE_CHALLENGE
    ConnectionStage.Bonding -> Phase.BONDING
    ConnectionStage.Persisting -> Phase.STORAGE
    ConnectionStage.PreparingGlucose, ConnectionStage.ReceivingGlucose -> Phase.READING
    else -> Phase.AUTHENTICATION
}
