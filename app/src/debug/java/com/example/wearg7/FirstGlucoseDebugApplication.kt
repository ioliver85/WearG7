package com.example.wearg7
class FirstGlucoseDebugApplication:android.app.Application() {
 override fun onCreate(){super.onCreate();com.example.wearg7.glucose.GlucoseEvidence.sink=FirstGlucoseEvidenceObserver()}
}
