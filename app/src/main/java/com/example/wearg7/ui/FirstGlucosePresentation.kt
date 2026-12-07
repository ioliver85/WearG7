package com.example.wearg7.ui
import com.example.wearg7.glucose.*
import com.example.wearg7.protocol.Recovery

enum class GlucosePhase { Preparing, Waiting, Received, TimedOut, Cancelled, Failed }
internal fun ValidatedReading.glucoseText(): String = glucoseMgDl?.let { "$it mg/dL" } ?: "BAJO"

internal fun trendText(changeMgDl: Int?): String {
    val change = changeMgDl ?: return "Tendencia no disponible"
    return "Tendencia ${glucoseChangeText(change)} mg/dL"
}

data class FirstGlucosePresentation(val phase:GlucosePhase,val latestReading:ValidatedReading?=null,val sensorAvailability:String="",val freshness:Freshness=Freshness.Unknown,val recovery:Recovery=Recovery.Retry) {
 val busy get()=phase==GlucosePhase.Preparing || phase==GlucosePhase.Waiting
 override fun toString()="FirstGlucosePresentation(redactado)"
}
