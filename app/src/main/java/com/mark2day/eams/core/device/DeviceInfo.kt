package com.mark2day.eams.core.device

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import com.mark2day.eams.BuildConfig
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Device metadata sent at login and with location fixes. Root and emulator flags are
 * best-effort signals reported to the server, which records them as risk events; they are
 * not a client-side security guarantee.
 */
@Singleton
class DeviceInfo @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val model: String get() = Build.MODEL.orEmpty()
    val manufacturer: String get() = Build.MANUFACTURER.orEmpty()
    val osVersion: String get() = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
    val appVersion: String get() = BuildConfig.VERSION_NAME

    val deviceName: String
        get() = runCatching {
            Settings.Global.getString(context.contentResolver, Settings.Global.DEVICE_NAME)
        }.getOrNull()?.takeIf { it.isNotBlank() } ?: "$manufacturer $model".trim()

    val isEmulator: Boolean
        get() = Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.contains("emulator") ||
            Build.MODEL.contains("google_sdk") ||
            Build.MODEL.contains("Emulator") ||
            Build.MODEL.contains("Android SDK built for") ||
            Build.HARDWARE.contains("goldfish") ||
            Build.HARDWARE.contains("ranchu") ||
            Build.PRODUCT.contains("sdk_gphone") ||
            Build.PRODUCT.contains("emulator") ||
            Build.PRODUCT.contains("simulator")

    val isRooted: Boolean
        get() = Build.TAGS?.contains("test-keys") == true ||
            SU_PATHS.any { runCatching { File(it).exists() }.getOrDefault(false) }

    /** Battery percentage 0–100, or null if unavailable. */
    val batteryLevel: Int?
        get() = runCatching {
            val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY).takeIf { it in 0..100 }
        }.getOrNull()

    /** `WIFI`, `CELLULAR`, `ETHERNET`, `OTHER` or null when offline / not permitted. */
    val networkType: String?
        get() = runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return null
            when {
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "WIFI"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "CELLULAR"
                caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ETHERNET"
                else -> "OTHER"
            }
        }.getOrNull()

    private companion object {
        val SU_PATHS = listOf(
            "/system/bin/su", "/system/xbin/su", "/sbin/su", "/system/su",
            "/system/bin/.ext/.su", "/system/usr/we-need-root/su-backup", "/data/local/xbin/su",
            "/data/local/bin/su", "/data/local/su", "/su/bin/su", "/system/app/Superuser.apk"
        )
    }
}
