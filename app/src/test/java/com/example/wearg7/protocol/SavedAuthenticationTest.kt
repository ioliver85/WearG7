package com.example.wearg7.protocol
import com.example.wearg7.bluetooth.*
import com.example.wearg7.storage.G7Credentials
import com.example.wearg7.support.*
import org.junit.Assert.*
import org.junit.Test
class SavedAuthenticationTest {
    private fun saved(address:String="synthetic")=G7Credentials(Next02VectorFixtures.bytes("key"),address,null)
    @Test fun bondedSavedKeyAuthenticatesWithoutRoundsButStillChecksAcceptance()=kotlinx.coroutines.runBlocking {
        val fixture=FixtureRoundTransport()
        val transport=object:G7Transport by fixture {
            override suspend fun write(characteristic:java.util.UUID,data:ByteArray){
                check(data.firstOrNull()!=10.toByte()){"No debe rehacer rondas"};fixture.write(characteristic,data)
            }
        }
        val credentials=saved()
        val result=G7PairingEngine(createSession={error("No crear JPAKE")}).authenticate(transport,"0123","synthetic",null,
            AuthenticationAttempt(51),FakeBondController(BondState.Bonded),{},savedCredentials=credentials)
        assertEquals(51L,result.attemptId);assertTrue(result.bondSatisfied)
        assertFalse(fixture.writes.any{it.characteristic==G7GattUuids.CryptoData});assertTrue(credentials.sharedKey.any{it!=0.toByte()})
        result.close()
    }
    @Test fun explicitlyResumesWithSavedKeyAndNoPin() = kotlinx.coroutines.runBlocking {
        val fixture = FixtureRoundTransport()
        val result = G7PairingEngine(createSession = { error("No iniciar J-PAKE al reanudar") })
            .authenticate(fixture, "", "synthetic", null, AuthenticationAttempt(54),
                FakeBondController(BondState.Bonded), {}, savedCredentials = saved(), savedOnly = true)
        assertTrue(result.bondSatisfied)
        assertFalse(fixture.writes.any { it.characteristic == G7GattUuids.CryptoData })
        result.close()
    }

    @Test fun savedOnlyWithoutMatchingBondAndKeyRequiresPairingWithoutWriting() = kotlinx.coroutines.runBlocking {
        for ((address, bond, credentials) in listOf(
            Triple("synthetic", BondState.None, saved()),
            Triple("other", BondState.Bonded, saved()),
            Triple("synthetic", BondState.Bonded, null),
        )) {
            val fixture = FixtureRoundTransport()
            val result = runCatching {
                G7PairingEngine(createSession = { error("No iniciar J-PAKE sin código") })
                    .authenticate(fixture, "", address, null, AuthenticationAttempt(55),
                        FakeBondController(bond), {}, savedCredentials = credentials, savedOnly = true)
            }
            val failure = result.exceptionOrNull() as ConnectionFailure
            assertEquals(Recovery.EditCode, failure.recovery)
            assertTrue(fixture.writes.isEmpty())
        }
    }

    @Test fun wrongSavedKeyNeverSendsAnswerOrAccepts()=kotlinx.coroutines.runBlocking {
        val fixture=FixtureRoundTransport();val wrong=G7Credentials(ByteArray(16),"synthetic",null)
        val error=runCatching{G7PairingEngine(createSession={error("No crear JPAKE")}).authenticate(fixture,"0123","synthetic",null,
            AuthenticationAttempt(52),FakeBondController(BondState.Bonded),{},savedCredentials=wrong)}.exceptionOrNull()
        assertTrue(error is ConnectionFailure);assertEquals(FailureEvidence.TokenHashMismatch,(error as ConnectionFailure).evidence)
        assertFalse(fixture.writes.any{it.payload.firstOrNull()==4.toByte()})
    }
    @Test fun missingBondOrDifferentEndpointRequiresFullExchange()=kotlinx.coroutines.runBlocking {
        for ((address,bond) in listOf("synthetic" to BondState.None,"other" to BondState.Bonded)) {
            val fixture=FixtureRoundTransport();var creates=0
            val error=runCatching{G7PairingEngine(createSession={creates++;error("full exchange reached")}).authenticate(fixture,"0123",address,null,
                AuthenticationAttempt(53),FakeBondController(bond),{},savedCredentials=saved())}.exceptionOrNull()
            assertNotNull(error);assertEquals(1,creates)
        }
    }
    @Test fun helperInvalidatesRejectedCopyAndWipesBorrowedKey()=kotlinx.coroutines.runBlocking {
        for(valid in listOf(true,false)) {
            val fixture=FixtureRoundTransport()
            val base=GlucoseSession({0L})
            val session=object:SessionConnection by base {
                override val deviceAddress="synthetic"
                override val bondController=FakeBondController(BondState.Bonded)
                override val notifications=fixture.notifications
                override suspend fun write(characteristic:java.util.UUID,data:ByteArray)=fixture.write(characteristic,data)
                override suspend fun writeWithCompletion(characteristic:java.util.UUID,data:ByteArray,completed:(Long)->Unit)=fixture.writeWithCompletion(characteristic,data,completed)
            }
            val borrowed=if(valid)saved() else G7Credentials(ByteArray(16),"synthetic",null)
            var invalidations=0
            val writer=object:com.example.wearg7.storage.CredentialWriter {
                override suspend fun publish(publication:com.example.wearg7.storage.ConfirmedPublication)=error("No publicar en helper")
                override suspend fun resume(endpoint:String):G7Credentials {assertEquals("synthetic",endpoint);return borrowed}
                override fun invalidateResume(endpoint:String){assertEquals("synthetic",endpoint);invalidations++}
            }
            val outcome=runCatching{authenticateWithSavedCredentials(session,"0123",AuthenticationAttempt(65),writer,{},
                G7PairingEngine(createSession={error("No JPAKE con vínculo/clave")}) )}
            assertEquals(valid,outcome.isSuccess);assertEquals(if(valid)0 else 1,invalidations)
            assertTrue(borrowed.sharedKey.all{it==0.toByte()});outcome.getOrNull()?.close()
        }
    }
    @Test fun cachedKeyDoesNotBypassRemoteRejectionOrLostBond()=kotlinx.coroutines.runBlocking {
        for(lostBond in listOf(false,true)) {
            val bond=FakeBondController(BondState.Bonded)
            val fixture=FixtureRoundTransport(status=if(lostBond)byteArrayOf(5,1,1) else byteArrayOf(5,0,1))
            val transport=object:G7Transport by fixture {
                override suspend fun writeWithCompletion(characteristic:java.util.UUID,data:ByteArray,completed:(Long)->Unit){
                    if(lostBond)bond.emitBond(BondState.None)
                    fixture.writeWithCompletion(characteristic,data,completed)
                }
            }
            val error=runCatching{G7PairingEngine().authenticate(transport,"0123","synthetic",null,
                AuthenticationAttempt(91),bond,{},savedCredentials=saved())}.exceptionOrNull() as ConnectionFailure
            assertEquals(if(lostBond)FailureCategory.InconsistentBondState else FailureCategory.RemoteRejected,error.category)
            assertTrue(fixture.writes.any{it.payload.firstOrNull()==4.toByte()})
            assertFalse(fixture.writes.any{it.characteristic==G7GattUuids.CryptoData})
        }
    }
    @Test fun remoteRejectionOfResumedCredentialInvalidatesItForFreshExchange()=kotlinx.coroutines.runBlocking {
        val fixture=FixtureRoundTransport(status=byteArrayOf(5,0,1));val base=GlucoseSession({0L})
        val session=object:SessionConnection by base {
            override val deviceAddress="synthetic"
            override val bondController=FakeBondController(BondState.Bonded)
            override val notifications=fixture.notifications
            override suspend fun write(characteristic:java.util.UUID,data:ByteArray)=fixture.write(characteristic,data)
            override suspend fun writeWithCompletion(characteristic:java.util.UUID,data:ByteArray,completed:(Long)->Unit)=fixture.writeWithCompletion(characteristic,data,completed)
        }
        var invalidated=false
        val writer=object:com.example.wearg7.storage.CredentialWriter {
            override suspend fun publish(publication:com.example.wearg7.storage.ConfirmedPublication)=error("No guardar")
            override suspend fun resume(endpoint:String)=saved()
            override fun invalidateResume(endpoint:String){assertEquals("synthetic",endpoint);invalidated=true}
        }
        val error=runCatching{authenticateWithSavedCredentials(session,"0123",AuthenticationAttempt(99),writer,{},G7PairingEngine())}.exceptionOrNull() as ConnectionFailure
        assertTrue(invalidated)
        assertEquals("SavedCredentialRejected",error.evidence?.name)
        assertTrue(PairingRecoveryPolicy.retryable(error))
        assertEquals(FailureCategory.RemoteRejected,error.category)
    }
}