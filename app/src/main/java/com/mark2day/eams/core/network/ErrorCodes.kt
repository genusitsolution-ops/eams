package com.mark2day.eams.core.network

/**
 * Error codes from the approved EAMS error catalogue (`errors[0].code`), plus client-side codes
 * for failures that never reached the server. The app branches on these codes only.
 */
object ErrorCodes {
    // Client-side
    const val NETWORK = "C_NETWORK"
    const val TIMEOUT = "C_TIMEOUT"
    const val BAD_RESPONSE = "C_BAD_RESPONSE"
    const val LOCATION_UNAVAILABLE = "C_LOCATION_UNAVAILABLE"

    // Server
    const val VALIDATION = "E_VALIDATION"
    const val UNAUTHENTICATED = "E_UNAUTHENTICATED"
    const val FORBIDDEN = "E_FORBIDDEN"
    const val NOT_FOUND = "E_NOT_FOUND"
    const val USER_NOT_FOUND = "E_USER_NOT_FOUND"
    const val COMPANY_INACTIVE = "E_COMPANY_INACTIVE"
    const val EMPLOYEE_NOT_APPROVED = "E_EMPLOYEE_NOT_APPROVED"
    const val ACCOUNT_SUSPENDED = "E_ACCOUNT_SUSPENDED"
    const val OTP_INVALID = "E_OTP_INVALID"
    const val OTP_EXPIRED = "E_OTP_EXPIRED"
    const val OTP_ATTEMPTS_EXCEEDED = "E_OTP_ATTEMPTS_EXCEEDED"
    const val OTP_RESEND_COOLDOWN = "E_OTP_RESEND_COOLDOWN"
    const val SMS_PROVIDER_UNAVAILABLE = "E_SMS_PROVIDER_UNAVAILABLE"
    const val DEVICE_NOT_APPROVED = "E_DEVICE_NOT_APPROVED"
    const val DEVICE_REJECTED = "E_DEVICE_REJECTED"
    const val SECOND_DEVICE_PENDING = "E_SECOND_DEVICE_PENDING"
    const val DEVICE_NOT_FOUND = "E_DEVICE_NOT_FOUND"
    const val FACE_NOT_ENROLLED = "E_FACE_NOT_ENROLLED"
    const val FACE_MISMATCH = "E_FACE_MISMATCH"
    const val LIVENESS_FAILED = "E_LIVENESS_FAILED"
    const val FACE_PROVIDER_UNAVAILABLE = "E_FACE_PROVIDER_UNAVAILABLE"
    const val FACE_MODE_DISABLED = "E_FACE_MODE_DISABLED"
    const val MOCK_LOCATION = "E_MOCK_LOCATION"
    const val LOW_GPS_ACCURACY = "E_LOW_GPS_ACCURACY"
    const val OUTSIDE_GEOFENCE = "E_OUTSIDE_GEOFENCE"
    const val ALREADY_CHECKED_IN = "E_ALREADY_CHECKED_IN"
    const val NOT_CHECKED_IN = "E_NOT_CHECKED_IN"
    const val ALREADY_CHECKED_OUT = "E_ALREADY_CHECKED_OUT"
    const val VERIFICATION_EXPIRED = "E_VERIFICATION_EXPIRED"
    const val VERIFICATION_CONSUMED = "E_VERIFICATION_CONSUMED"
    const val BREAK_ALREADY_OPEN = "E_BREAK_ALREADY_OPEN"
    const val BREAK_NOT_OPEN = "E_BREAK_NOT_OPEN"
    const val ON_APPROVED_LEAVE = "E_ON_APPROVED_LEAVE"
    const val LEAVE_OVERLAP = "E_LEAVE_OVERLAP"
    const val LEAVE_INSUFFICIENT_BALANCE = "E_LEAVE_INSUFFICIENT_BALANCE"
    const val LEAVE_NOT_CANCELLABLE = "E_LEAVE_NOT_CANCELLABLE"
    const val RATE_LIMITED = "E_RATE_LIMITED"
    const val FORCE_UPDATE = "E_FORCE_UPDATE"
    const val UPLOAD_INVALID = "E_UPLOAD_INVALID"
    const val UPLOAD_TOO_LARGE = "E_UPLOAD_TOO_LARGE"
    const val SERVER = "E_SERVER_ERROR"
    const val QR_DISABLED = "E_QR_DISABLED"
    const val QR_INVALID = "E_QR_INVALID"
    const val QR_EXPIRED = "E_QR_EXPIRED"
    const val QR_REPLAYED = "E_QR_REPLAYED"
    const val QR_WRONG_COMPANY = "E_QR_WRONG_COMPANY"
    const val QR_STATION_INACTIVE = "E_QR_STATION_INACTIVE"
    const val QR_TOO_SOON = "E_QR_TOO_SOON"
    const val QR_WRONG_OFFICE = "E_QR_WRONG_OFFICE"   // backend v5
    // v4 shift validation (HTTP 409; `data` carries shift_state, reason, work_date, shift, window)
    const val SHIFT_NOT_STARTED = "E_SHIFT_NOT_STARTED"
    const val SHIFT_ENDED = "E_SHIFT_ENDED"
    const val NON_WORKING_DAY = "E_NON_WORKING_DAY"
    const val CHECKOUT_CLOSED = "E_CHECKOUT_CLOSED"
    // v1.2.0 password sign-in (API 1.3.0)
    const val INVALID_CREDENTIALS = "E_INVALID_CREDENTIALS"
    const val LOGIN_LOCKED = "E_LOGIN_LOCKED"
    const val PASSWORD_CHANGE_REQUIRED = "E_PASSWORD_CHANGE_REQUIRED"
    const val PASSWORD_POLICY = "E_PASSWORD_POLICY"

    /** Rejections decided by the server's shift window; the screen re-reads status after one. */
    val SHIFT_REJECTIONS: Set<String> = setOf(SHIFT_NOT_STARTED, SHIFT_ENDED, NON_WORKING_DAY, CHECKOUT_CLOSED)

    /** Codes whose server `detail` adds useful information (attempts left, distance, limits). */
    fun showsDetail(code: String): Boolean = code in setOf(
        OTP_INVALID, OUTSIDE_GEOFENCE, LOW_GPS_ACCURACY, LEAVE_INSUFFICIENT_BALANCE,
        LEAVE_NOT_CANCELLABLE, VERIFICATION_EXPIRED, DEVICE_REJECTED, VALIDATION, FACE_NOT_ENROLLED,
        PASSWORD_POLICY
    )

    /** Plain-language text for codes where the server wording is not the best user message. */
    fun friendly(code: String): String? = when (code) {
        SMS_PROVIDER_UNAVAILABLE -> "OTP delivery is not available right now. Please contact your HR or administrator."
        FACE_PROVIDER_UNAVAILABLE -> "Face verification is not available right now. Use QR attendance if your company allows it, or contact HR."
        FACE_MODE_DISABLED -> "Your company does not allow face attendance. Please use QR attendance."
        MOCK_LOCATION -> "A mock (fake) location app was detected. Turn it off to mark attendance."
        USER_NOT_FOUND -> "This mobile number is not registered. Please contact your HR or administrator."
        EMPLOYEE_NOT_APPROVED -> "Your account is awaiting approval. Please contact HR."
        ACCOUNT_SUSPENDED -> "Your account is not active. Please contact HR."
        COMPANY_INACTIVE -> "Your company account is not active. Please contact your administrator."
        OTP_EXPIRED -> "This OTP has expired. Please request a new one."
        OTP_ATTEMPTS_EXCEEDED -> "Too many incorrect attempts. Please request a new OTP."
        DEVICE_NOT_APPROVED -> "This device is awaiting approval."
        SECOND_DEVICE_PENDING -> "Approval for this new device is pending."
        VERIFICATION_CONSUMED -> "This verification was already used. Please start again."
        QR_INVALID -> "This is not an EAMS attendance QR code."
        QR_EXPIRED -> "This QR code has expired. Scan the code currently shown on the display."
        QR_REPLAYED -> "This QR code was already used. Scan the code currently shown on the display."
        QR_WRONG_COMPANY -> "This QR code belongs to another company."
        QR_STATION_INACTIVE -> "This QR station is not active. Please contact your administrator."
        QR_DISABLED -> "QR attendance is not enabled for your company."
        QR_WRONG_OFFICE -> "This QR code belongs to another office. Scan the code at your assigned office."
        FORCE_UPDATE -> "A newer version of the app is required. Please update to continue."
        INVALID_CREDENTIALS -> "Incorrect mobile number or password. If you have not been given a password, sign in with OTP."
        LOGIN_LOCKED -> "Too many wrong passwords. Password sign-in is locked for a while — sign in with OTP or try again later."
        PASSWORD_CHANGE_REQUIRED -> "Please set a new password to continue."
        SHIFT_NOT_STARTED -> "Your shift check-in window has not opened yet."
        SHIFT_ENDED -> "Your shift check-in window has closed. Contact HR if you need an exception."
        NON_WORKING_DAY -> "Today is not a working day for your shift. Contact HR if you need an exception."
        CHECKOUT_CLOSED -> "This attendance session was closed as a missing check-out. Please ask HR to correct it."
        else -> null
    }
}
