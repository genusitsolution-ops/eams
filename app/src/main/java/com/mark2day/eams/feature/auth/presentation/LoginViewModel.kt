package com.mark2day.eams.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.ErrorCodes
import com.mark2day.eams.feature.auth.data.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Mobile + OTP login against `POST /auth/request-otp`, `/auth/resend-otp` and `/auth/verify-otp`.
 * The OTP is verified by the server only; nothing is checked or bypassed on the device.
 */
@HiltViewModel
class LoginViewModel @Inject constructor(
    private val repository: AuthRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(LoginUiState())
    val uiState = _uiState.asStateFlow()

    private var countdown: Job? = null

    fun requestOtp(mobile: String) {
        val normalized = mobile.filter(Char::isDigit)
        if (normalized.length !in 10..15) {
            _uiState.update { it.copy(error = "Enter a valid mobile number", message = null) }
            return
        }
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, error = null, message = null) }
        viewModelScope.launch {
            when (val result = repository.requestOtp(normalized)) {
                is ApiResult.Success -> {
                    val data = result.data
                    if (data?.otpRef.isNullOrBlank()) {
                        _uiState.update { it.copy(isLoading = false, error = "Could not send OTP. Please try again.") }
                        return@launch
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            otpRef = data?.otpRef,
                            expiresIn = data?.expiresIn,
                            testMode = data?.testMode == true,
                            message = result.message ?: "OTP sent to your registered mobile number",
                            error = null
                        )
                    }
                    startResendCountdown(data?.resendAfter ?: DEFAULT_RESEND_SECONDS)
                }
                is ApiResult.Failure -> _uiState.update {
                    it.copy(isLoading = false, error = result.error.userMessage(), message = null)
                }
            }
        }
    }

    fun resendOtp() {
        val ref = _uiState.value.otpRef ?: return
        if (_uiState.value.isLoading || _uiState.value.resendIn > 0) return
        _uiState.update { it.copy(isLoading = true, error = null, message = null) }
        viewModelScope.launch {
            when (val result = repository.resendOtp(ref)) {
                is ApiResult.Success -> {
                    val data = result.data
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            otpRef = data?.otpRef ?: ref,
                            expiresIn = data?.expiresIn,
                            testMode = data?.testMode == true,
                            message = result.message ?: "OTP resent"
                        )
                    }
                    startResendCountdown(data?.resendAfter ?: DEFAULT_RESEND_SECONDS)
                }
                is ApiResult.Failure -> {
                    val wait = result.error.dataString("resend_after")?.toIntOrNull()
                    _uiState.update { it.copy(isLoading = false, error = result.error.userMessage()) }
                    if (result.error.code == ErrorCodes.OTP_RESEND_COOLDOWN && wait != null) startResendCountdown(wait)
                }
            }
        }
    }

    fun verifyOtp(otp: String) {
        val ref = _uiState.value.otpRef
        if (ref == null) {
            _uiState.update { it.copy(error = "Tap Get OTP first", message = null) }
            return
        }
        val code = otp.filter(Char::isDigit)
        if (code.length < MIN_OTP_LENGTH) {
            _uiState.update { it.copy(error = "Enter the OTP you received", message = null) }
            return
        }
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true, error = null, message = null) }
        viewModelScope.launch {
            when (val result = repository.verifyOtp(ref, code)) {
                is ApiResult.Success -> {
                    val data = result.data
                    if (data?.token.isNullOrBlank()) {
                        _uiState.update { it.copy(isLoading = false, error = "Login failed. Please try again.") }
                        return@launch
                    }
                    countdown?.cancel()
                    val destination = if (data?.scope == "FULL" && data?.deviceStatus == "APPROVED") {
                        LoginDestination.Dashboard
                    } else {
                        LoginDestination.DeviceVerification
                    }
                    _uiState.update { it.copy(isLoading = false, destination = destination, message = result.message) }
                }
                is ApiResult.Failure -> {
                    val error = result.error
                    // An expired or exhausted OTP cannot be retried: require a fresh one.
                    val resetOtp = error.code == ErrorCodes.OTP_EXPIRED || error.code == ErrorCodes.OTP_ATTEMPTS_EXCEEDED
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            error = error.userMessage(),
                            otpRef = if (resetOtp) null else it.otpRef,
                            resendIn = if (resetOtp) 0 else it.resendIn
                        )
                    }
                    if (resetOtp) countdown?.cancel()
                }
            }
        }
    }

    /** Lets the user correct the mobile number after an OTP was sent. */
    fun changeMobile() {
        countdown?.cancel()
        _uiState.value = LoginUiState()
    }

    fun clearMessages() {
        _uiState.update { it.copy(error = null, message = null) }
    }

    private fun startResendCountdown(seconds: Int) {
        countdown?.cancel()
        countdown = viewModelScope.launch {
            var remaining = seconds.coerceAtLeast(0)
            while (remaining > 0) {
                _uiState.update { it.copy(resendIn = remaining) }
                delay(1_000)
                remaining--
            }
            _uiState.update { it.copy(resendIn = 0) }
        }
    }

    private companion object {
        const val DEFAULT_RESEND_SECONDS = 60
        const val MIN_OTP_LENGTH = 4
    }
}
