package com.mark2day.eams.core.preferences

import android.content.Context
import androidx.core.content.edit
import com.mark2day.eams.core.security.TokenCipher
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Local session state. Tokens are encrypted with a Keystore key ([TokenCipher]); everything
 * else stored here is non-secret display data that the server re-sends on every launch.
 */
@Singleton
class PreferenceManager @Inject constructor(
    @ApplicationContext context: Context
) {
    private val preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    @Volatile private var cachedToken: String? = null
    @Volatile private var cachedRefresh: String? = null

    /** Stable per-installation identifier sent as `device_uuid` for device binding. */
    @Synchronized
    fun getDeviceUuid(): String = preferences.getString(KEY_DEVICE_UUID, null)
        ?: UUID.randomUUID().toString().also { uuid ->
            preferences.edit { putString(KEY_DEVICE_UUID, uuid) }
        }

    fun getToken(): String? {
        cachedToken?.let { return it }
        val stored = preferences.getString(KEY_TOKEN, null) ?: return null
        return TokenCipher.decrypt(stored).also { cachedToken = it }
    }

    fun getRefreshToken(): String? {
        cachedRefresh?.let { return it }
        val stored = preferences.getString(KEY_REFRESH, null) ?: return null
        return TokenCipher.decrypt(stored).also { cachedRefresh = it }
    }

    /** Scope of the current token: `FULL` or `DEVICE_PENDING`. */
    fun getScope(): String? = preferences.getString(KEY_SCOPE, null)

    fun hasSession(): Boolean = !getToken().isNullOrBlank()

    @Synchronized
    fun saveSession(token: String, refreshToken: String?, scope: String?) {
        cachedToken = token
        cachedRefresh = refreshToken
        preferences.edit {
            putString(KEY_TOKEN, TokenCipher.encrypt(token))
            if (refreshToken.isNullOrBlank()) remove(KEY_REFRESH)
            else putString(KEY_REFRESH, TokenCipher.encrypt(refreshToken))
            if (scope == null) remove(KEY_SCOPE) else putString(KEY_SCOPE, scope)
        }
    }

    fun isOtpVerified(): Boolean = preferences.getBoolean(KEY_OTP_VERIFIED, false)

    fun setOtpVerified(verified: Boolean) {
        preferences.edit { putBoolean(KEY_OTP_VERIFIED, verified) }
    }

    fun getEmployeeName(): String? = preferences.getString(KEY_EMPLOYEE_NAME, null)

    fun saveProfileSummary(fullName: String?, companyName: String?) {
        preferences.edit {
            putString(KEY_EMPLOYEE_NAME, fullName)
            putString(KEY_COMPANY_NAME, companyName)
        }
    }

    fun getCompanyName(): String? = preferences.getString(KEY_COMPANY_NAME, null)

    /** v1.2.0: set after a temporary-password sign-in, cleared once the employee sets their own. */
    fun mustChangePassword(): Boolean = preferences.getBoolean(KEY_MUST_CHANGE_PASSWORD, false)

    fun setMustChangePassword(value: Boolean) {
        preferences.edit { putBoolean(KEY_MUST_CHANGE_PASSWORD, value) }
    }

    /** v1.2.0: `OTP` or `PASSWORD` — how the current session was opened. */
    fun getLoginMethod(): String? = preferences.getString(KEY_LOGIN_METHOD, null)

    fun setLoginMethod(method: String?) {
        preferences.edit { if (method == null) remove(KEY_LOGIN_METHOD) else putString(KEY_LOGIN_METHOD, method) }
    }

    /** Clears the session. The device UUID is kept: it identifies this installation for binding. */
    @Synchronized
    fun logout() {
        cachedToken = null
        cachedRefresh = null
        preferences.edit {
            remove(KEY_TOKEN)
            remove(KEY_REFRESH)
            remove(KEY_SCOPE)
            remove(KEY_EMPLOYEE_NAME)
            remove(KEY_COMPANY_NAME)
            remove(KEY_MUST_CHANGE_PASSWORD)
            remove(KEY_LOGIN_METHOD)
            putBoolean(KEY_OTP_VERIFIED, false)
        }
    }

    private companion object {
        const val PREF_NAME = "eams_preferences"
        const val KEY_DEVICE_UUID = "device_uuid"
        const val KEY_TOKEN = "auth_token_enc"
        const val KEY_REFRESH = "refresh_token_enc"
        const val KEY_SCOPE = "token_scope"
        const val KEY_OTP_VERIFIED = "otp_verified"
        const val KEY_EMPLOYEE_NAME = "employee_name"
        const val KEY_COMPANY_NAME = "company_name"
        const val KEY_MUST_CHANGE_PASSWORD = "must_change_password"
        const val KEY_LOGIN_METHOD = "login_method"
    }
}
