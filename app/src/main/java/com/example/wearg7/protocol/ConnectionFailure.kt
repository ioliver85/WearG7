package com.example.wearg7.protocol

enum class Recovery { Retry, EditCode, RequestPermissions, ApplicationSettings, BluetoothSettings, LocationSettings, FollowupAlarmSettings, None }
/** Diagnóstico cerrado: nunca admite texto, bytes ni identidades remotas. */
enum class FailureEvidence { WrongChannel, OutsideReceiveWindow, ExcessRoundData, RepeatedRound, ReceiveQueueFull,
    CertificateMetadata, CertificateLength, CertificateEncoding, CertificateReady, TokenHashMismatch, SavedCredentialRejected }
enum class ConnectionStage { Input, Prerequisites, Scanning, Connecting, Services, Preparing, Authentication, Round1, Round2, Round3, VerifyingRemoteKey, Confirming, Certificates, CertificateChallenge, Bonding, Persisting, PreparingGlucose, ReceivingGlucose }
enum class FailureCategory { InvalidCode, Permissions, BluetoothOff, BluetoothUnavailable, LocationOff, NotFound, Ambiguous, Incompatible, Timeout, InitialDeadline, Disconnected, Platform, InvalidProof, InvalidMessage, UnexpectedMessage, ReceiveOverflow, RemoteRejected, RemoteRefreshRequired, UnsupportedAuthenticationPath, UnsupportedRemoteStatus, InconsistentBondState, BondFailed, StorageFailure, StorageTimeout, AuthenticationTimeout }
class ConnectionFailure(
    val stage: ConnectionStage,
    val category: FailureCategory,
    val recovery: Recovery = Recovery.Retry,
    val evidence: FailureEvidence? = null,
) : Exception(category.name) {
    val userMessage: String get() = when (category) {
        FailureCategory.InvalidCode -> "Introduce exactamente cuatro cifras de 0 a 9."
        FailureCategory.Permissions -> "Faltan permisos para buscar y conectar el sensor."
        FailureCategory.BluetoothOff -> "Bluetooth está desactivado. Actívalo en ajustes."
        FailureCategory.BluetoothUnavailable -> "Este reloj no dispone de Bluetooth LE compatible."
        FailureCategory.LocationOff -> "Activa la ubicación del reloj para buscar el sensor."
        FailureCategory.NotFound -> "No se encuentra el sensor. Acerca el reloj y vuelve a intentarlo."
        FailureCategory.Ambiguous -> "Hay varios sensores candidatos. Aléjate de otros sensores y vuelve a buscar."
        FailureCategory.Incompatible -> "El candidato no ofrece las capacidades requeridas del sensor."
        FailureCategory.Timeout -> "Tiempo agotado durante ${stage.label()}. Acerca el reloj y reintenta."
        FailureCategory.InitialDeadline -> "La conexión inicial ha agotado su tiempo. Vuelve a intentarlo."
        FailureCategory.Disconnected -> "El sensor se ha desconectado durante ${stage.label()}. Vuelve a intentarlo."
        FailureCategory.Platform -> "No se pudo completar ${stage.label()}; causa desconocida. Revisa Bluetooth y reintenta."
        FailureCategory.InvalidProof -> "La prueba recibida durante ${stage.label()} no es válida. Vuelve a intentarlo."
        FailureCategory.InvalidMessage -> "El mensaje recibido durante ${stage.label()} no es válido. Vuelve a intentarlo."
        FailureCategory.UnexpectedMessage -> "Se recibió un mensaje inesperado durante ${stage.label()}. Vuelve a intentarlo."
        FailureCategory.ReceiveOverflow -> "No se pudo procesar el intercambio durante ${stage.label()}. Vuelve a intentarlo."
        FailureCategory.RemoteRejected -> if (evidence == FailureEvidence.TokenHashMismatch)
            "La comprobación local de autenticación no coincide. Revisa el código de emparejamiento y vuelve a intentar."
        else "El sensor no ha aceptado la autenticación durante ${stage.label()}. Revisa el código y reintenta."
        FailureCategory.RemoteRefreshRequired -> "El sensor solicita renovar la autenticación durante ${stage.label()}. Vuelve a intentarlo."
        FailureCategory.UnsupportedAuthenticationPath -> "La ruta durante ${stage.label()} requiere certificados no disponibles."
        FailureCategory.UnsupportedRemoteStatus -> "No se reconoce la respuesta durante ${stage.label()}."
        FailureCategory.InconsistentBondState -> "No se pudo comprobar el vínculo durante ${stage.label()}. Revisa Bluetooth y reintenta."
        FailureCategory.BondFailed -> "No se completó el vínculo durante ${stage.label()}. Revisa Bluetooth y reintenta."
        FailureCategory.StorageFailure -> "No se pudo completar ${stage.label()}. Vuelve a intentarlo."
        FailureCategory.StorageTimeout -> "Se agotó el plazo de almacenamiento durante ${stage.label()}. Vuelve a intentarlo."
        FailureCategory.AuthenticationTimeout -> "Tiempo agotado durante ${stage.label()}. Vuelve a intentarlo."
    }
}
fun ConnectionStage.label(): String = when(this) {
    ConnectionStage.Input -> "la entrada del código"
    ConnectionStage.Prerequisites -> "la comprobación de permisos"
    ConnectionStage.Scanning -> "la búsqueda"
    ConnectionStage.Connecting -> "la conexión"
    ConnectionStage.Services -> "la validación de servicios"
    ConnectionStage.Preparing -> "la preparación de autenticación"
    ConnectionStage.Authentication -> "la autenticación"
    ConnectionStage.Round1 -> "la primera ronda"
    ConnectionStage.Round2 -> "la segunda ronda"
    ConnectionStage.Round3 -> "la tercera ronda"
    ConnectionStage.VerifyingRemoteKey -> "la comprobación remota de clave"
    ConnectionStage.Confirming -> "la confirmación del sensor"
    ConnectionStage.Certificates -> "el intercambio de certificados"
    ConnectionStage.CertificateChallenge -> "la firma del desafío"
    ConnectionStage.Bonding -> "la vinculación"
    ConnectionStage.PreparingGlucose -> "la preparación de glucosa"
    ConnectionStage.ReceivingGlucose -> "la recepción de glucosa"
    ConnectionStage.Persisting -> "el guardado de autenticación"
}
enum class InitialOutcome { AuthenticationStarted, Failed, Cancelled }
/** AuthenticationAccepted queda reservado al flujo remoto con recibo; no se emite por una clave local. */
enum class AttemptCompletion { LocalKeyReady, AuthenticationAccepted, StoragePending, Failed, Cancelled }
