package com.mark2day.eams.core.extensions

import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat

/** Keeps status bar system icons visible on the app's dark screens. */
fun ComponentActivity.configureDarkStatusBarIcons() {
    WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
}
