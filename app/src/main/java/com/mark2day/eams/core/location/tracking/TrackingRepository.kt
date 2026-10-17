package com.mark2day.eams.core.location.tracking

import com.mark2day.eams.core.device.DeviceInfo
import com.mark2day.eams.core.location.LocationFix
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.ApiService
import com.mark2day.eams.core.network.safeApiCall
import com.mark2day.eams.core.util.TimeUtils
import javax.inject.Inject
import javax.inject.Singleton

/** Transport for periodic collection. The server evaluates every point; nothing is decided here. */
@Singleton
class TrackingRepository @Inject constructor(
    private val api: ApiService,
    private val deviceInfo: DeviceInfo
) {
    suspend fun config(): ApiResult<TrackingConfig> = safeApiCall { api.trackingConfig() }

    /** Builds the request for one capture; the same object (same client_ref) is reused on retry. */
    fun pingRequest(fix: LocationFix): LocationPingRequest = LocationPingRequest(
        latitude = fix.latitude,
        longitude = fix.longitude,
        accuracyM = fix.accuracyM,
        altitudeM = fix.altitudeM,
        speedMps = fix.speedMps,
        providerSource = "FUSED",
        isMock = fix.isMock,
        batteryLevel = deviceInfo.batteryLevel,
        networkType = deviceInfo.networkType,
        deviceTime = TimeUtils.deviceTimeIso(),
        clientRef = TrackingPolicy.newClientRef()
    )

    suspend fun ping(request: LocationPingRequest): ApiResult<LocationPingResult> =
        safeApiCall { api.locationPing(request) }

    suspend fun reportStatus(status: String): ApiResult<TrackingStatusResult> =
        safeApiCall { api.trackingStatus(TrackingStatusRequest(status, TimeUtils.deviceTimeIso())) }
}
