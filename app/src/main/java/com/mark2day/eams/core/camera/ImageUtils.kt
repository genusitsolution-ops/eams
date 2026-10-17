package com.mark2day.eams.core.camera

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File
import java.io.FileOutputStream

object ImageUtils {
    private const val MAX_EDGE_PX = 1280
    /** The server accepts up to 5 MB; staying well below keeps uploads fast on mobile data. */
    private const val TARGET_MAX_BYTES = 1_500_000L

    /**
     * Rotates the captured photo upright (from EXIF), scales its longest edge to ≤ 1280 px and
     * re-encodes it as JPEG under the upload limit. Returns a new `.jpg` file (the server checks
     * MIME, magic bytes and extension).
     */
    fun prepareForUpload(source: File, outDir: File, name: String): File {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.absolutePath, bounds)
        var sample = 1
        val longest = maxOf(bounds.outWidth, bounds.outHeight)
        while (longest / (sample * 2) >= MAX_EDGE_PX) sample *= 2

        val decoded = BitmapFactory.decodeFile(
            source.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sample }
        ) ?: return source

        val rotation = runCatching {
            when (ExifInterface(source.absolutePath).getAttributeInt(
                ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL
            )) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        }.getOrDefault(0f)

        val scale = MAX_EDGE_PX.toFloat() / maxOf(decoded.width, decoded.height)
        val matrix = Matrix().apply {
            if (rotation != 0f) postRotate(rotation)
            if (scale < 1f) postScale(scale, scale)
        }
        val upright = if (rotation != 0f || scale < 1f) {
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        } else decoded

        val out = File(outDir, "$name.jpg")
        var quality = 90
        do {
            FileOutputStream(out).use { upright.compress(Bitmap.CompressFormat.JPEG, quality, it) }
            quality -= 10
        } while (out.length() > TARGET_MAX_BYTES && quality >= 50)

        if (upright !== decoded) upright.recycle()
        decoded.recycle()
        return out
    }

    fun jpegPart(field: String, file: File): MultipartBody.Part =
        MultipartBody.Part.createFormData(field, file.name, file.asRequestBody("image/jpeg".toMediaType()))

    fun textPart(value: String): RequestBody = value.toRequestBody("text/plain".toMediaType())
}
