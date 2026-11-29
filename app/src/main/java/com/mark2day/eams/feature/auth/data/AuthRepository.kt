package com.mark2day.eams.feature.auth.data

import com.mark2day.eams.BuildConfig
import com.mark2day.eams.core.device.DeviceInfo
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.ApiService
import com.mark2day.eams.core.network.safeApiCall
import com.mark2day.eams.core.preferences.PreferenceManager
import com.mark2day.eams.feature.auth.model.AppConfig
import com.mark2day.eams.feature.auth.model.ChangePasswordRequest
import com.mark2day.eams.feature.auth.model.ChangePasswordResponse
import com.mark2day.eams.feature.auth.model.PasswordLoginRequest
import com.mark2day.eams.feature.auth.model.DeviceStatusResponse
import com.mark2day.eams.feature.auth.model.RequestOtpRequest
import com.mark2day.eams.feature.auth.model.RequestOtpResponse
import com.mark2day.eams.feature.auth.model.ResendOtpRequest
import com.mark2day.eams.feature.auth.model.SecondDeviceRequest
import com.mark2day.eams.feature.auth.model.SecondDeviceResponse
import com.mark2day.eams.feature.auth.model.SessionResponse
import com.mark2day.eams.feature.auth.model.VerifyOtpRequest
import com.mark2day.eams.feature.auth.model.VerifyOtpResponse
import com.mark2day.eams.feature.auth.model.VersionCheckResponse
import javax.inject.Inject
import javax.inject.Singleton

/** Login, session and device-binding calls. Tokens are persisted only after a successful verify. */
@Singleton
class AuthRepository @Inject constructor(
    private val api: ApiService,
    private val preferences: PreferenceManager,
    private val deviceInfo: DeviceInfo
) {
    val deviceUuid: String get() = preferences.getDeviceUuid()

    suspend fun appConfig(): ApiResult<AppConfig> = safeApiCall { api.appConfig() }

    suspend fun versionCheck(): ApiResult<VersionCheckResponse> =
        safeApiCall { api.versionCheck(BuildConfig.VERSION_NAME) }

    suspend fun requestOtp(mobile: String): ApiResult<RequestOtpResponse> = safeApiCall {
        api.requestOtp(RequestOtpRequest(mobile, deviceUuid, BuildConfig.VERSION_NAME))
    }

    suspend fun resendOtp(otpRef: String): ApiResult<RequestOtpResponse> =
        safeApiCall { api.resendOtp(ResendOtpRequest(otpRef)) }

    suspend fun verifyOtp(otpRef: String, otp: String): ApiResult<VerifyOtpResponse> {
        val result = safeApiCall {
            api.verifyOtp(
                VerifyOtpRequest(
                    otpRef = otpRef,
                    otp = otp,
                    deviceUuid = deviceUuid,
                    deviceName = deviceInfo.deviceName,
                    model = deviceInfo.model,
                    manufacturer = deviceInfo.manufacturer,
                    osVersion = deviceInfo.osVersion,
                    appVersion = deviceInfo.appVersion,
                    isRooted = deviceInfo.isRooted,
                    isEmulator = deviceInfo.isEmulator
                )
            )
        }
        persistLogin(result, "OTP")
        return result
    }

    /**
     * v1.2.0 — mobile + password sign-in (alternative to OTP). The server applies the same
     * eligibility and device-binding rules; the password is sent once over HTTPS and never stored.
     */
    suspend fun loginWithPassword(mobile: String, password: String): ApiResult<VerifyOtpResponse> {
        val result = safeApiCall {
            api.loginPassword(
                PasswordLoginRequest(
                    mobile = mobile,
                    password = password,
                    deviceUuid = deviceUuid,
                    deviceName = deviceInfo.deviceName,
                    model = deviceInfo.model,
                    manufacturer = deviceInfo.manufacturer,
                    osVersion = deviceInfo.osVersion,
                    appVersion = deviceInfo.appVersion,
                    isRooted = deviceInfo.isRooted,
                    isEmulator = deviceInfo.isEmulator
                )
            )
        }
        persistLogin(result, "PASSWORD")
        return result
    }

    /** v1.2.0 — change own password (current is null when setting a first password after OTP). */
    suspend fun changePassword(current: String?, new: String, confirm: String): ApiResult<ChangePasswordResponse> {
        val result = safeApiCall { api.changePassword(ChangePasswordRequest(current, new, confirm)) }
        if (result is ApiResult.Success) preferences.setMustChangePassword(false)
        return result
    }

    fun mustChangePassword(): Boolean = preferences.mustChangePassword()

    fun loginMethod(): String? = preferences.getLoginMethod()

    /** Tokens are persisted only after a successful sign-in, whichever method was used. */
    private fun persistLogin(result: ApiResult<VerifyOtpResponse>, method: String) {
        if (result !is ApiResult.Success) return
        val data = result.data
        val token = data?.token
        if (token.isNullOrBlank()) return
        preferences.saveSession(token, data.refreshToken, data.scope)
        preferences.saveProfileSummary(data.profile?.fullName, data.profile?.companyName)
        preferences.setOtpVerified(true)
        preferences.setLoginMethod(data.loginMethod ?: method)
        preferences.setMustChangePassword(data.mustChangePassword == true)
    }

    suspend fun session(): ApiResult<SessionResponse> = safeApiCall { api.session() }

    suspend fun deviceStatus(): ApiResult<DeviceStatusResponse> = safeApiCall { api.deviceStatus(deviceUuid) }

    suspend fun requestDeviceAccess(reason: String): ApiResult<SecondDeviceResponse> = safeApiCall {
        api.requestDeviceAccess(
            SecondDeviceRequest(
                deviceUuid = deviceUuid,
                reason = reason,
                deviceName = deviceInfo.deviceName,
                model = deviceInfo.model,
                manufacturer = deviceInfo.manufacturer,
                osVersion = deviceInfo.osVersion,
                appVersion = deviceInfo.appVersion
            )
        )
    }

    /** Revokes the token on the server (best effort) and always clears the local session. */
    suspend fun logout() {
        if (preferences.hasSession()) {
            safeApiCall { api.logout() }
        }
        preferences.logout()
    }

    fun hasSession(): Boolean = preferences.hasSession()

    fun scope(): String? = preferences.getScope()
}
