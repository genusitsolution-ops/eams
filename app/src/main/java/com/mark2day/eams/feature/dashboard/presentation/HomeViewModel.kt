package com.mark2day.eams.feature.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.dataOrNull
import com.mark2day.eams.feature.attendance.data.AttendanceRepository
import com.mark2day.eams.core.location.tracking.TrackingStore
import com.mark2day.eams.feature.attendance.model.NextAction
import com.mark2day.eams.feature.auth.data.AuthRepository
import com.mark2day.eams.feature.notices.data.NoticeRepository
import com.mark2day.eams.feature.profile.data.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val attendance: AttendanceRepository,
    private val profileRepository: ProfileRepository,
    private val notices: NoticeRepository,
    private val auth: AuthRepository,
    private val trackingStore: TrackingStore
) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState(cachedName = profileRepository.cachedName()))
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            trackingStore.snapshot.collect { snap -> _state.update { it.copy(tracking = snap) } }
        }
    }

    fun refresh() {
        if (_state.value.loading) return
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val profile = async { profileRepository.me() }
            val today = async { attendance.today() }
            val status = async { attendance.status() }
            val unread = async { notices.unreadNotifications() }

            val p = profile.await()
            val t = today.await()
            val s = status.await()
            val u = unread.await()

            val firstError = listOf(p, t, s).filterIsInstance<ApiResult.Failure>().firstOrNull()?.error
            _state.update {
                it.copy(
                    loading = false,
                    profile = p.dataOrNull() ?: it.profile,
                    today = t.dataOrNull() ?: it.today,
                    status = s.dataOrNull() ?: it.status,
                    loadedOnce = it.loadedOnce || s is ApiResult.Success,
                    unreadNotifications = u.dataOrNull()?.count ?: it.unreadNotifications,
                    cachedName = p.dataOrNull()?.fullName ?: it.cachedName,
                    error = firstError?.userMessage()
                )
            }
            // v1.2.0 — photo after the profile, so a slow image never delays the attendance card.
            p.dataOrNull()?.let { me -> loadPhoto(me) }
        }
    }

    private fun loadPhoto(me: com.mark2day.eams.feature.profile.data.ProfileMe) {
        if (me.photo?.available != true) {
            profileRepository.clearPhotoCache()
            _state.update { it.copy(photo = null) }
            return
        }
        viewModelScope.launch {
            val bmp = profileRepository.photo(me.employeeId, me.photo?.version)
            // On a failed download keep whatever was shown before (or the default avatar).
            if (bmp != null) _state.update { it.copy(photo = bmp) }
        }
    }

    fun startBreak(type: String) {
        if (_state.value.breakBusy) return
        _state.update { it.copy(breakBusy = true, breakError = null, breakMessage = null) }
        viewModelScope.launch {
            when (val r = attendance.startBreak(type)) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(
                            breakBusy = false,
                            breakMessage = "Break started at ${r.data?.startedAtLocal ?: "now"}" +
                                (r.data?.maxAllowedMinutes?.let { m -> " (up to $m min)" } ?: "")
                        )
                    }
                    reloadToday()
                }
                is ApiResult.Failure -> _state.update { it.copy(breakBusy = false, breakError = r.error.userMessage()) }
            }
        }
    }

    fun endBreak() {
        if (_state.value.breakBusy) return
        val breakId = _state.value.today?.openBreak?.breakId
        _state.update { it.copy(breakBusy = true, breakError = null, breakMessage = null) }
        viewModelScope.launch {
            when (val r = attendance.endBreak(breakId)) {
                is ApiResult.Success -> {
                    _state.update {
                        it.copy(
                            breakBusy = false,
                            breakMessage = "Break ended after ${r.data?.durationMinutes ?: 0} min" +
                                if (r.data?.isOverrun == true) " (over the allowed time)" else ""
                        )
                    }
                    reloadToday()
                }
                is ApiResult.Failure -> _state.update { it.copy(breakBusy = false, breakError = r.error.userMessage()) }
            }
        }
    }

    private suspend fun reloadToday() {
        attendance.today().dataOrNull()?.let { day -> _state.update { it.copy(today = day) } }
        attendance.status().dataOrNull()?.let { st -> _state.update { it.copy(status = st) } }
    }

    fun clearBreakMessages() {
        _state.update { it.copy(breakMessage = null, breakError = null) }
    }

    fun logout(onDone: () -> Unit) {
        viewModelScope.launch {
            auth.logout()
            trackingStore.clear()
            onDone()
        }
    }

    companion object {
        fun purposeFor(nextAction: String?): String =
            if (nextAction == NextAction.CHECK_OUT) NextAction.CHECK_OUT else NextAction.CHECK_IN
    }
}
