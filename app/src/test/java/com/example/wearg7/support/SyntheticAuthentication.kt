package com.example.wearg7.support

import com.example.wearg7.protocol.*
import com.example.wearg7.storage.*
import com.example.wearg7.bluetooth.BondState
import java.util.UUID

/** Solo para probar consumidores; no es evidencia de un sensor ni oráculo criptográfico. */
internal fun acceptedResult(id: Long): AuthenticatedSessionResult {
    val key = ByteArray(16) { it.toByte() }
    val proof = RemoteKeyProof.verify(id, key, ByteArray(8) { (it+16).toByte() },
        byteArrayOf(0xda.toByte(),0x7f,0x3d,0xf3.toByte(),0x89.toByte(),0x3d,0xa7.toByte(),0xc0.toByte())) { 0 }
    return AuthenticatedSessionResult.confirm(G7Credentials(key,null,null),proof,
        RemoteAcceptance.receive(id,AuthMessage.Status(1,1),AuthPhase.Acceptance,ResponseCompletion.afterWrite(proof)),BondState.Bonded)
}

internal fun completePublication(publication: ConfirmedPublication) {
    val attempt = publication.attempt
    attempt.beginPersistence()
    val operation = UUID.randomUUID()
    check(attempt.beginFinalPublication(operation))
    check(attempt.publishSuccess(checkNotNull(PublicationReceipt.afterCommit(
        PublicationControl(1,"wearg7_prepared_${UUID.randomUUID()}",null,operation),true))))
}
