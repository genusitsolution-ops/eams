package com.mark2day.eams.core.network

import com.google.gson.Gson
import com.mark2day.eams.core.constants.ApiConstants
import com.mark2day.eams.core.preferences.PreferenceManager
import com.mark2day.eams.core.session.SessionEvent
import com.mark2day.eams.core.session.SessionEvents
import okhttp3.Interceptor
import okhttp3.Response
import java.util.Locale
import javax.inject.Inject

/**
 * Adds the bearer token and locale to every request, and turns app-wide refusals
 * (device not approved, forced update) into [SessionEvent]s so any screen can react.
 */
class AuthInterceptor @Inject constructor(
    private val preferences: PreferenceManager,
    private val sessionEvents: SessionEvents
) : Interceptor {
    private val gson = Gson()

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val builder = request.newBuilder()
            .header("Accept", "application/json")
            .header("Accept-Language", acceptLanguage())
        val token = preferences.getToken()
        if (!token.isNullOrBlank() && request.header("Authorization") == null && !isPublic(request.url.encodedPath)) {
            builder.header("Authorization", "Bearer $token")
        }
        val response = chain.proceed(builder.build())

        if (response.code == 403 || response.code == 426) {
            val code = runCatching {
                gson.fromJson<ErrorEnvelope>(response.peekBody(MAX_PEEK).string(), ErrorEnvelopeType)
                    ?.errors?.firstOrNull()?.code
            }.getOrNull()
            when {
                response.code == 426 || code == ErrorCodes.FORCE_UPDATE -> {
                    val min = runCatching {
                        gson.fromJson<ErrorEnvelope>(response.peekBody(MAX_PEEK).string(), ErrorEnvelopeType)
                            ?.data?.asJsonObject?.get("min_version")?.asString
                    }.getOrNull()
                    sessionEvents.emit(SessionEvent.ForceUpdate(min))
                }
                // Login itself reports device problems in its own response; only react to
                // refusals of authenticated calls.
                (code == ErrorCodes.DEVICE_NOT_APPROVED || code == ErrorCodes.SECOND_DEVICE_PENDING) &&
                    !isPublic(request.url.encodedPath) -> sessionEvents.emit(SessionEvent.DeviceNotApproved)
                code == ErrorCodes.PASSWORD_CHANGE_REQUIRED -> {
                    preferences.setMustChangePassword(true)
                    sessionEvents.emit(SessionEvent.PasswordChangeRequired)
                }
            }
        }
        return response
    }

    /** Marathi is first-class on the server (notices); everything else falls back to English. */
    private fun acceptLanguage(): String =
        if (Locale.getDefault().language == "mr") "mr,en;q=0.8" else "en,mr;q=0.5"

    private fun isPublic(path: String): Boolean = ApiConstants.PUBLIC_PATHS.any { path.endsWith(it) }

    private companion object {
        const val MAX_PEEK = 64L * 1024
    }
}
