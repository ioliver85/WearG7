package com.example.wearg7.glucose
class RawEgv(val status:Int,val sensorSeconds:Long,val sequence:Int,val ageSeconds:Int,val glucoseBits:Int,val state:Int,val trendRaw:Int,val info:Int) {
 val glucoseMgDl get()=glucoseBits and 0xfff
 val displayOnlyBits get()=glucoseBits ushr 12
 override fun toString()="RawEgv(redactado)"
}
