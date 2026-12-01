package com.mark2day.eams.core.branding

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The in-app branding logo a Super Admin set in the web panel.
 *
 * Deliberately built on `HttpURLConnection` and `BitmapFactory` rather than an image-loading
 * library: a logo is one small image fetched at most once per launch, and adding a third-party
 * loader to this project would mean a new dependency for no benefit it could not already get.
 *
 * Behaviour:
 *  * The URL comes from `GET /app/config` → `branding.app_logo_url` and is remembered, so the
 *    cached logo is on screen immediately at the next launch rather than after a round trip.
 *  * The bitmap is cached in the app's private files directory, keyed by URL. Because the server
 *    puts a fresh UUID in every uploaded filename, a new upload produces a new URL and therefore
 *    a new cache entry — a replaced logo can never be served from a stale file.
 *  * Every failure path returns null and is silent. Branding is cosmetic; it must never block a
 *    launch, show an error, or keep anyone out of the app.
 */
@Singleton
class BrandingStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val preferences = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    @Volatile private var inMemory: Bitmap? = null
    @Volatile private var inMemoryUrl: String? = null

    fun getLogoUrl(): String? = preferences.getString(KEY_APP_LOGO_URL, null)

    /** Remembers the URL, and drops the previous cache file when it has changed. */
    fun saveLogoUrl(url: String?) {
        val clean = url?.trim().orEmpty()
        val previous = getLogoUrl()
        if (clean == previous.orEmpty()) return

        previous?.let { runCatching { cacheFile(it).delete() } }
        inMemory = null
        inMemoryUrl = null
        preferences.edit {
            if (clean.isEmpty()) remove(KEY_APP_LOGO_URL) else putString(KEY_APP_LOGO_URL, clean)
        }
    }

    /**
     * The logo bitmap, from memory, then disk, then the network. Null when no logo is set or
     * anything at all goes wrong.
     */
    suspend fun loadLogo(): Bitmap? {
        val url = getLogoUrl()?.takeIf { it.isNotBlank() } ?: return null
        if (inMemoryUrl == url) inMemory?.let { return it }

        return withContext(Dispatchers.IO) {
            val cached = runCatching {
                cacheFile(url).takeIf { it.isFile && it.length() > 0 }
                    ?.let { BitmapFactory.decodeFile(it.absolutePath) }
            }.getOrNull()

            val bitmap = cached ?: runCatching { download(url) }.getOrNull()
            if (bitmap != null) {
                inMemory = bitmap
                inMemoryUrl = url
            }
            bitmap
        }
    }

    private fun download(url: String): Bitmap? {
        val parsed = URL(url)
        if (parsed.protocol != "https" && parsed.protocol != "http") return null

        val connection = (parsed.openConnection() as HttpURLConnection).apply {
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            instanceFollowRedirects = true
            requestMethod = "GET"
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
            val length = connection.contentLength
            if (length > MAX_BYTES) return null

            val bytes = connection.inputStream.use { stream ->
                val buffer = ByteArray(8 * 1024)
                val out = java.io.ByteArrayOutputStream()
                while (true) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    out.write(buffer, 0, read)
                    // Guards against a server that sends no Content-Length.
                    if (out.size() > MAX_BYTES) return null
                }
                out.toByteArray()
            }

            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            runCatching { cacheFile(url).writeBytes(bytes) }
            return bitmap
        } finally {
            connection.disconnect()
        }
    }

    /** Cache filename derived from the URL, so a changed URL can never hit an old file. */
    private fun cacheFile(url: String): File {
        val dir = File(context.filesDir, CACHE_DIR).apply { if (!isDirectory) mkdirs() }
        return File(dir, "logo_" + url.hashCode().toUInt().toString(16) + ".img")
    }

    private companion object {
        const val PREF_NAME = "eams_branding"
        const val KEY_APP_LOGO_URL = "app_logo_url"
        const val CACHE_DIR = "branding"
        const val TIMEOUT_MS = 10_000
        const val MAX_BYTES = 2 * 1024 * 1024   // matches the server's 2 MB upload ceiling
    }
}
