package com.mark2day.eams.feature.profile.data

import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.ApiService
import com.mark2day.eams.core.network.safeApiCall
import com.mark2day.eams.core.preferences.PreferenceManager
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepository @Inject constructor(
    private val api: ApiService,
    private val preferences: PreferenceManager
) {
    suspend fun me(): ApiResult<ProfileMe> {
        val result = safeApiCall { api.profile() }
        if (result is ApiResult.Success) {
            preferences.saveProfileSummary(result.data?.fullName, result.data?.company?.name)
        }
        return result
    }

    fun cachedName(): String? = preferences.getEmployeeName()

    val deviceUuid: String get() = preferences.getDeviceUuid()
}
