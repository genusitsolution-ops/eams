package com.mark2day.eams.feature.attendance.presentation

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mark2day.eams.core.location.LocationClient
import com.mark2day.eams.core.location.LocationFix
import com.mark2day.eams.core.location.LocationOutcome
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.ErrorCodes
import com.mark2day.eams.core.util.TimeUtils
import com.mark2day.eams.feature.attendance.data.AttendanceRepository
import com.mark2day.eams.feature.attendance.model.AttendanceDay
import com.mark2day.eams.feature.attendance.model.LocationVerifyResult
import com.mark2day.eams.feature.attendance.model.QrScanPolicy
import com.mark2day.eams.feature.attendance.model.shiftRejectionText
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

data class QrUiState(
    val locationStage: LocationStage = LocationStage.Idle,
    val fix: LocationFix? = null,
    val verdict: LocationVerifyResult? = null,
    val locationMessage: String? = null,
    val needsLocationPermission: Boolean = false,
    val servicesDisabled: Boolean = false,
    /** Incremented to re-arm the scanner after a failed attempt. */
    val scanKey: Int = 0,
    val scanning: Boolean = true,
    val submitting: Boolean = false,
    val error: String? = null,
    val result: AttendanceDay? = null,
    val faceRequired: Boolean = false,
    /** The server refused the scan for a reason re-scanning cannot change (shift window, closed session...). */
    val rejectedFinal: Boolean = false,
    /**
     * v1.1.1: after a refused scan the camera stays paused until the employee taps "Scan again".
     * (v1.0/1.1.0 re-armed it at once while the code was still in view, so the same request was
     * sent again immediately and its answer replaced the real reason on screen.)
     */
    val awaitingRetry: Boolean = false
) {
    val readyToScan: Boolean
        get() = locationStage == LocationStage.Verified && verdict?.locationEventId != null &&
            !submitting && result == null && !rejectedFinal && !awaitingRetry
}

/**
 * QR attendance (A-24). A fresh fix is verified first (`POST /location/verify`), then the
 * station code is scanned and sent with it to `POST /attendance/qr-scan`. The server decides
 * check-in vs check-out, validates the code's age, company and station, and records the
 * punch; the scanned text is never stored or logged here.
 */
@HiltViewModel
class QrScanViewModel @Inject constructor(
    private val repository: AttendanceRepository,
    private val locationClient: LocationClient
) : ViewModel() {
    private val _state = MutableStateFlow(QrUiState())
    val state = _state.asStateFlow()

    private var faceEventId: Long? = null
    private var livenessEventId: Long? = null
    private var fixAtElapsed = 0L
    private var refresher: Job? = null
    private var initialised = false
    private var retryNeedsFix = false

    fun init(faceEventId: Long?, livenessEventId: Long?) {
        if (initialised) return
        initialised = true
        this.faceEventId = faceEventId
        this.livenessEventId = livenessEventId
        _state.update { it.copy(faceRequired = faceEventId != null) }
    }

    fun onPermissionResult(granted: Boolean) {
        _state.update { it.copy(needsLocationPermission = !granted) }
        if (granted) locate()
    }

    fun locate() {
        val stage = _state.value.locationStage
        if (stage == LocationStage.Locating || stage == LocationStage.Verifying) return
        _state.update { it.copy(locationStage = LocationStage.Locating, locationMessage = null, servicesDisabled = false) }
        viewModelScope.launch {
            when (val outcome = locationClient.currentFix()) {
                LocationOutcome.PermissionDenied -> _state.update {
                    it.copy(locationStage = LocationStage.Failed, needsLocationPermission = true,
                        locationMessage = "Location permission is required to mark attendance.")
                }
                LocationOutcome.ServicesDisabled -> _state.update {
                    it.copy(locationStage = LocationStage.Failed, servicesDisabled = true,
                        locationMessage = "Location is turned off. Turn on location (GPS) and try again.")
                }
                LocationOutcome.Timeout -> _state.update {
                    it.copy(locationStage = LocationStage.Failed,
                        locationMessage = "Could not get your location. Move to an open area and try again.")
                }
                is LocationOutcome.Fix -> {
                    _state.update { it.copy(locationStage = LocationStage.Verifying, fix = outcome.fix) }
                    when (val r = repository.verifyLocation(outcome.fix)) {
                        is ApiResult.Success -> {
                            fixAtElapsed = SystemClock.elapsedRealtime()
                            _state.update { it.copy(locationStage = LocationStage.Verified, verdict = r.data) }
                            keepFixFresh()
                        }
                        is ApiResult.Failure -> _state.update {
                            it.copy(
                                locationStage = if (r.error.code == ErrorCodes.MOCK_LOCATION) LocationStage.Blocked else LocationStage.Failed,
                                verdict = null,
                                locationMessage = r.error.userMessage()
                            )
                        }
                    }
                }
            }
        }
    }

    /** A location event is valid for 120 s; renew it while the user is still lining up the code. */
    private fun keepFixFresh() {
        refresher?.cancel()
        refresher = viewModelScope.launch {
            while (isActive) {
                delay(FIX_REFRESH_MS)
                val s = _state.value
                if (s.result != null || s.submitting) break
                if (s.locationStage == LocationStage.Verified) {
                    _state.update { it.copy(locationStage = LocationStage.Idle) }
                    locate()
                    break
                }
            }
        }
    }

    fun onCodeScanned(text: String) {
        val s = _state.value
        val locationId = s.verdict?.locationEventId
        if (s.awaitingRetry || s.rejectedFinal || s.submitting) return   // a late frame after a refusal: ignore
        if (!s.readyToScan || locationId == null) {
            rearm()
            return
        }
        _state.update { it.copy(scanning = false, submitting = true, error = null) }
        viewModelScope.launch {
            when (val r = repository.qrScan(text, locationId, faceEventId, livenessEventId)) {
                is ApiResult.Success -> {
                    refresher?.cancel()
                    _state.update { it.copy(submitting = false, result = r.data ?: AttendanceDay()) }
                }
                is ApiResult.Failure -> {
                    val e = r.error
                    val message = when (e.code) {
                        ErrorCodes.QR_TOO_SOON -> {
                            val from = e.dataString("check_out_allowed_from")
                            "It is too soon to check out with QR." +
                                (from?.let { " You can check out from ${TimeUtils.formatIsoTime(it) ?: it}." } ?: "")
                        }
                        ErrorCodes.OUTSIDE_GEOFENCE -> "You are outside this QR station's location" +
                            (e.dataString("distance_m")?.toDoubleOrNull()?.let { " (${it.toInt()} m away)" } ?: "") +
                            ". Move inside your office area and scan again."
                        ErrorCodes.ALREADY_CHECKED_OUT -> "You have already checked out today."
                        in ErrorCodes.SHIFT_REJECTIONS -> shiftRejectionText(e)
                        else -> e.userMessage()
                    }
                    val isFinal = QrScanPolicy.isFinal(e.code)
                    if (isFinal) {
                        refresher?.cancel()
                        _state.update { it.copy(submitting = false, error = message, scanning = false, rejectedFinal = true) }
                        return@launch
                    }
                    // Pause the camera and show the real reason. Location problems (and an outside-
                    // geofence answer, where the employee is expected to move) get a fresh fix on retry.
                    retryNeedsFix = QrScanPolicy.needsFreshFix(e.code)
                    _state.update {
                        it.copy(submitting = false, error = message, scanning = false, awaitingRetry = true)
                    }
                }
            }
        }
    }

    /** "Scan again": a fresh location fix first when the last answer was about location, then the camera. */
    fun scanAgain() {
        val s = _state.value
        if (!s.awaitingRetry || s.submitting || s.rejectedFinal) return
        _state.update { it.copy(error = null, awaitingRetry = false) }
        if (retryNeedsFix || s.verdict?.locationEventId == null) {
            retryNeedsFix = false
            refresher?.cancel()
            _state.update { it.copy(locationStage = LocationStage.Idle, verdict = null, scanning = true, scanKey = it.scanKey + 1) }
            locate()
        } else {
            rearm()
        }
    }

    fun rearm() {
        _state.update { it.copy(scanning = true, scanKey = it.scanKey + 1) }
    }

    fun clearError() {
        _state.update { it.copy(error = null) }
    }

    private companion object {
        const val FIX_REFRESH_MS = 90_000L
    }
}
