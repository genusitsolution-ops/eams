package com.mark2day.eams.core.network

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonParseException
import kotlinx.coroutines.CancellationException
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/** Result of one API call, already unwrapped from the envelope. */
sealed interface ApiResult<out T> {
    /** [data] is null when the server returned an empty `data` object for the call. */
    data class Success<T>(val data: T?, val message: String?) : ApiResult<T>
    data class Failure(val error: ApiError) : ApiResult<Nothing>
}

/**
 * A failed call. [code] is the server error code (`E_*`) when the server answered, or one of
 * the client-side codes in [ErrorCodes] for timeouts, connectivity and unreadable responses.
 */
data class ApiError(
    val code: String,
    val message: String,
    val httpStatus: Int? = null,
    val detail: String? = null,
    val field: String? = null,
    val data: JsonElement? = null
) {
    val isNetwork: Boolean get() = code == ErrorCodes.NETWORK || code == ErrorCodes.TIMEOUT

    /** Text for the user: a friendly message for known codes, otherwise the server's own wording. */
    fun userMessage(): String {
        ErrorCodes.friendly(code)?.let { return it }
        val extra = detail?.takeIf { it.isNotBlank() && !it.equals(message, ignoreCase = true) }
        return when {
            code == ErrorCodes.VALIDATION && extra != null ->
                if (field != null) "${field.replace('_', ' ').replaceFirstChar { it.uppercase() }}: $extra" else extra
            extra != null && ErrorCodes.showsDetail(code) -> "$message. $extra"
            else -> message
        }
    }

    /** Reads a value from the error's `data` object, e.g. `distance_m` or `check_out_allowed_from`. */
    fun dataString(key: String): String? = runCatching {
        val obj = data?.takeIf { it.isJsonObject }?.asJsonObject ?: return null
        val el = obj.get(key) ?: return null
        if (el.isJsonNull) null else el.asString
    }.getOrNull()

    /** Reads a nested value, e.g. `dataPath("window", "closes_at")`. */
    fun dataPath(vararg keys: String): String? = runCatching {
        var el: JsonElement = data ?: return null
        for (k in keys) {
            if (!el.isJsonObject) return null
            el = el.asJsonObject.get(k) ?: return null
        }
        if (el.isJsonNull || !el.isJsonPrimitive) null else el.asString
    }.getOrNull()
}

/** The data of a successful call, or null for a failure (or an empty `data` object). */
fun <T> ApiResult<T>.dataOrNull(): T? = when (this) {
    is ApiResult.Success -> data
    is ApiResult.Failure -> null
}

private val errorGson = Gson()

/**
 * Executes a Retrofit call and converts transport errors, HTTP errors and envelope failures
 * into [ApiResult]. Never throws except for coroutine cancellation.
 */
suspend fun <T> safeApiCall(call: suspend () -> Response<BaseApiResponse<T>>): ApiResult<T> = try {
    val response = call()
    val body = response.body()
    if (response.isSuccessful && body != null) {
        if (body.success == false) {
            ApiResult.Failure(errorFrom(body.message, body.errors, null, response.code()))
        } else {
            ApiResult.Success(body.data, body.message)
        }
    } else {
        val raw = runCatching { response.errorBody()?.string() }.getOrNull()
        val envelope = raw?.let { runCatching { errorGson.fromJson<ErrorEnvelope>(it, ErrorEnvelopeType) }.getOrNull() }
        if (envelope != null && (envelope.errors != null || envelope.message != null)) {
            ApiResult.Failure(errorFrom(envelope.message, envelope.errors, envelope.data, response.code()))
        } else {
            ApiResult.Failure(httpOnlyError(response.code()))
        }
    }
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: SocketTimeoutException) {
    ApiResult.Failure(ApiError(ErrorCodes.TIMEOUT, "The server took too long to respond. Please try again."))
} catch (_: UnknownHostException) {
    ApiResult.Failure(ApiError(ErrorCodes.NETWORK, "No internet connection. Check your connection and try again."))
} catch (_: IOException) {
    ApiResult.Failure(ApiError(ErrorCodes.NETWORK, "Unable to reach the server. Check your connection and try again."))
} catch (_: JsonParseException) {
    ApiResult.Failure(ApiError(ErrorCodes.BAD_RESPONSE, "The server sent an unexpected response. Please try again later."))
} catch (_: IllegalStateException) {
    ApiResult.Failure(ApiError(ErrorCodes.BAD_RESPONSE, "The server sent an unexpected response. Please try again later."))
} catch (_: ClassCastException) {
    // Defensive: a response shape that does not match the model must never crash the app.
    ApiResult.Failure(ApiError(ErrorCodes.BAD_RESPONSE, "The server sent an unexpected response. Please try again later."))
}

private fun errorFrom(message: String?, errors: List<ApiErrorItem>?, data: JsonElement?, status: Int): ApiError {
    val first = errors?.firstOrNull()
    val code = first?.code?.takeIf { it.isNotBlank() } ?: httpOnlyError(status).code
    return ApiError(
        code = code,
        message = message?.takeIf { it.isNotBlank() } ?: httpOnlyError(status).message,
        httpStatus = status,
        detail = first?.detail,
        field = first?.field,
        data = data?.takeIf { !it.isJsonNull }
    )
}

private fun httpOnlyError(status: Int): ApiError = when (status) {
    401 -> ApiError(ErrorCodes.UNAUTHENTICATED, "Your session has expired. Please log in again.", status)
    403 -> ApiError(ErrorCodes.FORBIDDEN, "You are not permitted to perform this action.", status)
    404 -> ApiError(ErrorCodes.NOT_FOUND, "The requested item was not found.", status)
    426 -> ApiError(ErrorCodes.FORCE_UPDATE, "Please update the application.", status)
    429 -> ApiError(ErrorCodes.RATE_LIMITED, "Too many requests. Please wait a moment and try again.", status)
    in 500..599 -> ApiError(ErrorCodes.SERVER, "The server is unavailable right now. Please try again later.", status)
    else -> ApiError(ErrorCodes.BAD_RESPONSE, "Request failed ($status). Please try again.", status)
}
