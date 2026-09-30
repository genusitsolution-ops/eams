package com.mark2day.eams.data

import kotlinx.coroutines.delay

data class OfficeLocation(
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val geofenceRadiusMeters: Double
)

class OfficeLocationRepository {
    suspend fun fetchOfficeLocation(): OfficeLocation {
        // Simulate network API delay
        delay(800)
        // Return office location (e.g. Bandra, Mumbai)
        return OfficeLocation(
            name = "Bandra, Mumbai",
            latitude = 19.0596,
            longitude = 72.8295,
            geofenceRadiusMeters = 50.0
        )
    }

    suspend fun submitCheckIn(latitude: Double, longitude: Double): Boolean {
        // Simulate API check-in submission
        delay(1000)
        return true
    }
}
