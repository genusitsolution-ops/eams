@file:Suppress("unused", "UNUSED_PARAMETER")
package com.google.android.gms.location
import android.content.Context
import android.location.Location
import com.google.android.gms.tasks.CancellationToken
import com.google.android.gms.tasks.Task
class CurrentLocationRequest {
    class Builder {
        fun setPriority(p: Int): Builder = this
        fun setMaxUpdateAgeMillis(m: Long): Builder = this
        fun setDurationMillis(m: Long): Builder = this
        fun build(): CurrentLocationRequest = CurrentLocationRequest()
    }
}
object Priority { const val PRIORITY_HIGH_ACCURACY = 100 }
interface FusedLocationProviderClient { fun getCurrentLocation(r: CurrentLocationRequest, t: CancellationToken): Task<Location> }
object LocationServices { @JvmStatic fun getFusedLocationProviderClient(c: Context): FusedLocationProviderClient = throw UnsupportedOperationException() }
