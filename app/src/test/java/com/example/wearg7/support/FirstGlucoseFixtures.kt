package com.example.wearg7.support
object FirstGlucoseFixtures {
 fun packet(age:Int=2,glucose:Int=100,status:Int=0,state:Int=6,display:Int=0,info:Int=0,trend:Int=10,seconds:Int=3600,sequence:Int=12):ByteArray = ByteArray(19).also { b ->
  fun u16(i:Int,v:Int) { b[i]=v.toByte();b[i+1]=(v ushr 8).toByte() }
  b[0]=0x4e;b[1]=status.toByte();for(i in 0..3)b[2+i]=(seconds ushr (i*8)).toByte()
  u16(6,sequence);u16(10,age);u16(12,glucose or (display shl 12));b[14]=state.toByte();b[15]=trend.toByte();b[18]=info.toByte()
 }
}
