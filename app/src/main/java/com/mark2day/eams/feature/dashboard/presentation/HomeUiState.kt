package com.mark2day.eams.feature.dashboard.presentation

import com.mark2day.eams.core.location.tracking.TrackingSnapshot
import com.mark2day.eams.core.network.ErrorCodes
import com.mark2day.eams.feature.attendance.model.AttendanceActionState
import com.mark2day.eams.feature.attendance.model.AttendanceDay
import com.mark2day.eams.feature.attendance.model.AttendanceMode
import com.mark2day.eams.feature.attendance.model.AttendanceStatus
import com.mark2day.eams.feature.attendance.model.NextAction
import com.mark2day.eams.feature.profile.data.ProfileMe

/** One attendance mode as offered on the Mark Attendance chooser (A-09b). */
data class ModeOption(val mode: String, val available: Boolean, val reason: String?)

data class HomeUiState(
    val loading: Boolean = false,
    val cachedName: String? = null,
    val profile: ProfileMe? = null,
    val today: AttendanceDay? = null,
    val status: AttendanceStatus? = null,
    val unreadNotifications: Int = 0,
    val error: String? = null,
    val breakBusy: Boolean = false,
    val breakMessage: String? = null,
    val breakError: String? = null,
    /** True from the first successful status read; before that the screen shows placeholders. */
    val loadedOnce: Boolean = false,
    val tracking: TrackingSnapshot = TrackingSnapshot(),
    /** v1.2.0 — employee photo (null: show the default avatar). */
    val photo: android.graphics.Bitmap? = null
) {
    val nextAction: String? get() = status?.nextAction ?: today?.nextAction
    val isCheckedInOpen: Boolean get() = today?.checkInTime != null && today.checkOutTime == null

    /** Main button state, from the server's status only (see [AttendanceActionState]). */
    val actionState: AttendanceActionState get() = AttendanceActionState.from(status, today)

    /** On duty per the server: an open session that can still be checked out. */
    val onDuty: Boolean get() = nextAction == NextAction.CHECK_OUT

    /** Breaks exist only inside an open, checked-out-able session. */
    val breaksAvailable: Boolean get() = onDuty && isCheckedInOpen

    /**
     * Permitted modes from the server (`permitted_modes`, API v1.1.1). Older servers do not send
     * it; then Face is assumed permitted and QR is offered only when `qr.enabled`.
     */
    val modeOptions: List<ModeOption>
        get() {
            val s = status ?: return emptyList()
            val permitted = s.permittedModes ?: buildList {
                add(AttendanceMode.FACE)
                if (s.qr?.enabled == true) add(AttendanceMode.QR)
            }
            return permitted.map { mode ->
                val info = s.verificationModes?.get(mode)
                val legacyFaceBlockers = if (mode == AttendanceMode.FACE) s.blockers.orEmpty() else emptyList()
                val blockers = (info?.blockers ?: legacyFaceBlockers)
                    .filterNot { it == ErrorCodes.ALREADY_CHECKED_IN }
                val available = info?.available ?: blockers.isEmpty()
                ModeOption(mode, available, blockers.firstOrNull()?.let(::blockerText))
            }
        }
}

/** Plain-language reason for a blocker code from `GET /attendance/status`. */
fun blockerText(code: String): String = when (code) {
    ErrorCodes.FACE_NOT_ENROLLED -> "Face not enrolled yet"
    ErrorCodes.FACE_PROVIDER_UNAVAILABLE -> "Face verification is currently unavailable"
    ErrorCodes.FACE_MODE_DISABLED -> "Face attendance is disabled by your company"
    ErrorCodes.QR_DISABLED -> "QR attendance is disabled by your company"
    ErrorCodes.ON_APPROVED_LEAVE -> "You are on approved leave today"
    ErrorCodes.DEVICE_NOT_APPROVED -> "This device is not approved"
    ErrorCodes.SECOND_DEVICE_PENDING -> "Device approval pending"
    ErrorCodes.DEVICE_REJECTED -> "This device was rejected"
    ErrorCodes.ALREADY_CHECKED_IN -> "Already checked in"
    ErrorCodes.SHIFT_NOT_STARTED -> "Your shift check-in window has not opened yet"
    ErrorCodes.SHIFT_ENDED -> "Your shift check-in window has closed"
    ErrorCodes.NON_WORKING_DAY -> "Today is not a working day for your shift"
    else -> ErrorCodes.friendly(code) ?: code.removePrefix("E_").lowercase().replace('_', ' ')
        .replaceFirstChar { it.uppercase() }
}
