package com.mark2day.eams.feature.auth.presentation

enum class LoginDestination { DeviceVerification, Dashboard, ChangePassword }

/** v1.2.0: the employee chooses OTP (default) or a password set by HR / the administrator. */
enum class LoginMode { Otp, Password }

data class LoginUiState(
    val mode: LoginMode = LoginMode.Otp,
    val isLoading: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    /** Set when an OTP has been issued; the OTP field and Verify button become active. */
    val otpRef: String? = null,
    val expiresIn: Int? = null,
    /** Seconds until "Resend OTP" is allowed; counts down to 0. */
    val resendIn: Int = 0,
    val testMode: Boolean = false,
    /** Seconds password sign-in stays locked after repeated wrong passwords (0 = not locked). */
    val passwordLockedFor: Int = 0,
    val destination: LoginDestination? = null
) {
    val otpRequested: Boolean get() = otpRef != null
}
