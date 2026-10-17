package com.mark2day.eams.feature.attendance.model

import com.mark2day.eams.core.network.ErrorCodes

/**
 * v1.1.1 — what the QR screen does after the server refuses a scan (pure, unit-tested).
 * The camera is always paused after a refusal; nothing is re-sent automatically.
 */
object QrScanPolicy {
    /** Retrying cannot help on this screen: show the reason and offer only "Back to Home". */
    fun isFinal(code: String): Boolean = code in ErrorCodes.SHIFT_REJECTIONS ||
        code == ErrorCodes.ALREADY_CHECKED_OUT || code == ErrorCodes.ON_APPROVED_LEAVE

    /** "Scan again" must first take a new location fix (the employee may have moved, or the fix aged out). */
    fun needsFreshFix(code: String): Boolean = code in setOf(
        ErrorCodes.OUTSIDE_GEOFENCE, ErrorCodes.VERIFICATION_EXPIRED, ErrorCodes.VERIFICATION_CONSUMED,
        ErrorCodes.LOW_GPS_ACCURACY, ErrorCodes.MOCK_LOCATION
    )
}
