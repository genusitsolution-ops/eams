package com.mark2day.eams.feature.attendance.data

import com.mark2day.eams.core.camera.ImageUtils
import com.mark2day.eams.core.device.DeviceInfo
import com.mark2day.eams.core.location.LocationFix
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.ApiService
import com.mark2day.eams.core.network.ItemList
import com.mark2day.eams.core.network.Paginated
import com.mark2day.eams.core.network.safeApiCall
import com.mark2day.eams.core.preferences.PreferenceManager
import com.mark2day.eams.core.util.TimeUtils
import com.mark2day.eams.feature.attendance.model.ApprovedLocation
import com.mark2day.eams.feature.attendance.model.AttendanceDay
import com.mark2day.eams.feature.attendance.model.AttendanceHistoryItem
import com.mark2day.eams.feature.attendance.model.AttendanceStatus
import com.mark2day.eams.feature.attendance.model.BreakEndRequest
import com.mark2day.eams.feature.attendance.model.BreakResult
import com.mark2day.eams.feature.attendance.model.BreakStartRequest
import com.mark2day.eams.feature.attendance.model.CheckInOutRequest
import com.mark2day.eams.feature.attendance.model.FaceEnrollResult
import com.mark2day.eams.feature.attendance.model.FaceVerifyResult
import com.mark2day.eams.feature.attendance.model.LivenessChallenge
import com.mark2day.eams.feature.attendance.model.LivenessChallengeRequest
import com.mark2day.eams.feature.attendance.model.LivenessResult
import com.mark2day.eams.feature.attendance.model.LocationVerifyRequest
import com.mark2day.eams.feature.attendance.model.LocationVerifyResult
import com.mark2day.eams.feature.attendance.model.QrScanRequest
import com.mark2day.eams.feature.attendance.model.VerificationPurpose
import com.mark2day.eams.feature.profile.data.FaceEnrollStatus
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Attendance, verification and location calls. The server decides every outcome (geofence,
 * face match, liveness, timing); this class only transports raw evidence and returns verdicts.
 */
@Singleton
class AttendanceRepository @Inject constructor(
    private val api: ApiService,
    private val preferences: PreferenceManager,
    private val deviceInfo: DeviceInfo
) {
    private val deviceUuid: String get() = preferences.getDeviceUuid()

    suspend fun status(): ApiResult<AttendanceStatus> = safeApiCall { api.attendanceStatus(deviceUuid) }

    suspend fun today(): ApiResult<AttendanceDay> = safeApiCall { api.attendanceToday() }

    suspend fun history(page: Int): ApiResult<Paginated<AttendanceHistoryItem>> =
        safeApiCall { api.attendanceHistory(page) }

    suspend fun approvedLocations(): ApiResult<ItemList<ApprovedLocation>> = safeApiCall { api.approvedLocations() }

    suspend fun verifyLocation(fix: LocationFix): ApiResult<LocationVerifyResult> = safeApiCall {
        api.verifyLocation(
            LocationVerifyRequest(
                latitude = fix.latitude,
                longitude = fix.longitude,
                accuracyM = fix.accuracyM,
                altitudeM = fix.altitudeM,
                speedMps = fix.speedMps,
                providerSource = "FUSED",
                isMock = fix.isMock,
                batteryLevel = deviceInfo.batteryLevel,
                networkType = deviceInfo.networkType,
                deviceTime = TimeUtils.deviceTimeIso()
            )
        )
    }

    suspend fun checkInOut(
        purpose: String,
        faceEventId: Long,
        livenessEventId: Long,
        locationEventId: Long
    ): ApiResult<AttendanceDay> {
        val request = CheckInOutRequest(
            deviceUuid = deviceUuid,
            faceEventId = faceEventId,
            livenessEventId = livenessEventId,
            locationEventId = locationEventId,
            deviceTime = TimeUtils.deviceTimeIso()
        )
        return if (purpose == VerificationPurpose.CHECK_OUT) {
            safeApiCall { api.checkOut(request) }
        } else {
            safeApiCall { api.checkIn(request) }
        }
    }

    /** The scanned text is sent exactly as read and is never stored or logged. */
    suspend fun qrScan(
        qrToken: String,
        locationEventId: Long,
        faceEventId: Long?,
        livenessEventId: Long?
    ): ApiResult<AttendanceDay> = safeApiCall {
        api.qrScan(
            QrScanRequest(
                deviceUuid = deviceUuid,
                qrToken = qrToken,
                locationEventId = locationEventId,
                faceEventId = faceEventId,
                livenessEventId = livenessEventId,
                deviceTime = TimeUtils.deviceTimeIso()
            )
        )
    }

    suspend fun startBreak(type: String): ApiResult<BreakResult> =
        safeApiCall { api.breakStart(BreakStartRequest(type, TimeUtils.deviceTimeIso())) }

    suspend fun endBreak(breakId: Long?): ApiResult<BreakResult> =
        safeApiCall { api.breakEnd(BreakEndRequest(breakId, TimeUtils.deviceTimeIso())) }

    // ------------------------------------------------------------ face & liveness

    suspend fun enrollStatus(): ApiResult<FaceEnrollStatus> = safeApiCall { api.faceEnrollStatus() }

    suspend fun livenessChallenge(purpose: String): ApiResult<LivenessChallenge> =
        safeApiCall { api.livenessChallenge(LivenessChallengeRequest(purpose)) }

    suspend fun livenessVerify(challengeId: String, frame: File): ApiResult<LivenessResult> = safeApiCall {
        api.livenessVerify(
            challengeId = ImageUtils.textPart(challengeId),
            deviceTime = ImageUtils.textPart(TimeUtils.deviceTimeIso()),
            frames = ImageUtils.jpegPart("frames", frame)
        )
    }

    suspend fun faceVerify(purpose: String, livenessEventId: Long, selfie: File): ApiResult<FaceVerifyResult> =
        safeApiCall {
            api.faceVerify(
                purpose = ImageUtils.textPart(purpose),
                livenessEventId = ImageUtils.textPart(livenessEventId.toString()),
                deviceTime = ImageUtils.textPart(TimeUtils.deviceTimeIso()),
                selfie = ImageUtils.jpegPart("selfie", selfie)
            )
        }

    suspend fun enrollFace(selfie: File): ApiResult<FaceEnrollResult> =
        safeApiCall { api.faceEnroll(ImageUtils.jpegPart("selfie", selfie)) }
}
