package com.example.wearg7.protocol

object RecoveryPolicy {
    fun retryable(f: ConnectionFailure): Boolean = when(f.category) {
        FailureCategory.Disconnected -> true
        FailureCategory.NotFound -> f.stage == ConnectionStage.Scanning
        FailureCategory.Timeout -> f.stage in ConnectionStage.Scanning..ConnectionStage.Bonding ||
            f.stage == ConnectionStage.ReceivingGlucose
        FailureCategory.InitialDeadline -> f.stage in ConnectionStage.Scanning..ConnectionStage.Preparing
        FailureCategory.BondFailed -> f.stage == ConnectionStage.Bonding
        else -> false
    }
    fun terminal(f: ConnectionFailure?, attempts: Int, storagePending: Boolean): RecoveryTerminal? = when {
        storagePending -> RecoveryTerminal.InterventionRequired
        f == null || !retryable(f) -> RecoveryTerminal.InterventionRequired
        attempts >= 3 -> RecoveryTerminal.Exhausted
        else -> null
    }
}
