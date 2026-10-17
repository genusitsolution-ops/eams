// SANDBOX-ONLY: v1.0.0 (original upload) ApiResult against a backend 409 body whose data is an object.
import com.mark2day.eams.core.network.*
import kotlinx.coroutines.runBlocking
fun main() = runBlocking {
    val body = """{"success":false,"message":"You are outside the approved location","data":{"distance_m":412.5},"errors":[{"code":"E_OUTSIDE_GEOFENCE","field":null,"detail":null}]}"""
    try {
        val r = safeApiCall<Any> { retrofit2.Response(422, null, okhttp3.ResponseBody(body)) }
        println("v1.0.0 result: $r")
    } catch (t: Throwable) { println("v1.0.0 THROWS (uncaught in safeApiCall): ${t.javaClass.name}") }
}
