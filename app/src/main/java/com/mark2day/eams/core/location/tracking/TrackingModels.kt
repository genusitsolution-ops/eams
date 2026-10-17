package com.mark2day.eams.core.location.tracking

import com.google.gson.annotations.SerializedName

/**
 * Wire models for the CR v2 location-tracking endpoints, as implemented in the backend's
 * `LocationController` (verified in source: `GET location/tracking-config`,
 * `POST location/tracking-status`, `POST location/ping`).
 */

/** `GET /location/tracking-config` — whether the app should collect now, and how often. */
data class TrackingConfig(
    @SerializedName("tracking_active") val trackingActive: Boolean? = null,
    /** `CHECKED_IN`, `FIELD_VISIT` or `OFF_DUTY`. */
    @SerializedName("tracking_context") val trackingContext: String? = null,
    @SerializedName("interval_seconds") val intervalSeconds: Int? = null,
    /** WorkManager's minimum (900 s); informational for this foreground-service implementation. */
    @SerializedName("android_min_interval_seconds") val androidMinIntervalSeconds: Int? = null,
    @SerializedName("field_visit_id") val fieldVisitId: Long? = null,
    @SerializedName("max_accuracy_m") val maxAccuracyM: Int? = null,
    @SerializedName("server_time") val serverTime: String? = null
)

/** `POST /location/ping`. Coordinates are raw device values; the server evaluates the geofence. */
data class LocationPingRequest(
    @SerializedName("latitude") val latitude: Double,
    @SerializedName("longitude") val longitude: Double,
    @SerializedName("accuracy_m") val accuracyM: Double?,
    @SerializedName("altitude_m") val altitudeM: Double?,
    @SerializedName("speed_mps") val speedMps: Double?,
    @SerializedName("provider_source") val providerSource: String,
    @SerializedName("is_mock") val isMock: Boolean,
    @SerializedName("battery_level") val batteryLevel: Int?,
    @SerializedName("network_type") val networkType: String?,
    /** Capture time on the device; the server flags rows whose receipt is > 10 min later. */
    @SerializedName("device_time") val deviceTime: String,
    /** Generated once per capture and reused on every retry, so a retry never stores a second row. */
    @SerializedName("client_ref") val clientRef: String,
    @SerializedName("tracking_status") val trackingStatus: String = TrackingStatus.OK
)

data class LocationPingResult(
    @SerializedName("location_event_id") val locationEventId: Long? = null,
    @SerializedName("inside_geofence") val insideGeofence: Boolean? = null,
    @SerializedName("geofence_result") val geofenceResult: String? = null,
    @SerializedName("distance_m") val distanceM: Double? = null,
    @SerializedName("radius_m") val radiusM: Double? = null,
    /** `INSIDE`, `OUTSIDE`, `UNCERTAIN` or `UNDETERMINED`. */
    @SerializedName("presence_status") val presenceStatus: String? = null,
    @SerializedName("tracking_active") val trackingActive: Boolean? = null,
    @SerializedName("tracking_context") val trackingContext: String? = null,
    @SerializedName("next_update_seconds") val nextUpdateSeconds: Int? = null,
    @SerializedName("reverification_required") val reverificationRequired: Boolean? = null,
    /** True when the server already had this `client_ref` (an offline retry): nothing new stored. */
    @SerializedName("duplicate") val duplicate: Boolean? = null,
    @SerializedName("server_time") val serverTime: String? = null
)

/** `POST /location/tracking-status` — the app cannot obtain a location. No coordinates are sent. */
data class TrackingStatusRequest(
    @SerializedName("tracking_status") val trackingStatus: String,
    @SerializedName("device_time") val deviceTime: String
)

data class TrackingStatusResult(
    @SerializedName("tracking_status") val trackingStatus: String? = null,
    @SerializedName("recorded_at") val recordedAt: String? = null
)

/** Values accepted by the backend (`LocationTrackingService::$trackingStatuses`). */
object TrackingStatus {
    const val OK = "OK"
    const val PERMISSION_DENIED = "PERMISSION_DENIED"
    const val BACKGROUND_DENIED = "BACKGROUND_DENIED"
    const val SERVICES_DISABLED = "SERVICES_DISABLED"
    const val TIMEOUT = "TIMEOUT"
    const val UNAVAILABLE = "UNAVAILABLE"
    const val BATTERY_RESTRICTED = "BATTERY_RESTRICTED"
}
