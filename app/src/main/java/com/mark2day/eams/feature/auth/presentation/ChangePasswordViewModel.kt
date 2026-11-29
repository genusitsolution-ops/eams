package com.mark2day.eams.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.ErrorCodes
import com.mark2day.eams.core.preferences.PreferenceManager
import com.mark2day.eams.feature.auth.data.AuthRepository
import com.mark2day.eams.feature.auth.model.PasswordPolicy
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ChangePasswordUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    /** Field the server (or the local check) blamed: current_password, new_password. */
    val errorField: String? = null,
    val done: Boolean = false,
    val otherSessionsEnded: Int = 0
)

/**
 * v1.2.0 — `POST /auth/change-password`. Used (a) forced, right after signing in with a temporary
 * password, and (b) from Profile to change or first set a password. The server enforces the rules;
 * the local check only gives instant feedback.
 */
@HiltViewModel
class ChangePasswordViewModel @Inject constructor(
    private val repository: AuthRepository,
    private val preferences: PreferenceManager
) : ViewModel() {
    private val _state = MutableStateFlow(ChangePasswordUiState())
    val state = _state.asStateFlow()

    fun submit(current: String?, new: String, confirm: String, requireCurrent: Boolean, mobile: String?) {
        if (_state.value.isLoading) return
        if (requireCurrent && current.isNullOrBlank()) {
            _state.update { it.copy(error = "Enter your current password", errorField = "current_password") }
            return
        }
        PasswordPolicy.problem(new, confirm, mobile)?.let { problem ->
            _state.update { it.copy(error = problem, errorField = "new_password") }
            return
        }
        _state.update { it.copy(isLoading = true, error = null, errorField = null) }
        viewModelScope.launch {
            when (val r = repository.changePassword(if (requireCurrent) current?.trim() else null, new.trim(), confirm.trim())) {
                is ApiResult.Success -> _state.update {
                    it.copy(isLoading = false, done = true, otherSessionsEnded = r.data?.otherSessionsEnded ?: 0)
                }
                is ApiResult.Failure -> {
                    val e = r.error
                    val field = when {
                        e.field == "current_password" -> "current_password"
                        e.code == ErrorCodes.PASSWORD_POLICY -> "new_password"
                        else -> null
                    }
                    val msg = when {
                        e.code == ErrorCodes.FORBIDDEN && !requireCurrent ->
                            "To set a password, sign out and sign in with OTP first."
                        else -> e.userMessage()
                    }
                    _state.update { it.copy(isLoading = false, error = msg, errorField = field) }
                }
            }
        }
    }

    /** After a forced change: dashboard if this device is approved, otherwise device verification. */
    fun nextIsDashboard(): Boolean = preferences.getScope() == "FULL"

    suspend fun logout() = repository.logout()
}
