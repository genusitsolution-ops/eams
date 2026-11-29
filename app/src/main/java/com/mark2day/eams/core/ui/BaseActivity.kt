package com.mark2day.eams.core.ui

import android.app.AlertDialog
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.mark2day.eams.core.extensions.configureDarkStatusBarIcons
import com.mark2day.eams.core.location.tracking.LocationTrackingService
import com.mark2day.eams.core.location.tracking.TrackingStore
import com.mark2day.eams.core.preferences.PreferenceManager
import com.mark2day.eams.core.session.SessionEvent
import com.mark2day.eams.core.session.SessionEvents
import com.mark2day.eams.feature.auth.presentation.ChangePasswordActivity
import com.mark2day.eams.feature.auth.presentation.DeviceVerificationActivity
import com.mark2day.eams.feature.auth.presentation.LoginActivity
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Base for signed-in screens. Reacts to session conditions raised by the network layer on any
 * call: expired session → Login, device no longer approved → Device Verification, forced
 * update → blocking dialog. Subclasses must be annotated with `@AndroidEntryPoint`.
 */
abstract class BaseActivity : ComponentActivity() {
    @Inject lateinit var sessionEvents: SessionEvents
    @Inject lateinit var preferences: PreferenceManager
    @Inject lateinit var trackingStore: TrackingStore

    /** Device Verification overrides this so it does not relaunch itself. */
    protected open val routesDeviceNotApproved: Boolean = true

    /** Splash and Login route by themselves and ignore session-expiry events. */
    protected open val routesSessionExpired: Boolean = true

    /** v1.2.0 — Change Password overrides this so it does not relaunch itself. */
    protected open val routesPasswordChange: Boolean = true

    private var updateDialog: AlertDialog? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureDarkStatusBarIcons()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                sessionEvents.events.collect(::onSessionEvent)
            }
        }
    }

    private fun onSessionEvent(event: SessionEvent) {
        when (event) {
            SessionEvent.Expired -> if (routesSessionExpired) {
                preferences.logout()
                LocationTrackingService.stop(this)
                trackingStore.clear()
                Toast.makeText(this, "Your session has expired. Please log in again.", Toast.LENGTH_LONG).show()
                startActivity(Intent(this, LoginActivity::class.java).clearTask())
                finish()
            }
            SessionEvent.DeviceNotApproved -> if (routesDeviceNotApproved) {
                startActivity(Intent(this, DeviceVerificationActivity::class.java).clearTask())
                finish()
            }
            is SessionEvent.ForceUpdate -> showForceUpdate(event.minVersion)
            SessionEvent.PasswordChangeRequired -> if (routesPasswordChange && preferences.hasSession()) {
                startActivity(ChangePasswordActivity.intent(this, forced = true).clearTask())
                finish()
            }
        }
    }

    protected fun showForceUpdate(minVersion: String?) {
        if (updateDialog?.isShowing == true) return
        updateDialog = AlertDialog.Builder(this)
            .setTitle("Update required")
            .setMessage(
                "A newer version of the app is required" +
                    (minVersion?.let { " (minimum $it)" } ?: "") + ". Please update to continue."
            )
            .setCancelable(false)
            .setPositiveButton("Update") { _, _ -> openStoreListing() }
            .setNegativeButton("Close app") { _, _ -> finishAffinity() }
            .show()
    }

    private fun openStoreListing() {
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
        try {
            startActivity(market)
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$packageName")))
        }
        finishAffinity()
    }

    override fun onDestroy() {
        updateDialog?.dismiss()
        super.onDestroy()
    }
}

fun Intent.clearTask(): Intent = apply {
    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
}
