package com.example.wearg7.glucose
import java.time.Instant
object G7EgvParser {
 const val Opcode=0x4e
 const val PacketSizeBytes=19
 fun decode(b:ByteArray):RawEgv? {
  if(b.size!=19 || (b[0].toInt() and 255)!=Opcode)return null
  val seconds=(0..3).fold(0){v,i->v or ((b[2+i].toInt() and 255) shl (8*i))}.toLong()
  return RawEgv(b[1].toInt() and 255,seconds,u16(b,6),u16(b,10),u16(b,12),b[14].toInt(),b[15].toInt(),b[18].toInt() and 255)
 }
 /** Parser aislado para compatibilidad y tests; no acredita admisión. */
 fun parse(packet:ByteArray,receivedAt:Instant=Instant.now()):GlucoseReading {
  val r=requireNotNull(decode(packet)){"Mensaje EGV no admitido"}
  return GlucoseReading(r.glucoseMgDl,if(r.trendRaw==127)null else r.trendRaw/10.0,receivedAt.minusSeconds(r.ageSeconds.toLong()),(u16(packet,16) and 0x3ff).takeIf{it>0},r.state,r.displayOnlyBits!=0)
 }
 private fun u16(b:ByteArray,i:Int)=(b[i].toInt() and 255) or ((b[i+1].toInt() and 255) shl 8)
}
