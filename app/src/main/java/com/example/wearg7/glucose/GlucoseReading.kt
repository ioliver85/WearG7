package com.example.wearg7.glucose
import java.time.Instant
/** Compatibilidad del parser aislado; la UI usa únicamente ValidatedReading. */
data class GlucoseReading(val glucoseMgDl:Int,val trendRate:Double?,val timestamp:Instant,val predictedGlucose:Int?,val algorithmState:Int,val displayOnly:Boolean) {
 override fun toString()="GlucoseReading(redactado)"
}
/** Una medición admitida sin cifra representa glucosa por debajo del rango de pantalla. */
class ValidatedReading internal constructor(val attemptId:Long,val glucoseMgDl:Int?,val trendRate:Double?,val measuredAtEstimate:Instant,val receivedAt:Instant,val receivedElapsedMs:Long,val ageAtReceptionMs:Long,val sensorMeasurementSeconds:Long,val sequence:Int, internal val originalGlucoseMgDl: Int? = glucoseMgDl) {
 override fun toString()="ValidatedReading(redactado)"
}
