package com.mark2day.eams.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mark2day.eams.core.branding.BrandingStore
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.ErrorCodes
import com.mark2day.eams.feature.auth.data.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface SplashState {
    data object Checking : SplashState
    data object GoLogin : SplashState
    data object GoDeviceVerification : SplashState
    data object GoDashboard : SplashState
    /** v1.2.0 — a temporary-password session that has not set its own password yet. */
    data object GoChangePassword : SplashState
    data class ForceUpdate(val minVersion: String?) : SplashState
    data class Error(val message: String) : SplashState
}

/**
 * Launch checks: minimum app version (`GET /app/version-check`), then the stored session
 * (`GET /auth/session`) to decide between Login, Device Verification and the dashboard.
 */
@HiltViewModel
class SplashViewModel @Inject constructor(
    private val repository: AuthRepository,
    private val brandingStore: BrandingStore
) : ViewModel() {
    private val _state = MutableStateFlow<SplashState>(SplashState.Checking)
    val state: StateFlow<SplashState> = _state.asStateFlow()

    init { start() }

    /**
     * Picks up the Super-Admin-managed in-app logo from `GET /app/config`.
     *
     * Runs alongside the launch checks and is never awaited: branding is cosmetic, so a slow or
     * failing call must not delay the splash screen or block sign-in. The endpoint needs no
     * authentication, so this works on the login path too. Until it returns, the previously
     * cached logo is what the screen shows.
     */
    private fun refreshBranding() {
        viewModelScope.launch {
            when (val config = repository.appConfig()) {
                is ApiResult.Success -> brandingStore.saveLogoUrl(config.data?.branding?.appLogoUrl)
                is ApiResult.Failure -> Unit   // keep whatever is already cached
            }
        }
    }

    fun start() {
        _state.value = SplashState.Checking
        refreshBranding()
        viewModelScope.launch {
            when (val version = repository.versionCheck()) {
                is ApiResult.Failure -> when {
                    version.error.code == ErrorCodes.FORCE_UPDATE -> {
                        _state.value = SplashState.ForceUpdate(version.error.dataString("min_version"))
                        return@launch
                    }
                    version.error.isNetwork -> {
                        _state.value = SplashState.Error(version.error.userMessage())
                        return@launch
                    }
                    // Any other failure of the version check must not lock users out.
                }
                is ApiResult.Success -> Unit
            }

            if (!repository.hasSession()) {
                _state.value = SplashState.GoLogin
                return@launch
            }

            when (val session = repository.session()) {
                is ApiResult.Success -> {
                    if (repository.mustChangePassword()) {
                        _state.value = SplashState.GoChangePassword
                        return@launch
                    }
                    val data = session.data
                    val approved = data?.scope == "FULL" && (data?.deviceStatus == null || data?.deviceStatus == "APPROVED")
                    _state.value = if (approved) SplashState.GoDashboard else SplashState.GoDeviceVerification
                }
                is ApiResult.Failure -> {
                    val error = session.error
                    _state.value = when {
                        error.isNetwork || error.code == ErrorCodes.SERVER -> SplashState.Error(error.userMessage())
                        error.code == ErrorCodes.DEVICE_NOT_APPROVED ||
                            error.code == ErrorCodes.SECOND_DEVICE_PENDING -> SplashState.GoDeviceVerification
                        else -> {
                            repository.logout()
                            SplashState.GoLogin
                        }
                    }
                }
            }
        }
    }
}
