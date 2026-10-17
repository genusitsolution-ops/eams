package com.mark2day.eams.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

/** A fresh GPS fix taken for one attendance action. */
data class LocationFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyM: Double?,
    val altitudeM: Double?,
    val speedMps: Double?,
    val isMock: Boolean
)

sealed interface LocationOutcome {
    data class Fix(val fix: LocationFix) : LocationOutcome
    data object PermissionDenied : LocationOutcome
    data object ServicesDisabled : LocationOutcome
    data object Timeout : LocationOutcome
}

/**
 * Takes a single fresh high-accuracy fix. Cached or last-known positions are never used for
 * attendance: `maxUpdateAge = 0` forces a new fix, and a timeout yields no coordinates at all.
 */
@Singleton
class LocationClient @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val fused by lazy { LocationServices.getFusedLocationProviderClient(context) }

    fun hasPermission(): Boolean = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    fun isLocationEnabled(): Boolean {
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        return lm.isLocationEnabled
    }

    @SuppressLint("MissingPermission") // checked by hasPermission()
    suspend fun currentFix(timeoutMs: Long = 25_000L): LocationOutcome {
        if (!hasPermission()) return LocationOutcome.PermissionDenied
        if (!isLocationEnabled()) return LocationOutcome.ServicesDisabled

        val request = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .setMaxUpdateAgeMillis(0)
            .setDurationMillis(timeoutMs)
            .build()

        val location = withTimeoutOrNull(timeoutMs + 2_000L) {
            suspendCancellableCoroutine<Location?> { cont ->
                val cts = CancellationTokenSource()
                fused.getCurrentLocation(request, cts.token)
                    .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(null) }
                    .addOnCanceledListener { if (cont.isActive) cont.resume(null) }
                cont.invokeOnCancellation { cts.cancel() }
            }
        } ?: return LocationOutcome.Timeout

        return LocationOutcome.Fix(
            LocationFix(
                latitude = location.latitude,
                longitude = location.longitude,
                accuracyM = if (location.hasAccuracy()) location.accuracy.toDouble() else null,
                altitudeM = if (location.hasAltitude()) location.altitude else null,
                speedMps = if (location.hasSpeed()) location.speed.toDouble() else null,
                isMock = location.isMockLocation()
            )
        )
    }

    @Suppress("DEPRECATION")
    private fun Location.isMockLocation(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) isMock else isFromMockProvider
}
