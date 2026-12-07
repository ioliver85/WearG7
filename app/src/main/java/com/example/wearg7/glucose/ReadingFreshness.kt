package com.example.wearg7.glucose

enum class Freshness { Current, Stale, Unknown }
object ReadingFreshness {
 fun ageMs(reading:ValidatedReading,now:Long):Long?=if(now<reading.receivedElapsedMs) null else reading.ageAtReceptionMs+(now-reading.receivedElapsedMs)
 fun classify(reading:ValidatedReading,now:Long):Freshness=ageMs(reading,now)?.let { if(it<600_000) Freshness.Current else Freshness.Stale } ?: Freshness.Unknown
}
