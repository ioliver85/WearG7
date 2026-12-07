package com.example.wearg7.storage

import com.example.wearg7.protocol.*
import com.example.wearg7.support.acceptedResult
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class ResumePublicationTest {
    private fun record(trust:CredentialTrust=CredentialTrust.RemoteAccepted)=CredentialRecord.decode(
        G7Credentials(ByteArray(16){7},"synthetic",null),2,trust.name)
    private fun provider(scope:CoroutineScope,record:CredentialRecord?,outcome:RecoveryOutcome=RecoveryOutcome.ConfirmedHistorical,commit:Boolean=true,control:PublicationControl?=null):AuthenticationProcessProvider {
        val backend=object:CredentialPublicationBackend {
            override fun recover()=PublicationRecovery(outcome,control,record)
            override fun publish(control:PublicationControl)=if(commit)PublicationReceipt.afterCommit(control,true) else null
        }
        val stager=CredentialCandidateStager(CredentialCandidateBackend{CredentialCandidateSlot("wearg7_prepared_${UUID.randomUUID()}")})
        return AuthenticationProcessProvider(backend,stager,scope)
    }
    @Test fun recoveredConfirmedCredentialRequiresReservationAndExactEndpoint()=runBlocking {
        val scope=CoroutineScope(SupervisorJob()+Dispatchers.Default)
        try {
            val p=provider(scope,record())
            assertNull(p.resume("synthetic"));assertTrue(p.acquire())
            assertEquals(7,p.resume("synthetic")!!.sharedKey[0].toInt());assertNull(p.resume("other"))
            p.resume("synthetic")!!.sharedKey.fill(9)
            assertEquals(7,p.resume("synthetic")!!.sharedKey[0].toInt())
            p.invalidateResume("synthetic");assertNull(p.resume("synthetic"));p.release()
            assertNull(p.resume("synthetic"))
        }finally{scope.cancel()}
    }
    @Test fun resumedIdentityUsesTheActuallyRecoveredCandidate() = runBlocking {
        val current = "wearg7_prepared_${UUID.randomUUID()}"
        val previous = "wearg7_prepared_${UUID.randomUUID()}"
        val control = PublicationControl(2, current, previous, UUID.randomUUID())
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val restored = provider(scope, record(), RecoveryOutcome.PreviousRecovered, control = control)
            val replacement = provider(scope, record(), control = control)
            assertEquals(previous, restored.confirmedSensor()?.reference)
            assertEquals(current, replacement.confirmedSensor()?.reference)
            assertEquals(restored.confirmedSensor()?.endpoint, replacement.confirmedSensor()?.endpoint)
        } finally {
            scope.cancel()
        }
    }

    @Test fun forgettingClearsTheConfirmedSensorAndResumeCache() = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        val control = PublicationControl(1, "wearg7_prepared_${UUID.randomUUID()}", null, UUID.randomUUID())
        val backend = object : CredentialPublicationBackend {
            override fun recover() = PublicationRecovery(RecoveryOutcome.ConfirmedHistorical, control, record())
            override fun publish(control: PublicationControl): PublicationReceipt? = error("Sin alta en esta prueba")
            override fun forget() = true
        }
        val stager = CredentialCandidateStager(CredentialCandidateBackend { error("Sin alta en esta prueba") })
        val provider = AuthenticationProcessProvider(backend, stager, scope)
        try {
            assertNotNull(provider.confirmedSensor())
            assertTrue(provider.acquire())
            assertNotNull(provider.resume("synthetic"))
            provider.release()

            assertTrue(provider.forgetSensor())
            assertEquals(StorageStatus.Ready, provider.status.value)
            assertNull(provider.confirmedSensor())
            assertNull(provider.confirmedEndpoint())
            assertTrue(provider.acquire())
            assertNull(provider.resume("synthetic"))
            provider.release()
        } finally {
            scope.cancel()
        }
    }

    @Test fun legacyAndUnresolvedRecordsNeverResume()=runBlocking {
        for((record,outcome) in listOf(record(CredentialTrust.LegacyUnconfirmed) to RecoveryOutcome.LegacyUnconfirmed,
            record() to RecoveryOutcome.Unresolved)) {
            val scope=CoroutineScope(SupervisorJob()+Dispatchers.Default)
            try {
                val p=provider(scope,record,outcome);val admitted=p.acquire()
                assertNull(p.resume("synthetic"));if(admitted)p.release()
            }finally{scope.cancel()}
        }
    }
    @Test fun confirmedPublicationUpdatesCacheButUncertainPublicationCannotReuseOldKey()=runBlocking {
        for(commit in listOf(true,false)) {
            val scope=CoroutineScope(SupervisorJob()+Dispatchers.Default)
            try {
                val p=provider(scope,record(),commit=commit);assertTrue(p.acquire())
                val original=acceptedResult(71)
                val credentials=original.copyCredentials().copy(deviceAddress="synthetic")
                val result=AuthenticatedSessionResult.confirm(credentials,original.remoteKeyProof,original.remoteAcceptance,
                    com.example.wearg7.bluetooth.BondState.Bonded)
                credentials.sharedKey.fill(0);original.close()
                val attempt=AuthenticationAttempt(71)
                try{p.publish(ConfirmedPublication(result,attempt))}finally{result.close()}
                if(commit){assertEquals(AuthenticationTerminal.Succeeded,attempt.terminal);assertEquals(0,p.resume("synthetic")!!.sharedKey[0].toInt())}
                else {assertNull(p.resume("synthetic"));assertTrue(p.status.value in listOf(StorageStatus.Pending,StorageStatus.Unresolved))}
                p.release()
            }finally{scope.cancel()}
        }
    }
}
