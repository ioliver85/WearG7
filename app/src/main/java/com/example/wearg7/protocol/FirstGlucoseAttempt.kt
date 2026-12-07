package com.example.wearg7.protocol

enum class GlucoseTerminal { Received, TimedOut, Cancelled, Failed }
class FirstGlucoseAttempt(val generation:Long, private val now:()->Long) {
 val sessionToken=Any()
 val startedElapsedMs=now()
 val deadlineElapsedMs=startedElapsedMs+120_000
 @Volatile var terminal:GlucoseTerminal?=null;private set
 @Synchronized fun remainingMs(limit:Long=120_000):Long {
  val t=now()
  if(terminal==null && (t<startedElapsedMs || t>=deadlineElapsedMs)) terminal=GlucoseTerminal.TimedOut
  return if(terminal==null) minOf(limit,deadlineElapsedMs-t) else 0
 }
 @Synchronized fun finish(value:GlucoseTerminal):Boolean {
  if(remainingMs()==0L) return false
  terminal=value;return true
 }
 override fun toString()="FirstGlucoseAttempt(redactado)"
}
