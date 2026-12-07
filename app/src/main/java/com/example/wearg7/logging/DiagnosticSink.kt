package com.example.wearg7.logging

fun interface DiagnosticSink { fun emit(event: DiagnosticEvent) }

internal object AndroidDiagnosticSink : DiagnosticSink {
    override fun emit(event: DiagnosticEvent) {
        if (!com.example.wearg7.BuildConfig.DEBUG) return
        val priority = when(event.severity) {
            Severity.DEBUG -> android.util.Log.DEBUG
            Severity.INFO -> android.util.Log.INFO
            Severity.WARN -> android.util.Log.WARN
            Severity.ERROR -> android.util.Log.ERROR
        }
        android.util.Log.println(priority, "WearG7", event.line())
    }
}
