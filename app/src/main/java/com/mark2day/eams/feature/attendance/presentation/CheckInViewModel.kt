package com.mark2day.eams.feature.attendance.presentation

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mark2day.eams.core.location.LocationClient
import com.mark2day.eams.core.location.LocationFix
import com.mark2day.eams.core.location.LocationOutcome
import com.mark2day.eams.core.network.ApiError
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.dataOrNull
import com.mark2day.eams.core.network.ErrorCodes
import com.mark2day.eams.feature.attendance.data.AttendanceRepository
import com.mark2day.eams.feature.attendance.model.ApprovedLocation
import com.mark2day.eams.feature.attendance.model.AttendanceDay
import com.mark2day.eams.feature.attendance.model.LocationVerifyResult
import com.mark2day.eams.feature.attendance.model.VerificationPurpose
import com.mark2day.eams.feature.attendance.model.shiftRejectionText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LocationStage { Idle, Locating, Verifying, Verified, Blocked, Failed }

data class CheckInUiState(
    val purpose: String = VerificationPurpose.CHECK_IN,
    val approvedLocations: List<ApprovedLocation> = emptyList(),
    val stage: LocationStage = LocationStage.Idle,
    val fix: LocationFix? = null,
    val verdict: LocationVerifyResult? = null,
    val locationMessage: String? = null,
    val needsPermission: Boolean = false,
    val servicesDisabled: Boolean = false,
    val submitting: Boolean = false,
    val submitError: String? = null,
    /** True when the face evidence or location fix can no longer be used; restart verification. */
    val evidenceExpired: Boolean = false,
    val secondsLeft: Int = 0,
    val result: AttendanceDay? = null,
    /**
     * The server refused the punch for a reason a retry on this screen cannot change (outside the
     * shift window, non-working day, closed session, already punched, on leave). The screen then
     * offers only "Back to Home", which re-reads the authoritative status.
     */
    val rejectedFinal: Boolean = false
) {
    val isCheckOut: Boolean get() = purpose == VerificationPurpose.CHECK_OUT
    val canSubmit: Boolean
        get() = stage == LocationStage.Verified && verdict?.locationEventId != null && !submitting &&
            result == null && !evidenceExpired && !rejectedFinal
}

/**
 * Check-In / Check-Out (A-07 / A-08). Takes a fresh fix, has the server evaluate it against
 * the approved geofences (`POST /location/verify`), then submits the face, liveness and
 * location event ids together. All ids are single-use and valid for 120 s, so the screen
 * shows the remaining time and asks for re-verification once it runs out.
 */
@HiltViewModel
class CheckInViewModel @Inject constructor(
    private val repository: AttendanceRepository,
    private val locationClient: LocationClient
) : ViewModel() {
    private val _state = MutableStateFlow(CheckInUiState())
    val state = _state.asStateFlow()

    private var faceEventId: Long = 0
    private var livenessEventId: Long = 0
    private var verifiedAtElapsed: Long = 0
    private var fixAtElapsed: Long = 0
    private var initialised = false

    fun init(purpose: String, faceEventId: Long, livenessEventId: Long, verifiedAtElapsed: Long) {
        if (initialised) return
        initialised = true
        this.faceEventId = faceEventId
        this.livenessEventId = livenessEventId
        this.verifiedAtElapsed = verifiedAtElapsed
        _state.update { it.copy(purpose = purpose) }
        viewModelScope.launch {
            repository.approvedLocations().dataOrNull()?.items?.let { list ->
                _state.update { it.copy(approvedLocations = list) }
            }
        }
        startCountdown()
    }

    private fun startCountdown() {
        viewModelScope.launch {
            while (isActive) {
                if (_state.value.rejectedFinal) break
                val left = remainingSeconds()
                _state.update { it.copy(secondsLeft = left.coerceAtLeast(0)) }
                if (left <= 0 && _state.value.result == null) {
                    _state.update { it.copy(evidenceExpired = true) }
                    break
                }
                if (_state.value.result != null) break
                delay(1_000)
            }
        }
    }

    private fun remainingSeconds(): Int =
        (EVIDENCE_TTL_SECONDS - (SystemClock.elapsedRealtime() - verifiedAtElapsed) / 1000).toInt()

    fun onPermissionResult(granted: Boolean) {
        _state.update { it.copy(needsPermission = !granted) }
        if (granted) locate()
    }

    fun locate() {
        if (_state.value.stage == LocationStage.Locating || _state.value.stage == LocationStage.Verifying) return
        _state.update {
            it.copy(stage = LocationStage.Locating, locationMessage = null, submitError = null, servicesDisabled = false)
        }
        viewModelScope.launch {
            when (val outcome = locationClient.currentFix()) {
                LocationOutcome.PermissionDenied -> _state.update {
                    it.copy(stage = LocationStage.Failed, needsPermission = true,
                        locationMessage = "Location permission is required to mark attendance.")
                }
                LocationOutcome.ServicesDisabled -> _state.update {
                    it.copy(stage = LocationStage.Failed, servicesDisabled = true,
                        locationMessage = "Location is turned off. Turn on location (GPS) and try again.")
                }
                LocationOutcome.Timeout -> _state.update {
                    it.copy(stage = LocationStage.Failed,
                        locationMessage = "Could not get your location. Move to an open area and try again.")
                }
                is LocationOutcome.Fix -> verify(outcome.fix)
            }
        }
    }

    private suspend fun verify(fix: LocationFix) {
        _state.update { it.copy(stage = LocationStage.Verifying, fix = fix) }
        when (val r = repository.verifyLocation(fix)) {
            is ApiResult.Success -> {
                fixAtElapsed = SystemClock.elapsedRealtime()
                _state.update { it.copy(stage = LocationStage.Verified, verdict = r.data, locationMessage = null) }
            }
            is ApiResult.Failure -> {
                val blocked = r.error.code == ErrorCodes.MOCK_LOCATION
                _state.update {
                    it.copy(
                        stage = if (blocked) LocationStage.Blocked else LocationStage.Failed,
                        verdict = null,
                        locationMessage = r.error.userMessage()
                    )
                }
            }
        }
    }

    fun submit() {
        val s = _state.value
        if (!s.canSubmit) return
        val locationId = s.verdict?.locationEventId ?: return
        // A fix older than ~100 s may expire in transit; take a fresh one first.
        if (SystemClock.elapsedRealtime() - fixAtElapsed > FIX_REFRESH_MS) {
            _state.update { it.copy(stage = LocationStage.Idle, verdict = null) }
            locate()
            return
        }
        // `submitting` doubles as the duplicate-tap guard: canSubmit is false until the server answers.
        _state.update { it.copy(submitting = true, submitError = null) }
        viewModelScope.launch {
            when (val r = repository.checkInOut(s.purpose, faceEventId, livenessEventId, locationId)) {
                is ApiResult.Success -> _state.update { it.copy(submitting = false, result = r.data ?: AttendanceDay()) }
                is ApiResult.Failure -> onSubmitFailure(r.error)
            }
        }
    }

    private fun onSubmitFailure(error: ApiError) {
        val expired = error.code == ErrorCodes.VERIFICATION_EXPIRED || error.code == ErrorCodes.VERIFICATION_CONSUMED ||
            error.code == ErrorCodes.LOW_GPS_ACCURACY || error.code == ErrorCodes.MOCK_LOCATION
        val message = when (error.code) {
            ErrorCodes.OUTSIDE_GEOFENCE -> "You are outside the approved location" +
                (error.dataString("distance_m")?.let { " (${it.toDoubleOrNull()?.toInt() ?: it} m away)" } ?: "") +
                ". Move inside the office area and try again."
            ErrorCodes.ALREADY_CHECKED_IN -> "You have already checked in today."
            ErrorCodes.ALREADY_CHECKED_OUT -> "You have already checked out today."
            ErrorCodes.NOT_CHECKED_IN -> "You have not checked in today."
            ErrorCodes.ON_APPROVED_LEAVE -> "You are on approved leave today."
            in ErrorCodes.SHIFT_REJECTIONS -> shiftRejectionText(error)
            else -> error.userMessage()
        }
        val isFinal = error.code in ErrorCodes.SHIFT_REJECTIONS || error.code in setOf(
            ErrorCodes.ALREADY_CHECKED_IN, ErrorCodes.ALREADY_CHECKED_OUT, ErrorCodes.NOT_CHECKED_IN,
            ErrorCodes.ON_APPROVED_LEAVE
        )
        // Location-only problems can be fixed with a new fix; face evidence problems need re-verification.
        val needsNewFix = error.code == ErrorCodes.LOW_GPS_ACCURACY || error.code == ErrorCodes.MOCK_LOCATION ||
            (error.code == ErrorCodes.VERIFICATION_EXPIRED && error.detail?.contains("Location", ignoreCase = true) == true)
        _state.update {
            it.copy(
                submitting = false,
                submitError = message,
                rejectedFinal = isFinal,
                evidenceExpired = expired && !needsNewFix && !isFinal,
                stage = if (needsNewFix) LocationStage.Failed else it.stage,
                verdict = if (needsNewFix) null else it.verdict
            )
        }
    }

    private companion object {
        // Server limit is 120 s from the liveness result, which precedes the face result by a few
        // seconds; keep a safety margin so a submit near the limit is not refused in transit.
        const val EVIDENCE_TTL_SECONDS = 105
        const val FIX_REFRESH_MS = 100_000L
    }
}
