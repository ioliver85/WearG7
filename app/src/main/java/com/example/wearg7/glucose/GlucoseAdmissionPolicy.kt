package com.example.wearg7.glucose
import com.example.wearg7.logging.*
import com.example.wearg7.protocol.G7Notification
import com.example.wearg7.bluetooth.G7GattUuids
class GlucoseAdmissionPolicy(private val trace: TraceContext = TraceContext.None) {
 private val reported=mutableSetOf<Reason>()
 private fun reject(reason:Reason):ValidatedReading? {
  if(reported.add(reason)) trace.emit(Event.READING_STATE,Phase.READING,Outcome.REJECTED,reason)
  return null
 }
 private var previous:Pair<Long,Int>?=null
 var availability:String="";private set
 fun accept(n:G7Notification,attemptId:Long):ValidatedReading? {
  if(n.characteristic!=G7GattUuids.ControlData)return reject(Reason.INVALID_MESSAGE)
  val r=G7EgvParser.decode(n.payload) ?: run {availability="Mensaje no admitido";return reject(Reason.INVALID_MESSAGE)}
  val sensorReady = r.status == 0 && r.state == 6
  if (!sensorReady) {
   availability = if (r.status == 0 && r.state == 2) "Sensor en calentamiento" else "Estado del sensor no interpretable"
  }
  if (r.glucoseBits == 0xFFFF) return reject(Reason.READING_NO_GLUCOSE)
  if (!sensorReady) return reject(Reason.SENSOR_NOT_READY)
  if(r.displayOnlyBits!=0)return reject(Reason.READING_DISPLAY_ONLY)
  // xDrip trata 0–13 como valores especiales. Dexcom muestra LOW por debajo de 40.
  if(r.glucoseMgDl !in 14..501)return reject(Reason.READING_GLUCOSE_OUT_OF_RANGE)
  if(r.sensorSeconds<0)return reject(Reason.READING_NEGATIVE_SENSOR_TIME)
  if(r.ageSeconds>r.sensorSeconds)return reject(Reason.READING_AGE_EXCEEDS_SENSOR_TIME)
  val at=n.receivedAt?:return reject(Reason.MISSING_TIME);val elapsed=n.receivedElapsedMs?:return reject(Reason.MISSING_TIME)
  val measurement=r.sensorSeconds-r.ageSeconds
  previous?.let { (p,s)->if(measurement<=p || r.sequence<=s)return reject(Reason.REPEATED_READING) }
  previous=measurement to r.sequence;availability=""
  val displayGlucose = r.glucoseMgDl.takeIf { it >= 40 }
  return ValidatedReading(attemptId,displayGlucose,if(r.trendRaw==127)null else r.trendRaw/10.0,at.minusSeconds(r.ageSeconds.toLong()),at,elapsed,r.ageSeconds*1000L,measurement,r.sequence,r.glucoseMgDl)
 }
}
