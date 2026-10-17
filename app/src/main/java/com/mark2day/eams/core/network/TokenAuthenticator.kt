package com.mark2day.eams.core.network

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName
import com.mark2day.eams.core.constants.ApiConstants
import com.mark2day.eams.core.preferences.PreferenceManager
import com.mark2day.eams.core.session.SessionEvent
import com.mark2day.eams.core.session.SessionEvents
import okhttp3.Authenticator
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.Route
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * On HTTP 401 from an authenticated call, rotates the token once with
 * `POST /auth/refresh-token` and retries. If the refresh token is rejected the session is
 * cleared and [SessionEvent.Expired] is emitted. A network failure during refresh does not
 * log the user out; the original 401 is returned and the screen shows a retry.
 */
@Singleton
class TokenAuthenticator @Inject constructor(
    private val preferences: PreferenceManager,
    private val sessionEvents: SessionEvents
) : Authenticator {

    private val gson = Gson()
    private val plainClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    override fun authenticate(route: Route?, response: Response): Request? {
        val path = response.request.url.encodedPath
        if (ApiConstants.PUBLIC_PATHS.any { path.endsWith(it) }) return null
        if (responseCount(response) >= 2) return null

        val sentToken = response.request.header("Authorization")?.removePrefix("Bearer ")?.trim()

        synchronized(this) {
            val current = preferences.getToken() ?: return null
            // Another request already refreshed while this one was in flight.
            if (sentToken != null && sentToken != current) {
                return response.request.newBuilder().header("Authorization", "Bearer $current").build()
            }
            val refresh = preferences.getRefreshToken()
            if (refresh.isNullOrBlank()) {
                expire()
                return null
            }
            return when (val outcome = refresh(refresh)) {
                is RefreshOutcome.Rotated -> {
                    preferences.saveSession(outcome.token, outcome.refreshToken ?: refresh, outcome.scope ?: preferences.getScope())
                    response.request.newBuilder().header("Authorization", "Bearer ${outcome.token}").build()
                }
                RefreshOutcome.Rejected -> {
                    expire()
                    null
                }
                RefreshOutcome.Unreachable -> null
            }
        }
    }

    private fun expire() {
        preferences.logout()
        sessionEvents.emit(SessionEvent.Expired)
    }

    private fun refresh(refreshToken: String): RefreshOutcome {
        val body = JsonObject().apply { addProperty("refresh_token", refreshToken) }
        val request = Request.Builder()
            .url(ApiConstants.BASE_URL + ApiConstants.REFRESH_TOKEN)
            .header("Accept", "application/json")
            .post(gson.toJson(body).toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()
        return try {
            plainClient.newCall(request).execute().use { resp ->
                val text = resp.body?.string()
                if (!resp.isSuccessful) {
                    return if (resp.code in 400..499) RefreshOutcome.Rejected else RefreshOutcome.Unreachable
                }
                val parsed = runCatching {
                    gson.fromJson(text, RefreshEnvelope::class.java)?.data
                }.getOrNull()
                val token = parsed?.token
                if (token.isNullOrBlank()) RefreshOutcome.Rejected
                else RefreshOutcome.Rotated(token, parsed?.refreshToken, parsed?.scope)
            }
        } catch (_: IOException) {
            RefreshOutcome.Unreachable
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }

    private sealed interface RefreshOutcome {
        data class Rotated(val token: String, val refreshToken: String?, val scope: String?) : RefreshOutcome
        data object Rejected : RefreshOutcome
        data object Unreachable : RefreshOutcome
    }

    private data class RefreshEnvelope(@SerializedName("data") val data: RefreshData? = null)

    private data class RefreshData(
        @SerializedName("token") val token: String? = null,
        @SerializedName("refresh_token") val refreshToken: String? = null,
        @SerializedName("scope") val scope: String? = null
    )
}
