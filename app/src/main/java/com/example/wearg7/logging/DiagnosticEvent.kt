package com.example.wearg7.logging

import com.example.wearg7.protocol.FailureEvidence
import com.example.wearg7.protocol.ControlType

enum class Event { JOURNEY_REQUEST, JOURNEY_ADMISSION, JOURNEY_END, ATTEMPT_START, ATTEMPT_END,
    SCAN_START, SCAN_ACTIVE, SCAN_CANDIDATE, SCAN_RESULT, SCAN_STOP, OPERATION_START, OPERATION_END,
    PLATFORM_RESULT, PHASE_START, PHASE_END, BOND_STATE, STORAGE_STATE, READING_STATE,
    RECOVERY_START, RECOVERY_WAIT, RECOVERY_END, RESOURCE_CLOSE, CALLBACK_DISCARDED, DIAGNOSTIC_SUMMARY, AUTH_FAILURE, AUTH_CONTROL, AUTH_REQUEST_STARTED, AUTH_REQUEST_COMPLETED, CERTIFICATE_REQUEST_WRITE, AUTH_CHALLENGE_RECEIVED, AUTH_TOKEN_CHECK, AUTH_RESUME, CALLBACK_OBSERVED,
    ACTIVITY_START, ACTIVITY_RESUME, ACTIVITY_PAUSE, ACTIVITY_STOP, SYSTEM_UI_HANDOFF,
    JPAKE_ROUND_REQUEST_STARTED, JPAKE_LAST_FRAGMENT_COMPLETED, AUTO_CONNECT, DIRECT_BONDED_CONNECT }
enum class Phase { ADMISSION, SEARCH, CONNECTING, SERVICES, PREPARING, AUTHENTICATION,
    AUTH_ROUND1, AUTH_ROUND2, AUTH_ROUND3, DERIVING, VERIFYING, CONFIRMING, REMOTE_ACCEPTED,
    CERTIFICATES, CERTIFICATE_CHALLENGE, BONDING, STORAGE, READING, RECOVERY, CLEANUP, LIFECYCLE }
enum class Outcome { STARTED, COMPLETED, REJECTED, FAILED, TIMEOUT, CANCELLED, PENDING, UNRESOLVED, DISCARDED, SKIPPED }
enum class Reason { INVALID_INPUT, PERMISSIONS, BLUETOOTH_OFF, BLUETOOTH_UNAVAILABLE, LOCATION_OFF,
    BUSY, STORAGE_BLOCKED, NOT_FOUND, AMBIGUOUS, PLATFORM, DISCONNECTED, TIMEOUT, USER_CANCELLED,
    REQUIREMENTS_LOST, AMBIGUOUS_ORIGIN, LATE_CALLBACK, INVALID_MESSAGE, SENSOR_NOT_READY,
    READING_NO_GLUCOSE, READING_DISPLAY_ONLY, READING_GLUCOSE_OUT_OF_RANGE, READING_NEGATIVE_SENSOR_TIME,
    READING_AGE_EXCEEDS_SENSOR_TIME, MISSING_TIME, REPEATED_READING, OVERFLOW, AUTHENTICATION, STORAGE, EXHAUSTED,
    INCOMPATIBLE, INVALID_PROOF, UNEXPECTED_MESSAGE, REMOTE_REJECTED, LOCAL_TOKEN_HASH_MISMATCH, REMOTE_REFRESH_REQUIRED,
    UNSUPPORTED_AUTHENTICATION_PATH, UNSUPPORTED_REMOTE_STATUS, INCONSISTENT_BOND_STATE, BOND_FAILED }
enum class Severity { DEBUG, INFO, WARN, ERROR }
enum class DiagnosticChannel { AUTHENTICATION, CRYPTO_DATA, CONTROL_DATA, NONE, UNKNOWN }

class DiagnosticEvent internal constructor(
    val process: String, val sequence: Long, val elapsedMs: Long,
    val journey: Long?, val attempt: Long?, val operation: Long?, val cycle: Long?,
    val event: Event, val phase: Phase, val outcome: Outcome?, val reason: Reason?,
    val status: Int?, val channel: DiagnosticChannel?, val durationMs: Long?, val waitMs: Long?,
    val count: Int?, val retry: Int?, val severity: Severity,
    val evidence: FailureEvidence? = null,
    val expectedChannel: DiagnosticChannel? = null, val receivedChannel: DiagnosticChannel? = null,
    val controlType: ControlType? = null, val opcode: Int? = null, val messageLength: Int? = null,
    val authStatus: Int? = null, val bondStatus: Int? = null,
) {
    fun line(): String = buildList {
        add("v=1"); add("event=$event"); add("process=$process"); add("seq=$sequence")
        add("elapsedMs=$elapsedMs"); add("phase=$phase")
        journey?.let { add("journey=$it") }; attempt?.let { add("attempt=$it") }
        operation?.let { add("operation=$it") }; cycle?.let { add("cycle=$it") }
        outcome?.let { add("outcome=$it") }; reason?.let { add("reason=$it") }
        status?.let { add("status=$it") }; channel?.let { add("channel=$it") }
        durationMs?.let { add("durationMs=$it") }; waitMs?.let { add("waitMs=$it") }
        count?.let { add("count=$it") }; retry?.let { add("retry=$it") }
        evidence?.let { add("evidence=$it") }
        expectedChannel?.let { add("expectedChannel=$it") }; receivedChannel?.let { add("receivedChannel=$it") }
        controlType?.let { add("controlType=$it") }; opcode?.let { add("opcode=$it") }; messageLength?.let { add("messageLength=$it") }
        authStatus?.let { add("authStatus=$it") }; bondStatus?.let { add("bondStatus=$it") }
    }.joinToString(" ")
}
