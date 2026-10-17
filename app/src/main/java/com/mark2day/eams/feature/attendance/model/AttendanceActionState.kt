package com.mark2day.eams.feature.attendance.model

import com.mark2day.eams.core.network.ApiError
import com.mark2day.eams.core.network.ErrorCodes
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * What the Home screen's main attendance button shows, derived only from the server's
 * `GET /attendance/status` (and `/attendance/today` as a fallback for `next_action`).
 *
 * This is presentation, not a security control: the check-in / check-out / qr-scan endpoints
 * re-evaluate the shift window, leave, device and evidence on every request, whatever the app
 * displays. No time arithmetic happens here — every window instant comes from the server, so
 * overnight shifts, grace periods, early-open minutes, week-offs, holidays and approved
 * exceptions are exactly what the backend decided.
 */
enum class ActionKind { LOADING, CHECK_IN, CHECK_OUT, DONE, CLOSED, BLOCKED }

enum class ActionTone { NEUTRAL, OK, WARNING, ERROR }

data class AttendanceActionState(
    val kind: ActionKind,
    val buttonLabel: String,
    val enabled: Boolean,
    /** Short line shown under the button (why it is disabled, or a lateness/exception note). */
    val note: String? = null,
    val tone: ActionTone = ActionTone.NEUTRAL,
    /** The server code behind a BLOCKED / CLOSED state, for analytics-free display decisions. */
    val code: String? = null
) {
    companion object {
        fun from(
            status: AttendanceStatus?,
            today: AttendanceDay?,
            zone: ZoneId = ZoneId.systemDefault(),
            now: Instant = Instant.now()
        ): AttendanceActionState {
            if (status == null && today == null) {
                return AttendanceActionState(ActionKind.LOADING, "Mark Attendance", enabled = false)
            }
            return when (status?.nextAction ?: today?.nextAction) {
                NextAction.CLOSED -> AttendanceActionState(
                    ActionKind.CLOSED, "Session Closed", enabled = false,
                    note = ErrorCodes.friendly(ErrorCodes.CHECKOUT_CLOSED), tone = ActionTone.WARNING,
                    code = ErrorCodes.CHECKOUT_CLOSED
                )
                NextAction.DONE -> AttendanceActionState(
                    ActionKind.DONE, "Attendance Complete", enabled = false,
                    note = "You have checked in and out for this shift.", tone = ActionTone.OK
                )
                NextAction.CHECK_OUT -> AttendanceActionState(ActionKind.CHECK_OUT, "Check Out", enabled = true)
                NextAction.CHECK_IN -> checkIn(status, zone, now)
                // Unknown future value: do not guess; let the server decide on the next refresh.
                else -> AttendanceActionState(ActionKind.LOADING, "Mark Attendance", enabled = false)
            }
        }

        private fun checkIn(status: AttendanceStatus?, zone: ZoneId, now: Instant): AttendanceActionState {
            val sw = status?.shiftWindow
            if (sw != null && sw.checkInAllowed == false) {
                val code = sw.rejectionCode ?: ErrorCodes.SHIFT_ENDED
                return AttendanceActionState(
                    ActionKind.BLOCKED, "Check In", enabled = false,
                    note = shiftRejectionText(code, sw.nonWorkingReason, sw.shift, sw.window, zone, now),
                    tone = ActionTone.ERROR, code = code
                )
            }
            if (status?.blockers.orEmpty().contains(ErrorCodes.ON_APPROVED_LEAVE)) {
                return AttendanceActionState(
                    ActionKind.BLOCKED, "Check In", enabled = false,
                    note = "You are on approved leave today.", tone = ActionTone.WARNING,
                    code = ErrorCodes.ON_APPROVED_LEAVE
                )
            }
            return when (sw?.state) {
                ShiftState.EXCEPTION -> AttendanceActionState(
                    ActionKind.CHECK_IN, "Check In", enabled = true,
                    note = "Approved exception — check-in allowed" +
                        (sw.exception?.validTo?.let { " until ${timeLabel(it, zone, now)}" } ?: "") + ".",
                    tone = ActionTone.OK
                )
                ShiftState.LATE -> AttendanceActionState(
                    ActionKind.CHECK_IN, "Check In", enabled = true,
                    note = "Shift started at ${sw.shift?.start ?: "--"}. Checking in now will be marked late" +
                        (sw.lateMinutes?.takeIf { it > 0 }?.let { " ($it min)" } ?: "") + ".",
                    tone = ActionTone.WARNING
                )
                ShiftState.OPEN -> AttendanceActionState(
                    ActionKind.CHECK_IN, "Check In", enabled = true,
                    note = sw.window?.lateAfter?.let { "On time until ${timeLabel(it, zone, now)}." },
                    tone = ActionTone.OK
                )
                else -> AttendanceActionState(ActionKind.CHECK_IN, "Check In", enabled = true)
            }
        }
    }
}

private val timeOnly = DateTimeFormatter.ofPattern("hh:mm a", Locale.ENGLISH)
private val dayAndTime = DateTimeFormatter.ofPattern("EEE dd MMM, hh:mm a", Locale.ENGLISH)

/** Server UTC instant → local `09:00 PM`, or `Tue 14 Oct, 08:00 AM` when it is not today. */
fun timeLabel(iso: String, zone: ZoneId, now: Instant): String = runCatching {
    val t = Instant.parse(iso).atZone(zone)
    if (t.toLocalDate() == now.atZone(zone).toLocalDate()) t.format(timeOnly) else t.format(dayAndTime)
}.getOrDefault(iso)

/**
 * Plain-language explanation of a shift rejection, with the server's own window times.
 * Used both for the Home status (`shift_window`) and for a 409 from the punch endpoints.
 */
fun shiftRejectionText(
    code: String,
    nonWorkingReason: String?,
    shift: ShiftInfo?,
    window: ShiftWindowTimes?,
    zone: ZoneId = ZoneId.systemDefault(),
    now: Instant = Instant.now()
): String {
    val shiftLabel = shift?.let { s ->
        if (s.start != null && s.end != null) {
            "${s.name?.let { "$it " } ?: ""}(${s.start}–${s.end}${if (s.overnight == true) ", overnight" else ""})"
        } else s.name
    }
    val hr = " Contact HR if you need an exception."
    return when (code) {
        ErrorCodes.SHIFT_NOT_STARTED -> "Check-in for your shift" + (shiftLabel?.let { " $it" } ?: "") +
            " opens at " + (window?.opensAt?.let { timeLabel(it, zone, now) } ?: "the start of the window") + "."
        ErrorCodes.SHIFT_ENDED -> "The check-in window for your shift" + (shiftLabel?.let { " $it" } ?: "") +
            (window?.closesAt?.let { " closed at ${timeLabel(it, zone, now)}" } ?: " has closed") + "." + hr
        ErrorCodes.NON_WORKING_DAY -> when (nonWorkingReason) {
            "WEEK_OFF" -> "Today is your weekly off."
            "HOLIDAY" -> "Today is a company holiday."
            else -> "Today is not a working day for your shift."
        } + hr
        ErrorCodes.CHECKOUT_CLOSED -> ErrorCodes.friendly(code)!!
        else -> ErrorCodes.friendly(code) ?: "Check-in is not available right now."
    }
}

/** The same text for a 409 shift rejection returned by check-in or qr-scan (its `data` object). */
fun shiftRejectionText(
    error: ApiError,
    zone: ZoneId = ZoneId.systemDefault(),
    now: Instant = Instant.now()
): String = shiftRejectionText(
    code = error.code,
    nonWorkingReason = error.dataPath("reason"),
    shift = ShiftInfo(
        name = error.dataPath("shift", "name"),
        start = error.dataPath("shift", "start"),
        end = error.dataPath("shift", "end"),
        overnight = error.dataPath("shift", "overnight")?.toBooleanStrictOrNull()
    ),
    window = ShiftWindowTimes(
        opensAt = error.dataPath("window", "opens_at"),
        closesAt = error.dataPath("window", "closes_at")
    ),
    zone = zone,
    now = now
)
