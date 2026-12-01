package com.mark2day.eams.core.ui

import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.mark2day.eams.core.branding.BrandingStore
import dagger.hilt.android.EntryPointAccessors

/**
 * The Super-Admin-managed in-app logo, with the screen's existing artwork as the fallback.
 *
 * `fallback` is what the screen drew before branding existed, and it is what stays on screen
 * whenever no logo is set, the device is offline, or the fetch fails. Nothing here can leave a
 * screen blank.
 */
@Composable
fun BrandingLogo(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    fallback: @Composable () -> Unit
) {
    // Previews and UI tests have no Hilt graph; they always get the fallback.
    if (LocalInspectionMode.current) {
        fallback()
        return
    }

    val context = LocalContext.current
    var bitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    LaunchedEffect(Unit) {
        bitmap = runCatching {
            EntryPointAccessors
                .fromApplication(context.applicationContext, BrandingEntryPoint::class.java)
                .brandingStore()
                .loadLogo()
        }.getOrNull()
    }

    val loaded = bitmap
    if (loaded != null) {
        Image(
            bitmap = loaded.asImageBitmap(),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Fit
        )
    } else {
        fallback()
    }
}

@dagger.hilt.EntryPoint
@dagger.hilt.InstallIn(dagger.hilt.components.SingletonComponent::class)
interface BrandingEntryPoint {
    fun brandingStore(): BrandingStore
}
