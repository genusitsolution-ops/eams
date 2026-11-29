package com.mark2day.eams.feature.profile.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.ApiService
import com.mark2day.eams.core.network.safeApiCall
import com.mark2day.eams.core.preferences.PreferenceManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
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

    // ------------------------------------------------------------ v1.2.0 profile photo
    // Kept in memory only (never written to disk): the photo is fetched with the bearer token and
    // fetched again only when profile/me reports a different version.
    private var cachedPhoto: Pair<String, Bitmap>? = null

    /**
     * The employee's photo for [version] (from `profile/me` → `photo.version`), or null when there
     * is no photo, it could not be loaded, or the file is not a readable image. Never throws:
     * the caller simply shows the default avatar.
     */
    suspend fun photo(employeeId: Long?, version: String?, maxSidePx: Int = 512): Bitmap? {
        if (version.isNullOrBlank() || employeeId == null) { cachedPhoto = null; return null }
        val key = "$employeeId:$version"
        cachedPhoto?.let { (k, bmp) -> if (k == key) return bmp }
        return withContext(Dispatchers.IO) {
            try {
                val response = api.profilePhoto()
                if (!response.isSuccessful) return@withContext null      // 404 = no photo
                val bytes = response.body()?.use { it.bytes() } ?: return@withContext null
                if (bytes.isEmpty() || bytes.size > MAX_PHOTO_BYTES) return@withContext null
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSidePx) sample *= 2
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size,
                    BitmapFactory.Options().apply { inSampleSize = sample }) ?: return@withContext null
                cachedPhoto = key to bmp
                bmp
            } catch (_: IOException) {
                null   // slow or lost connection: keep the default avatar, retry on next refresh
            } catch (_: RuntimeException) {
                null
            }
        }
    }

    fun clearPhotoCache() { cachedPhoto = null }

    private companion object {
        const val MAX_PHOTO_BYTES = 6 * 1024 * 1024
    }
}
