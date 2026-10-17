package com.mark2day.eams.feature.attendance.model

import com.google.gson.annotations.SerializedName

/** Purpose values accepted by the liveness and face endpoints. */
object VerificationPurpose {
    const val CHECK_IN = "CHECK_IN"
    const val CHECK_OUT = "CHECK_OUT"
}

object NextAction {
    const val CHECK_IN = "CHECK_IN"
    const val CHECK_OUT = "CHECK_OUT"
    const val DONE = "DONE"
    /** v4: the open session was closed by the server as a missing check-out; HR must correct it. */
    const val CLOSED = "CLOSED"
}

/** v4 `shift_window.state` values sent by `GET /attendance/status`. */
object ShiftState {
    const val OPEN = "OPEN"
    const val LATE = "LATE"
    const val NOT_STARTED = "NOT_STARTED"
    const val ENDED = "ENDED"
    const val NON_WORKING_DAY = "NON_WORKING_DAY"
    const val NO_SHIFT = "NO_SHIFT"
    const val NOT_ENFORCED = "NOT_ENFORCED"
    const val EXCEPTION = "EXCEPTION"
}

object AttendanceMode {
    const val FACE = "FACE"
    const val QR = "QR"
}

// ---------------------------------------------------------------- face & liveness

data class LivenessChallengeRequest(
    @SerializedName("purpose") val purpose: String
)

data class LivenessChallenge(
    @SerializedName("challenge_id") val challengeId: String? = null,
    /** e.g. BLINK, TURN_LEFT, TURN_RIGHT, SMILE, NOD. */
    @SerializedName("actions") val actions: List<String>? = null,
    @SerializedName("nonce") val nonce: String? = null,
    @SerializedName("expires_in") val expiresIn: Int? = null,
    @SerializedName("provider_available") val providerAvailable: Boolean? = null
)

data class LivenessResult(
    @SerializedName("liveness_event_id") val livenessEventId: Long? = null,
    @SerializedName("result") val result: String? = null,
    @SerializedName("confidence") val confidence: Double? = null
)

data class FaceVerifyResult(
    @SerializedName("face_event_id") val faceEventId: Long? = null,
    @SerializedName("result") val result: String? = null,
    @SerializedName("confidence") val confidence: Double? = null,
    @SerializedName("threshold") val threshold: Double? = null
)

data class FaceEnrollResult(
    @SerializedName("face_profile_id") val faceProfileId: Long? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("message") val message: String? = null
)

// ---------------------------------------------------------------- location

/**
 * Raw coordinates only. The client never sends its own geofence verdict: the server
 * recomputes distance against the approved locations.
 */
data class LocationVerifyRequest(
    @SerializedName("latitude") val latitude: Double,
    @SerializedName("longitude") val longitude: Double,
    @SerializedName("accuracy_m") val accuracyM: Double?,
    @SerializedName("altitude_m") val altitudeM: Double?,
    @SerializedName("speed_mps") val speedMps: Double?,
    @SerializedName("provider_source") val providerSource: String,
    @SerializedName("is_mock") val isMock: Boolean,
    @SerializedName("battery_level") val batteryLevel: Int?,
    @SerializedName("network_type") val networkType: String?,
    @SerializedName("device_time") val deviceTime: String
)

data class LocationVerifyResult(
    @SerializedName("location_event_id") val locationEventId: Long? = null,
    @SerializedName("inside_geofence") val insideGeofence: Boolean? = null,
    /** `INSIDE`, `OUTSIDE` or `UNDETERMINED`. */
    @SerializedName("geofence_result") val geofenceResult: String? = null,
    @SerializedName("distance_m") val distanceM: Double? = null,
    @SerializedName("radius_m") val radiusM: Double? = null,
    @SerializedName("office") val office: LocationOffice? = null,
    /** `BLOCK`, `FLAG` or `ALLOW` — what happens if attendance is marked outside. */
    @SerializedName("outside_policy") val outsidePolicy: String? = null,
    @SerializedName("server_time") val serverTime: String? = null
)

data class LocationOffice(
    @SerializedName("office_id") val officeId: Long? = null,
    @SerializedName("office_name") val officeName: String? = null,
    @SerializedName("location_name") val locationName: String? = null,
    @SerializedName("address") val address: String? = null
)

data class ApprovedLocation(
    @SerializedName("approved_location_id") val approvedLocationId: Long? = null,
    @SerializedName("office_id") val officeId: Long? = null,
    @SerializedName("office_name") val officeName: String? = null,
    @SerializedName("location_name") val locationName: String? = null,
    @SerializedName("address") val address: String? = null,
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("radius_m") val radiusM: Double? = null
)

// ---------------------------------------------------------------- attendance

data class CheckInOutRequest(
    @SerializedName("device_uuid") val deviceUuid: String,
    @SerializedName("face_event_id") val faceEventId: Long,
    @SerializedName("liveness_event_id") val livenessEventId: Long,
    @SerializedName("location_event_id") val locationEventId: Long,
    @SerializedName("device_time") val deviceTime: String
)

/** Face ids are included only when the company requires face with QR (`qr.require_face`). */
data class QrScanRequest(
    @SerializedName("device_uuid") val deviceUuid: String,
    @SerializedName("qr_token") val qrToken: String,
    @SerializedName("location_event_id") val locationEventId: Long,
    @SerializedName("face_event_id") val faceEventId: Long? = null,
    @SerializedName("liveness_event_id") val livenessEventId: Long? = null,
    @SerializedName("device_time") val deviceTime: String
)

/**
 * `GET /attendance/today`, and the body of check-in, check-out and qr-scan responses.
 * When nothing is marked yet the server sends `date`, `status = NOT_MARKED` and nulls.
 */
data class AttendanceDay(
    @SerializedName("attendance_id") val attendanceId: Long? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("attendance_date") val attendanceDate: String? = null,
    @SerializedName("check_in_time") val checkInTime: String? = null,
    @SerializedName("check_out_time") val checkOutTime: String? = null,
    @SerializedName("check_in_time_local") val checkInTimeLocal: String? = null,
    @SerializedName("check_out_time_local") val checkOutTimeLocal: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("verification_status") val verificationStatus: String? = null,
    @SerializedName("is_late") val isLate: Boolean? = null,
    @SerializedName("late_by_minutes") val lateByMinutes: Int? = null,
    @SerializedName("is_early_exit") val isEarlyExit: Boolean? = null,
    @SerializedName("total_break_minutes") val totalBreakMinutes: Int? = null,
    @SerializedName("net_minutes") val netMinutes: Int? = null,
    @SerializedName("office") val office: NamedRef? = null,
    @SerializedName("open_break") val openBreak: OpenBreak? = null,
    @SerializedName("next_action") val nextAction: String? = null,
    @SerializedName("check_in_method") val checkInMethod: String? = null,
    @SerializedName("check_out_method") val checkOutMethod: String? = null,
    /** v4: the shift decision recorded at check-in (`OPEN`, `LATE`, `EXCEPTION`, ...). */
    @SerializedName("check_in_shift_state") val checkInShiftState: String? = null,
    /** v4: the approved attendance exception used for this check-in, if any. */
    @SerializedName("attendance_exception_id") val attendanceExceptionId: Long? = null,
    @SerializedName("location_ping_interval_seconds") val locationPingIntervalSeconds: Int? = null,
    @SerializedName("message") val message: String? = null,
    // QR responses only
    @SerializedName("qr_action") val qrAction: String? = null,
    @SerializedName("qr_station") val qrStation: QrStation? = null,
    @SerializedName("face_verification") val faceVerification: String? = null,
    @SerializedName("location") val location: PunchLocations? = null
)

data class NamedRef(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("name") val name: String? = null
)

data class OpenBreak(
    @SerializedName("break_id") val breakId: Long? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("started_at") val startedAt: String? = null
)

data class QrStation(
    @SerializedName("station_id") val stationId: Long? = null,
    @SerializedName("name") val name: String? = null
)

data class PunchLocations(
    @SerializedName("check_in") val checkIn: PunchLocation? = null,
    @SerializedName("check_out") val checkOut: PunchLocation? = null
)

data class PunchLocation(
    @SerializedName("latitude") val latitude: Double? = null,
    @SerializedName("longitude") val longitude: Double? = null,
    @SerializedName("accuracy_m") val accuracyM: Double? = null,
    @SerializedName("inside_geofence") val insideGeofence: Boolean? = null,
    @SerializedName("distance_m") val distanceM: Double? = null,
    @SerializedName("geofence_result") val geofenceResult: String? = null,
    @SerializedName("received_at") val receivedAt: String? = null
)

/** `GET /attendance/status` — preconditions the app checks before offering a punch. */
data class AttendanceStatus(
    @SerializedName("date") val date: String? = null,
    @SerializedName("next_action") val nextAction: String? = null,
    @SerializedName("can_check_in") val canCheckIn: Boolean? = null,
    @SerializedName("can_check_out") val canCheckOut: Boolean? = null,
    @SerializedName("blockers") val blockers: List<String>? = null,
    /** `["FACE","QR"]`, `["FACE"]` or `["QR"]`; absent on servers older than API v1.1.1. */
    @SerializedName("permitted_modes") val permittedModes: List<String>? = null,
    @SerializedName("verification_modes") val verificationModes: Map<String, ModeAvailability>? = null,
    @SerializedName("qr") val qr: QrPolicy? = null,
    /** v4: the server's shift-window decision. Absent on servers older than API v1.2.0. */
    @SerializedName("shift_window") val shiftWindow: ShiftWindow? = null,
    @SerializedName("server_time") val serverTime: String? = null
)

/**
 * v4 `shift_window` — computed by the server (overnight shifts, grace, early-open minutes,
 * week-offs, holidays and approved exceptions are all applied there). The app only displays it;
 * the check-in endpoints enforce it again whatever the app shows.
 */
data class ShiftWindow(
    @SerializedName("state") val state: String? = null,
    @SerializedName("check_in_allowed") val checkInAllowed: Boolean? = null,
    @SerializedName("rejection_code") val rejectionCode: String? = null,
    /** `WEEK_OFF` or `HOLIDAY` (server value), for `NON_WORKING_DAY`. */
    @SerializedName("non_working_reason") val nonWorkingReason: String? = null,
    @SerializedName("work_date") val workDate: String? = null,
    @SerializedName("shift") val shift: ShiftInfo? = null,
    @SerializedName("window") val window: ShiftWindowTimes? = null,
    @SerializedName("would_be_late") val wouldBeLate: Boolean? = null,
    @SerializedName("late_minutes") val lateMinutes: Int? = null,
    @SerializedName("exception") val exception: ShiftException? = null
)

data class ShiftInfo(
    @SerializedName("shift_id") val shiftId: Long? = null,
    @SerializedName("name") val name: String? = null,
    /** Local wall-clock `HH:mm` in the employee's time zone. */
    @SerializedName("start") val start: String? = null,
    @SerializedName("end") val end: String? = null,
    @SerializedName("overnight") val overnight: Boolean? = null,
    @SerializedName("grace_minutes") val graceMinutes: Int? = null,
    /** CSV, e.g. `SUN` or `SAT,SUN`. */
    @SerializedName("week_offs") val weekOffs: String? = null
)

/** All instants are ISO-8601 UTC. */
data class ShiftWindowTimes(
    @SerializedName("work_date") val workDate: String? = null,
    @SerializedName("opens_at") val opensAt: String? = null,
    @SerializedName("starts_at") val startsAt: String? = null,
    @SerializedName("late_after") val lateAfter: String? = null,
    @SerializedName("closes_at") val closesAt: String? = null,
    @SerializedName("ends_at") val endsAt: String? = null
)

data class ShiftException(
    @SerializedName("exception_id") val exceptionId: Long? = null,
    @SerializedName("valid_from") val validFrom: String? = null,
    @SerializedName("valid_to") val validTo: String? = null,
    @SerializedName("reason") val reason: String? = null
)

data class ModeAvailability(
    @SerializedName("enabled") val enabled: Boolean? = null,
    @SerializedName("available") val available: Boolean? = null,
    @SerializedName("blockers") val blockers: List<String>? = null
)

data class QrPolicy(
    @SerializedName("enabled") val enabled: Boolean? = null,
    @SerializedName("require_face") val requireFace: Boolean? = null,
    @SerializedName("checkout_min_minutes") val checkoutMinMinutes: Int? = null
)

data class AttendanceHistoryItem(
    @SerializedName("attendance_id") val attendanceId: Long? = null,
    @SerializedName("date") val date: String? = null,
    @SerializedName("check_in_time_local") val checkInTimeLocal: String? = null,
    @SerializedName("check_out_time_local") val checkOutTimeLocal: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("verification_status") val verificationStatus: String? = null,
    @SerializedName("is_late") val isLate: Boolean? = null,
    @SerializedName("late_by_minutes") val lateByMinutes: Int? = null,
    @SerializedName("total_break_minutes") val totalBreakMinutes: Int? = null,
    @SerializedName("net_minutes") val netMinutes: Int? = null,
    @SerializedName("is_corrected") val isCorrected: Boolean? = null,
    @SerializedName("check_in_method") val checkInMethod: String? = null
)

// ---------------------------------------------------------------- breaks

data class BreakStartRequest(
    /** `LUNCH`, `TEA` or `OTHER`. */
    @SerializedName("break_type") val breakType: String,
    @SerializedName("device_time") val deviceTime: String
)

data class BreakEndRequest(
    @SerializedName("break_id") val breakId: Long?,
    @SerializedName("device_time") val deviceTime: String
)

data class BreakResult(
    @SerializedName("break_id") val breakId: Long? = null,
    @SerializedName("break_type") val breakType: String? = null,
    @SerializedName("started_at_local") val startedAtLocal: String? = null,
    @SerializedName("max_allowed_minutes") val maxAllowedMinutes: Int? = null,
    @SerializedName("duration_minutes") val durationMinutes: Int? = null,
    @SerializedName("is_overrun") val isOverrun: Boolean? = null
)
