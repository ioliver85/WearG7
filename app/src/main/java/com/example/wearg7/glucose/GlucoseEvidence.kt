package com.example.wearg7.glucose
/** Puerto sin observador en release. Nunca registra ni transmite datos. */
interface GlucoseEvidenceSink {
 fun begin(start:Long,deadline:Long)
 fun packet(bytes:ByteArray,received:Long)
 fun confirmed(at:Long)
 fun admitted(at:Long)
 fun presented(text:String,at:Long,internalAge:Long?)
 fun clear()
}
object GlucoseEvidence { @Volatile var sink:GlucoseEvidenceSink?=null }
