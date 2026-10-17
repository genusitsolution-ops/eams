package com.mark2day.eams.core.location.tracking

import com.mark2day.eams.core.network.ApiError
import com.mark2day.eams.core.network.ErrorCodes
import java.util.UUID

/**
 * Pure decision logic of periodic location collection (no Android types, unit-tested).
 *
 * Policy: collect only while the server says `tracking_active` (checked in, or in an approved
 * field visit), at the company's `interval_seconds` (default 600 s). Android may delay or stop
 * collection (Doze, OEM battery managers, the user stopping the app, permissions revoked), so
 * the interval is a target, not a guarantee. Nothing is ever interpolated or invented: a
 * missed cycle is simply a gap, which the server's day timeline shows as a gap.
 */
object TrackingPolicy {
    const val DEFAULT_INTERVAL_SECONDS = 600
    const val MIN_INTERVAL_SECONDS = 300
    const val MAX_INTERVAL_SECONDS = 3600
    /** How long to wait before re-asking the server when collection is not active. */
    const val INACTIVE_RECHECK_SECONDS = 900
    /** Pause after a failure that is worth retrying (network, timeout, 5xx, rate limit). */
    const val RETRY_DELAY_SECONDS = 120

    /** The next cycle: the server's latest `next_update_seconds`, else the config, clamped. */
    fun intervalSeconds(config: TrackingConfig?, lastPing: LocationPingResult? = null): Int {
        val raw = lastPing?.nextUpdateSeconds ?: config?.intervalSeconds ?: DEFAULT_INTERVAL_SECONDS
        return raw.coerceIn(MIN_INTERVAL_SECONDS, MAX_INTERVAL_SECONDS)
    }

    fun shouldCollect(config: TrackingConfig?): Boolean = config?.trackingActive == true

    /** A new de-duplication reference for one capture (≤ 64 chars, as the API allows). */
    fun newClientRef(): String = "and-" + UUID.randomUUID().toString()

    /** What to do with a capture the server did not accept. */
    fun onFailure(error: ApiError): FailureAction = when {
        error.isNetwork -> FailureAction.QUEUE
        error.code == ErrorCodes.RATE_LIMITED -> FailureAction.QUEUE
        (error.httpStatus ?: 0) >= 500 || error.code == ErrorCodes.SERVER -> FailureAction.QUEUE
        error.code == ErrorCodes.UNAUTHENTICATED || error.code == ErrorCodes.DEVICE_NOT_APPROVED ||
            error.code == ErrorCodes.FORBIDDEN || error.code == ErrorCodes.ACCOUNT_SUSPENDED ||
            error.code == ErrorCodes.COMPANY_INACTIVE -> FailureAction.STOP
        // 422 low accuracy / mock / validation: the server already recorded or rejected it for
        // good. Re-sending the same capture cannot change the outcome.
        else -> FailureAction.DROP
    }
}

enum class FailureAction {
    /** Keep the capture (same client_ref) and send it again later. */
    QUEUE,
    /** Discard the capture; the server's answer is final. */
    DROP,
    /** Stop collecting: the session or device is no longer valid. */
    STOP
}

/** One capture waiting to be sent, with the time it was taken (epoch ms). */
data class QueuedPing(val request: LocationPingRequest, val capturedAtMs: Long)

/**
 * Bounded offline queue. Oldest entries are dropped first; an entry older than [maxAgeMs] is
 * discarded rather than sent, because a very late point would mislead the day timeline.
 */
data class PingQueue(
    val items: List<QueuedPing> = emptyList(),
    val maxSize: Int = MAX_SIZE,
    val maxAgeMs: Long = MAX_AGE_MS
) {
    fun add(ping: QueuedPing): PingQueue {
        if (items.any { it.request.clientRef == ping.request.clientRef }) return this
        return copy(items = (items + ping).takeLast(maxSize))
    }

    fun remove(clientRef: String): PingQueue = copy(items = items.filterNot { it.request.clientRef == clientRef })

    /** Entries still worth sending at [nowMs], oldest first. */
    fun fresh(nowMs: Long): PingQueue = copy(items = items.filter { nowMs - it.capturedAtMs in 0..maxAgeMs })

    val size: Int get() = items.size

    companion object {
        const val MAX_SIZE = 8
        const val MAX_AGE_MS = 30 * 60 * 1000L
    }
}

/** What the Home screen shows about collection. Derived from the last cycle's outcome. */
enum class TrackingPhase { OFF, ACTIVE, DELAYED, PERMISSION_DENIED, SERVICES_DISABLED, UNAVAILABLE, STOPPED }

data class TrackingSnapshot(
    val phase: TrackingPhase = TrackingPhase.OFF,
    /** Epoch ms of the last capture the server accepted (or recognised as a duplicate). */
    val lastSentAtMs: Long? = null,
    val pending: Int = 0,
    val intervalSeconds: Int = TrackingPolicy.DEFAULT_INTERVAL_SECONDS
) {
    /** Plain-language status line; never claims more than the last confirmed submission. */
    fun label(minutesSinceLast: Long?): String = when (phase) {
        TrackingPhase.OFF -> "Location updates are off (you are not checked in)."
        TrackingPhase.ACTIVE -> "Location updates on, about every ${intervalSeconds / 60} min" +
            (minutesSinceLast?.let { if (it < 1) " · last sent just now" else " · last sent $it min ago" } ?: "") + "."
        TrackingPhase.DELAYED -> "Location update delayed — no connection. $pending waiting to send."
        TrackingPhase.PERMISSION_DENIED -> "Location permission is off. Updates are paused; the server records this status."
        TrackingPhase.SERVICES_DISABLED -> "Device location (GPS) is off. Updates are paused."
        TrackingPhase.UNAVAILABLE -> "Could not get a location fix. Will try again at the next update."
        TrackingPhase.STOPPED -> "Location updates stopped. Open the app to resume."
    }
}
