// SANDBOX-ONLY contract check: real JSON captured from the v4 backend (local Kernel + MariaDB),
// parsed by the app's own models and logic. Uses the retrofit stub only to feed safeApiCall.
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.mark2day.eams.core.location.tracking.*
import com.mark2day.eams.core.network.*
import com.mark2day.eams.feature.attendance.model.*
import com.mark2day.eams.feature.dashboard.presentation.HomeUiState
import kotlinx.coroutines.runBlocking
import java.io.File
import java.time.Instant
import java.time.ZoneId

val gson = Gson(); var pass = 0; var fail = 0
lateinit var dir: File
fun check(ok: Boolean, what: String) { if (ok) { pass++; println("  PASS  $what") } else { fail++; println("  FAIL  $what") } }
inline fun <reified T> data(name: String): T {
    val type = TypeToken.getParameterized(BaseApiResponse::class.java, T::class.java).type
    val env: BaseApiResponse<T> = gson.fromJson(File(dir, "$name.json").readText(), type)
    check(env.success == true, "$name: success envelope")
    return env.data!!
}
fun main(args: Array<String>) = runBlocking {
    dir = File(args[0]); val ist = ZoneId.of("Asia/Kolkata")
    val ended = data<AttendanceStatus>("status_ended")
    val sEnded = AttendanceActionState.from(ended, null, ist, Instant.parse("2030-01-09T15:32:00Z"))
    check(ended.shiftWindow?.state == "ENDED" && sEnded.kind == ActionKind.BLOCKED && !sEnded.enabled, "21:02 on 09:00–18:00: button blocked")
    check(sEnded.note == "The check-in window for your shift Contract Day (09:00–18:00) closed at 06:00 PM. Contact HR if you need an exception.", "21:02 note: ${sEnded.note}")

    val rej = safeApiCall<AttendanceDay> { retrofit2.Response(409, null, okhttp3.ResponseBody(File(dir, "checkin_rejected_ended.json").readText())) }
    val err = (rej as? ApiResult.Failure)?.error
    check(err?.code == "E_SHIFT_ENDED" && err.httpStatus == 409 && err.code in ErrorCodes.SHIFT_REJECTIONS, "qr-scan 409 parsed as E_SHIFT_ENDED (no crash)")
    check(err != null && shiftRejectionText(err, ist, Instant.parse("2030-01-09T15:32:00Z")).contains("closed at 06:00 PM"), "409 message uses the server's closes_at")

    val ns = AttendanceActionState.from(data<AttendanceStatus>("status_not_started"), null, ist, Instant.parse("2030-01-09T01:30:00Z"))
    check(ns.kind == ActionKind.BLOCKED && ns.note == "Check-in for your shift Contract Day (09:00–18:00) opens at 08:00 AM.", "07:00: ${ns.note}")

    val late = data<AttendanceStatus>("status_late")
    val sl = AttendanceActionState.from(late, null, ist, Instant.parse("2030-01-09T04:10:00Z"))
    check(sl.kind == ActionKind.CHECK_IN && sl.enabled && sl.tone == ActionTone.WARNING && sl.note!!.endsWith("marked late (25 min)."), "09:40: ${sl.note}")

    check(!TrackingPolicy.shouldCollect(data<TrackingConfig>("tracking_config_offduty")), "tracking-config off duty → no collection")

    val punched = data<AttendanceDay>("checkin_accepted_late")
    check(punched.checkInShiftState == "LATE" && punched.isLate == true, "qr-scan 201: check_in_shift_state LATE parsed")

    val onDuty = data<AttendanceStatus>("status_on_duty"); val today = data<AttendanceDay>("today_on_duty")
    val home = HomeUiState(status = onDuty, today = today)
    check(home.actionState.kind == ActionKind.CHECK_OUT && home.onDuty && home.breaksAvailable, "after check-in: Check Out, on duty, breaks available")
    check(today.locationPingIntervalSeconds == 900, "today: location_ping_interval_seconds = company setting (seed: 900)")

    val cfg = data<TrackingConfig>("tracking_config_active")
    check(TrackingPolicy.shouldCollect(cfg) && TrackingPolicy.intervalSeconds(cfg) == cfg.intervalSeconds && cfg.trackingContext == "CHECKED_IN", "tracking-config on duty → collect at the company interval (${cfg.intervalSeconds} s)")

    val p1 = data<LocationPingResult>("ping_first"); val p2 = data<LocationPingResult>("ping_retry_same_ref")
    check(p1.duplicate == false && p1.presenceStatus == "INSIDE" && p1.nextUpdateSeconds == cfg.intervalSeconds && p1.trackingActive == true, "ping: stored, INSIDE, next update = company interval")
    check(p2.duplicate == true && p2.locationEventId == p1.locationEventId, "retry with same client_ref: duplicate, same event id")
    check(data<TrackingStatusResult>("tracking_status_denied").trackingStatus == "PERMISSION_DENIED", "tracking-status recorded")

    // Request keys the app sends must all be keys the backend's validator knows.
    val allowed = setOf("latitude","longitude","accuracy_m","altitude_m","speed_mps","provider_source","is_mock","battery_level","network_type","device_time","client_ref","tracking_status")
    val sent = gson.toJsonTree(LocationPingRequest(1.0, 2.0, 5.0, null, null, "FUSED", false, 50, "WIFI", "2030-01-09T09:41:00+05:30", "and-x")).asJsonObject.keySet()
    check(allowed.containsAll(sent), "ping request keys ⊆ backend locationRules: $sent")
    println("CONTRACT: $pass passed, $fail failed"); if (fail > 0) kotlin.system.exitProcess(1)
}
