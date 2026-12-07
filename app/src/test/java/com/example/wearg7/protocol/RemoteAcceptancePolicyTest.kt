package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.BondState
import org.junit.Assert.*
import org.junit.Test

class RemoteAcceptancePolicyTest {
    @Test fun authTwoIsOnlyACertificateRouteAndDoesNotWeakenOtherStatuses() {
        for (state in BondState.entries) {
            assertTrue(RemoteAcceptancePolicy.requiresCertificates(2,2,state))
            val failure = runCatching { RemoteAcceptancePolicy.evaluate(2,2,state,true,true) }.exceptionOrNull() as ConnectionFailure
            assertEquals(FailureCategory.UnsupportedAuthenticationPath,failure.category)
            assertEquals(if(state == BondState.Bonded) AcceptanceDecision.Accepted else AcceptanceDecision.AwaitBond,
                RemoteAcceptancePolicy.evaluate(2,2,state,true,true,certificatesVerified=true))
        }
        for (bond in listOf(0,1,3)) {
            assertFalse(RemoteAcceptancePolicy.requiresCertificates(2,bond,BondState.Bonded))
            assertThrows(ConnectionFailure::class.java) { RemoteAcceptancePolicy.evaluate(2,bond,BondState.Bonded,true,true,true) }
        }
        assertThrows(ConnectionFailure::class.java) { RemoteAcceptancePolicy.evaluate(2,2,BondState.Bonded,false,true,true) }
    }
    @Test fun validDomainHasExactlyOneDecisionForAll24Combinations() {
        for (auth in 0..1) for (bond in 0..3) for (state in BondState.entries) {
            val result = runCatching { RemoteAcceptancePolicy.evaluate(auth, bond, state, true, true) }
            val expectedFailure = when {
                bond == 3 -> FailureCategory.RemoteRefreshRequired
                auth == 0 -> FailureCategory.RemoteRejected
                bond == 0 -> FailureCategory.UnsupportedRemoteStatus
                bond == 1 && state == BondState.None -> FailureCategory.InconsistentBondState
                bond == 2 && state != BondState.Bonded -> FailureCategory.UnsupportedAuthenticationPath
                else -> null
            }
            val label = "auth=$auth bond=$bond state=$state"
            if (expectedFailure != null) assertEquals(label, expectedFailure, (result.exceptionOrNull() as ConnectionFailure).category)
            else assertEquals(label, if (state == BondState.Bonding) AcceptanceDecision.AwaitBond else AcceptanceDecision.Accepted, result.getOrThrow())
        }
    }

    @Test fun invalidDomainPrecedesRefreshAndMissingProofNeverAccepts() {
        for ((auth, bond) in listOf(255 to 3, 0 to 255, 1 to 255)) {
            assertEquals(FailureCategory.UnsupportedRemoteStatus, failure(auth, bond, true, true))
        }
        assertEquals(FailureCategory.RemoteRefreshRequired, failure(0, 3, true, true))
        assertEquals(FailureCategory.UnexpectedMessage, failure(1, 1, false, true))
        assertEquals(FailureCategory.UnexpectedMessage, failure(1, 1, true, false))
    }
    private fun failure(auth: Int, bond: Int, proof: Boolean, sent: Boolean) =
        (runCatching { RemoteAcceptancePolicy.evaluate(auth, bond, BondState.Bonded, proof, sent) }.exceptionOrNull() as ConnectionFailure).category
}
