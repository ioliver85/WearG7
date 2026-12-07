package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.BondState

enum class AcceptanceDecision { Accepted, AwaitBond }

object RemoteAcceptancePolicy {
    fun requiresCertificates(auth: Int, bond: Int, state: BondState): Boolean =
        bond == 2 && (auth == 2 || auth == 1 && state != BondState.Bonded)
    fun evaluate(auth: Int, bond: Int, state: BondState, remoteKeyVerified: Boolean, responseSent: Boolean,
        certificatesVerified: Boolean = false): AcceptanceDecision {
        fun fail(category: FailureCategory): Nothing = throw ConnectionFailure(ConnectionStage.Confirming, category)
        if (!remoteKeyVerified || !responseSent) fail(FailureCategory.UnexpectedMessage)
        if (auth !in 0..2 || bond !in 0..3) fail(FailureCategory.UnsupportedRemoteStatus)
        if (bond == 3) fail(FailureCategory.RemoteRefreshRequired)
        if (auth == 0) fail(FailureCategory.RemoteRejected)
        if (auth == 2) {
            if (bond != 2) fail(FailureCategory.UnsupportedRemoteStatus)
            if (!certificatesVerified) fail(FailureCategory.UnsupportedAuthenticationPath)
            return if (state == BondState.Bonded) AcceptanceDecision.Accepted else AcceptanceDecision.AwaitBond
        }
        return when (bond) {
            0 -> fail(FailureCategory.UnsupportedRemoteStatus)
            1 -> when (state) {
                BondState.Bonded -> AcceptanceDecision.Accepted
                BondState.Bonding -> AcceptanceDecision.AwaitBond
                BondState.None -> fail(FailureCategory.InconsistentBondState)
            }
            2 -> if (state == BondState.Bonded) AcceptanceDecision.Accepted else fail(FailureCategory.UnsupportedAuthenticationPath)
            else -> fail(FailureCategory.UnsupportedRemoteStatus)
        }
    }
}
