package com.example.wearg7.protocol

data class ConnectionPrerequisites(
    val granted: Boolean = false, val requestedBefore: Boolean = false,
    val rationale: Boolean = false, val available: Boolean = true,
    val enabled: Boolean = true, val locationEnabled: Boolean = true,
) {
    fun failure(): ConnectionFailure? = when {
        !granted -> ConnectionFailure(ConnectionStage.Prerequisites,FailureCategory.Permissions,if(requestedBefore && !rationale) Recovery.ApplicationSettings else Recovery.RequestPermissions)
        !available -> ConnectionFailure(ConnectionStage.Prerequisites,FailureCategory.BluetoothUnavailable,Recovery.None)
        !enabled -> ConnectionFailure(ConnectionStage.Prerequisites,FailureCategory.BluetoothOff,Recovery.BluetoothSettings)
        !locationEnabled -> ConnectionFailure(ConnectionStage.Prerequisites,FailureCategory.LocationOff,Recovery.LocationSettings)
        else -> null
    }
}
