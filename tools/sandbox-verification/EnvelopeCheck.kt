// SANDBOX-ONLY check (uses the retrofit stub): a real v4 409 error body through safeApiCall.
import com.mark2day.eams.core.network.*
import com.mark2day.eams.feature.attendance.model.*
import kotlinx.coroutines.runBlocking
fun main() = runBlocking {
    val body = """{"success":false,"message":"Your shift check-in window has closed","data":{"shift_state":"ENDED","reason":null,"work_date":"2026-10-12","shift":{"shift_id":1,"name":"General","start":"09:00","end":"18:00","overnight":false,"grace_minutes":15,"week_offs":"SUN"},"window":{"work_date":"2026-10-12","opens_at":"2026-10-12T02:30:00Z","starts_at":"2026-10-12T03:30:00Z","late_after":"2026-10-12T03:45:00Z","closes_at":"2026-10-12T12:30:00Z","ends_at":"2026-10-12T12:30:00Z"}},"errors":[{"code":"E_SHIFT_ENDED","field":null,"detail":null}]}"""
    val r = safeApiCall<AttendanceDay> { retrofit2.Response(409, null, okhttp3.ResponseBody(body)) }
    val e = (r as ApiResult.Failure).error
    check(e.code == "E_SHIFT_ENDED" && e.httpStatus == 409) { "code" }
    check(e.dataPath("window", "closes_at") == "2026-10-12T12:30:00Z") { "nested" }
    println("409 envelope -> " + shiftRejectionText(e, java.time.ZoneId.of("Asia/Kolkata"), java.time.Instant.parse("2026-10-12T15:32:00Z")))
    println("ENVELOPE_CHECK_OK")
}
