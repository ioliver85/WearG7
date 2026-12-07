package com.example.wearg7.logging

object G7Logger {
    val root: TraceContext by lazy { TraceContext.create(com.example.wearg7.BuildConfig.DEBUG, AndroidDiagnosticSink) }
}
