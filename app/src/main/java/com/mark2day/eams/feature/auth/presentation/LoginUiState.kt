package com.mark2day.eams.feature.auth.presentation

enum class LoginDestination { DeviceVerification, Dashboard }

data class LoginUiState(
    val isLoading: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    /** Set when an OTP has been issued; the OTP field and Verify button become active. */
    val otpRef: String? = null,
    val expiresIn: Int? = null,
    /** Seconds until "Resend OTP" is allowed; counts down to 0. */
    val resendIn: Int = 0,
    val testMode: Boolean = false,
    val destination: LoginDestination? = null
) {
    val otpRequested: Boolean get() = otpRef != null
}
