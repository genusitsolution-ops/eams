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
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Device binding (A-04). A device-pending token may only call device/status, profile/me,
 * auth/session and auth/logout, so this screen polls `GET /device/status` and lets the user
 * raise `POST /device/second-request`. Approval does not widen an existing token: after
 * approval the user logs in again to receive a full-scope token.
 */
@HiltViewModel
class DeviceVerificationViewModel @Inject constructor(
    private val repository: AuthRepository
) : ViewModel() {
    private val _state = MutableStateFlow(DeviceVerificationUiState(deviceUuid = repository.deviceUuid))
    val state = _state.asStateFlow()

    private var polling: Job? = null

    fun refresh() {
        if (_state.value.isLoading) return
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch { loadStatus() }
    }

    private suspend fun loadStatus() {
        when (val result = repository.deviceStatus()) {
            is ApiResult.Success -> {
                val d = result.data
                _state.update {
                    it.copy(
                        isLoading = false,
                        status = d?.status,
                        rejectionReason = d?.rejectionReason,
                        requestStatus = d?.latestRequest?.status,
                        requestedAt = d?.latestRequest?.requestedAt,
                        requestRemarks = d?.latestRequest?.remarks,
                        requestSubmitted = it.requestSubmitted || d?.latestRequest?.status == "PENDING",
                        error = null
                    )
                }
            }
            is ApiResult.Failure -> {
                val error = result.error
                _state.update {
                    it.copy(
                        isLoading = false,
                        status = if (error.code == ErrorCodes.DEVICE_REJECTED) "REJECTED" else it.status,
                        error = error.userMessage()
                    )
                }
            }
        }
    }

    /** Polls every 30 s while the screen is visible and the outcome is still open. */
    fun startPolling() {
        if (polling?.isActive == true) return
        polling = viewModelScope.launch {
            while (isActive) {
                if (!_state.value.isLoading) {
                    _state.update { it.copy(isLoading = true) }
                    loadStatus()
                }
                val s = _state.value
                if (s.isApproved || s.isRefused) break
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    fun stopPolling() {
        polling?.cancel()
        polling = null
    }

    fun requestAccess(reason: String) {
        if (reason.trim().length < 5) {
            _state.update { it.copy(error = "Please enter a reason of at least 5 characters") }
            return
        }
        _state.update { it.copy(isLoading = true, error = null, message = null) }
        viewModelScope.launch {
            when (val result = repository.requestDeviceAccess(reason.trim())) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(
                            isLoading = false,
                            requestSubmitted = true,
                            message = result.data?.message ?: result.message ?: "Request submitted for approval"
                        )
                    }
                    loadStatus()
                }
                is ApiResult.Failure -> _state.update {
                    it.copy(isLoading = false, error = result.error.userMessage())
                }
            }
        }
    }

    fun logout(onDone: () -> Unit) {
        stopPolling()
        viewModelScope.launch {
            repository.logout()
            onDone()
        }
    }

    private companion object {
        const val POLL_INTERVAL_MS = 30_000L
    }
}
