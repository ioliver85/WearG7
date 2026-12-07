package com.example.wearg7.protocol

import com.example.wearg7.bluetooth.RecoveryTarget

enum class RecoveryTerminal { Recovered, Exhausted, Cancelled, InterventionRequired }

class RecoveryCycle(val journeyId: Long, val target: RecoveryTarget, val disconnectedAtElapsedMs: Long,
    limitMs: Long? = 600_000) {
    val bounded = limitMs != null
    val deadlineElapsedMs = limitMs?.let { disconnectedAtElapsedMs + it } ?: Long.MAX_VALUE
    var attemptsStarted = 0; private set
    var nextAttemptAtElapsedMs = disconnectedAtElapsedMs + 5_000; private set
    var terminal: RecoveryTerminal? = null; private set
    @Synchronized fun canStart(now: Long) = terminal == null && (!bounded || attemptsStarted < 3) && now >= nextAttemptAtElapsedMs && now < deadlineElapsedMs
    @Synchronized fun start(now: Long) { check(canStart(now)); if (attemptsStarted < Int.MAX_VALUE) attemptsStarted++ }
    @Synchronized fun scheduleNext(completedAt: Long) {
        require(attemptsStarted > 0 && (!bounded || attemptsStarted < 3))
        nextAttemptAtElapsedMs = completedAt + if(attemptsStarted == 1) 15_000 else 30_000
    }
    @Synchronized fun finish(value: RecoveryTerminal, now: Long): Boolean {
        if(terminal != null || value == RecoveryTerminal.Recovered && now >= deadlineElapsedMs) return false
        terminal = value; return true
    }
    override fun toString() = "RecoveryCycle(redactado)"
}
