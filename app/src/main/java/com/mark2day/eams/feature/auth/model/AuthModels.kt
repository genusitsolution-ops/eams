package com.mark2day.eams.feature.auth.model

import com.google.gson.annotations.SerializedName

// ---------------------------------------------------------------- requests

data class RequestOtpRequest(
    @SerializedName("mobile") val mobile: String,
    @SerializedName("device_uuid") val deviceUuid: String,
    @SerializedName("app_version") val appVersion: String
)

data class ResendOtpRequest(
    @SerializedName("otp_ref") val otpRef: String
)

/** Device metadata is sent with login so the server can bind (or flag) this device. */
data class VerifyOtpRequest(
    @SerializedName("otp_ref") val otpRef: String,
    @SerializedName("otp") val otp: String,
    @SerializedName("device_uuid") val deviceUuid: String,
    @SerializedName("device_name") val deviceName: String?,
    @SerializedName("model") val model: String?,
    @SerializedName("manufacturer") val manufacturer: String?,
    @SerializedName("os_version") val osVersion: String?,
    @SerializedName("app_version") val appVersion: String?,
    @SerializedName("is_rooted") val isRooted: Boolean,
    @SerializedName("is_emulator") val isEmulator: Boolean
)

/** v1.2.0 — `POST /auth/login-password`. Same device metadata as OTP verification. */
data class PasswordLoginRequest(
    @SerializedName("mobile") val mobile: String,
    @SerializedName("password") val password: String,
    @SerializedName("device_uuid") val deviceUuid: String,
    @SerializedName("device_name") val deviceName: String?,
    @SerializedName("model") val model: String?,
    @SerializedName("manufacturer") val manufacturer: String?,
    @SerializedName("os_version") val osVersion: String?,
    @SerializedName("app_version") val appVersion: String?,
    @SerializedName("is_rooted") val isRooted: Boolean,
    @SerializedName("is_emulator") val isEmulator: Boolean
)

/** v1.2.0 — `POST /auth/change-password`. `current_password` is omitted when setting a first password after OTP. */
data class ChangePasswordRequest(
    @SerializedName("current_password") val currentPassword: String?,
    @SerializedName("new_password") val newPassword: String,
    @SerializedName("confirm_password") val confirmPassword: String
)

data class ChangePasswordResponse(
    @SerializedName("password_changed") val passwordChanged: Boolean? = null,
    @SerializedName("other_sessions_ended") val otherSessionsEnded: Int? = null
)

data class SecondDeviceRequest(
    @SerializedName("device_uuid") val deviceUuid: String,
    @SerializedName("reason") val reason: String,
    @SerializedName("device_name") val deviceName: String?,
    @SerializedName("model") val model: String?,
    @SerializedName("manufacturer") val manufacturer: String?,
    @SerializedName("os_version") val osVersion: String?,
    @SerializedName("app_version") val appVersion: String?
)

// ---------------------------------------------------------------- responses

data class RequestOtpResponse(
    @SerializedName("otp_ref") val otpRef: String? = null,
    @SerializedName("expires_in") val expiresIn: Int? = null,
    @SerializedName("resend_after") val resendAfter: Int? = null,
    /** True only while the server's temporary test-OTP mode is on for this number. */
    @SerializedName("test_mode") val testMode: Boolean? = null
)

data class VerifyOtpResponse(
    @SerializedName("token") val token: String? = null,
    @SerializedName("refresh_token") val refreshToken: String? = null,
    @SerializedName("token_type") val tokenType: String? = null,
    @SerializedName("expires_in") val expiresIn: Int? = null,
    /** `FULL` or `DEVICE_PENDING`. */
    @SerializedName("scope") val scope: String? = null,
    /** `APPROVED`, `PENDING` or `SECOND_DEVICE_PENDING`. */
    @SerializedName("device_status") val deviceStatus: String? = null,
    /** v1.2.0: `OTP` or `PASSWORD`. */
    @SerializedName("login_method") val loginMethod: String? = null,
    /** v1.2.0: true after signing in with a temporary password set by HR / the administrator. */
    @SerializedName("must_change_password") val mustChangePassword: Boolean? = null,
    @SerializedName("profile") val profile: LoginProfile? = null
)

data class LoginProfile(
    @SerializedName("employee_id") val employeeId: Long? = null,
    @SerializedName("employee_code") val employeeCode: String? = null,
    @SerializedName("full_name") val fullName: String? = null,
    @SerializedName("company_id") val companyId: Long? = null,
    @SerializedName("company_name") val companyName: String? = null,
    @SerializedName("timezone") val timezone: String? = null,
    @SerializedName("face_enrolled") val faceEnrolled: Boolean? = null
)

data class SessionResponse(
    @SerializedName("valid") val valid: Boolean? = null,
    @SerializedName("scope") val scope: String? = null,
    @SerializedName("employee_id") val employeeId: Long? = null,
    /** Raw device status from the devices table, e.g. `APPROVED`, `PENDING`, `PENDING_SECOND`. */
    @SerializedName("device_status") val deviceStatus: String? = null,
    @SerializedName("face_enrolled") val faceEnrolled: Boolean? = null,
    @SerializedName("server_time") val serverTime: String? = null
)

data class AppConfig(
    @SerializedName("app_version") val appVersion: String? = null,
    @SerializedName("min_android_version") val minAndroidVersion: String? = null,
    @SerializedName("server_time") val serverTime: String? = null,
    @SerializedName("timezone") val timezone: String? = null,
    @SerializedName("otp") val otp: OtpConfig? = null,
    @SerializedName("verification") val verification: VerificationConfig? = null,
    @SerializedName("providers") val providers: ProvidersConfig? = null,
    /**
     * Super-Admin-managed branding. Added in v1.3.0 — the server has returned this object since
     * the branding feature shipped, but no build before v1.3.0 declared the field, so Gson
     * silently discarded it and an uploaded app logo had no effect on any device.
     */
    @SerializedName("branding") val branding: BrandingConfig? = null
)

/**
 * Branding URLs from `GET /app/config`. These are absolute (built from the server's APP_URL),
 * so they can be fetched directly.
 *
 * `appLogoUrl` is the IN-APP logo only. The launcher icon is compiled into the APK and cannot
 * be changed from the server at any version.
 */
data class BrandingConfig(
    @SerializedName("app_logo_url") val appLogoUrl: String? = null,
    @SerializedName("web_logo_url") val webLogoUrl: String? = null,
    @SerializedName("is_custom") val isCustom: Boolean? = null
)

data class OtpConfig(
    @SerializedName("length") val length: Int? = null,
    @SerializedName("ttl_seconds") val ttlSeconds: Int? = null,
    @SerializedName("resend_after_seconds") val resendAfterSeconds: Int? = null,
    @SerializedName("max_attempts") val maxAttempts: Int? = null
)

data class VerificationConfig(
    @SerializedName("max_age_seconds") val maxAgeSeconds: Int? = null,
    @SerializedName("liveness_action_count") val livenessActionCount: Int? = null
)

data class ProvidersConfig(
    @SerializedName("face_available") val faceAvailable: Boolean? = null,
    @SerializedName("sms_available") val smsAvailable: Boolean? = null
)

data class VersionCheckResponse(
    @SerializedName("up_to_date") val upToDate: Boolean? = null,
    @SerializedName("min_version") val minVersion: String? = null
)

data class DeviceStatusResponse(
    @SerializedName("device_uuid") val deviceUuid: String? = null,
    @SerializedName("device_name") val deviceName: String? = null,
    /** `APPROVED`, `PENDING`, `PENDING_SECOND`, `REJECTED`, `BLOCKED` or `DEACTIVATED`. */
    @SerializedName("status") val status: String? = null,
    @SerializedName("is_primary") val isPrimary: Boolean? = null,
    @SerializedName("bound_at") val boundAt: String? = null,
    @SerializedName("approved_at") val approvedAt: String? = null,
    @SerializedName("rejection_reason") val rejectionReason: String? = null,
    @SerializedName("latest_request") val latestRequest: DeviceRequestInfo? = null
)

data class DeviceRequestInfo(
    @SerializedName("request_type") val requestType: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("requested_at") val requestedAt: String? = null,
    @SerializedName("decided_at") val decidedAt: String? = null,
    @SerializedName("remarks") val remarks: String? = null
)

data class SecondDeviceResponse(
    @SerializedName("status") val status: String? = null,
    @SerializedName("request_id") val requestId: Long? = null,
    @SerializedName("message") val message: String? = null
)
