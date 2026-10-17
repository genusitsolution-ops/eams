// TEST-ONLY STUB (not shipped): minimal surface of retrofit2.Response / okhttp3.ResponseBody used by ApiResult.kt
package retrofit2
class Response<T>(private val code: Int, private val body: T?, private val error: okhttp3.ResponseBody?) {
    val isSuccessful: Boolean get() = code in 200..299
    fun body(): T? = body
    fun errorBody(): okhttp3.ResponseBody? = error
    fun code(): Int = code
}
