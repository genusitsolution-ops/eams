package com.mark2day.eams.core.constants

import com.mark2day.eams.BuildConfig

/** Endpoint paths of the hosted EAMS REST API v1, relative to [BASE_URL]. */
object ApiConstants {
    /** Always ends with "/" so Retrofit resolves relative paths under `/api/v1/`. */
    val BASE_URL: String = BuildConfig.API_BASE_URL.let { if (it.endsWith("/")) it else "$it/" }

    // App
    const val APP_CONFIG = "app/config"
    const val APP_VERSION_CHECK = "app/version-check"

    // Auth
    const val REQUEST_OTP = "auth/request-otp"
    const val RESEND_OTP = "auth/resend-otp"
    const val VERIFY_OTP = "auth/verify-otp"
    const val REFRESH_TOKEN = "auth/refresh-token"
    const val SESSION = "auth/session"
    const val LOGOUT = "auth/logout"
    // v1.2.0 (API 1.3.0): password sign-in as an alternative to OTP
    const val LOGIN_PASSWORD = "auth/login-password"
    const val CHANGE_PASSWORD = "auth/change-password"

    // Profile & device
    const val PROFILE_ME = "profile/me"
    /** The signed-in employee's own photo (image/jpeg); 404 when none. */
    const val PROFILE_PHOTO = "profile/photo"
    const val DEVICE_STATUS = "device/status"
    const val DEVICE_SECOND_REQUEST = "device/second-request"

    // Face & liveness
    const val FACE_ENROLL = "face/enroll"
    const val FACE_ENROLL_STATUS = "face/enroll-status"
    const val LIVENESS_CHALLENGE = "face/liveness/challenge"
    const val LIVENESS_VERIFY = "face/liveness"
    const val FACE_VERIFY = "face/verify"

    // Location
    const val LOCATION_VERIFY = "location/verify"
    const val APPROVED_LOCATIONS = "location/approved-locations"
    // Periodic collection (CR v2 endpoints, present in the backend's routes.php)
    const val LOCATION_PING = "location/ping"
    const val TRACKING_CONFIG = "location/tracking-config"
    const val TRACKING_STATUS = "location/tracking-status"

    // Attendance & breaks
    const val CHECK_IN = "attendance/check-in"
    const val CHECK_OUT = "attendance/check-out"
    const val QR_SCAN = "attendance/qr-scan"
    const val ATTENDANCE_TODAY = "attendance/today"
    const val ATTENDANCE_STATUS = "attendance/status"
    const val ATTENDANCE_HISTORY = "attendance/history"
    const val BREAK_START = "break/start"
    const val BREAK_END = "break/end"

    // Leave
    const val LEAVE_TYPES = "leave/types"
    const val LEAVE_BALANCE = "leave/balance"
    const val LEAVE_APPLY = "leave/apply"
    const val LEAVE_HISTORY = "leave/history"
    const val LEAVE_CANCEL = "leave/{id}/cancel"

    // Notices & notifications
    const val NOTICES = "notices"
    const val NOTICE_DETAIL = "notices/{id}"
    const val NOTICE_READ = "notices/{id}/read"
    const val NOTIFICATIONS = "notifications"
    const val NOTIFICATIONS_UNREAD = "notifications/unread-count"
    const val NOTIFICATIONS_READ_ALL = "notifications/read-all"
    const val NOTIFICATION_READ = "notifications/{id}/read"

    /** Endpoints called without a bearer token; a 401 from them is never a session expiry. */
    val PUBLIC_PATHS = listOf(
        REQUEST_OTP, RESEND_OTP, VERIFY_OTP, LOGIN_PASSWORD, REFRESH_TOKEN, APP_CONFIG, APP_VERSION_CHECK
    )

    const val PAGE_SIZE = 20
}
