package com.mark2day.eams.core.location.tracking

import android.app.ActivityManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.mark2day.eams.R
import com.mark2day.eams.core.location.LocationClient
import com.mark2day.eams.core.location.LocationOutcome
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.feature.dashboard.presentation.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Periodic location collection while the employee is on duty (checked in or in an approved
 * field visit), as decided by the server's `GET /location/tracking-config`.
 *
 * - A *foreground service of type location* with a visible, ongoing notification: Android's
 *   supported way to keep collecting with the "while in use" permission after the user leaves
 *   the app. No background-location (`ACCESS_BACKGROUND_LOCATION`) permission is requested.
 * - Started only from a visible screen (Home) and only when the server reports the employee on
 *   duty; it stops itself as soon as the server says collection is no longer active (check-out,
 *   meeting ended), on logout, on session expiry, or when location permission is withdrawn.
 * - One fresh fix per cycle (~10 min, company setting). Android may delay or stop the service
 *   (Doze, OEM battery managers, the user force-stopping the app); no continuity is promised and
 *   no location is ever estimated for a missed cycle.
 * - `START_NOT_STICKY`: after the process is killed it is resumed the next time the app opens,
 *   because Android 14+ does not allow a location service to restart itself from the background.
 */
@AndroidEntryPoint
class LocationTrackingService : Service() {
    @Inject lateinit var repository: TrackingRepository
    @Inject lateinit var locationClient: LocationClient
    @Inject lateinit var store: TrackingStore

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var loop: Job? = null
    private var lastReportedProblem: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            finish(TrackingPhase.OFF)
            return START_NOT_STICKY
        }
        if (!locationClient.hasPermission()) {
            // Never start a location service without the permission (Android 14+ would throw).
            store.update { it.copy(phase = TrackingPhase.PERMISSION_DENIED) }
            stopSelf()
            return START_NOT_STICKY
        }
        val started = runCatching {
            ServiceCompat.startForeground(
                this, NOTIFICATION_ID, buildNotification(),
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
            )
        }.isSuccess
        if (!started) {
            // e.g. ForegroundServiceStartNotAllowedException when not started from the foreground.
            store.update { it.copy(phase = TrackingPhase.STOPPED) }
            stopSelf()
            return START_NOT_STICKY
        }
        if (loop?.isActive != true) loop = scope.launch { runCycles() }
        return START_NOT_STICKY
    }

    private suspend fun runCycles() {
        var lastPing: LocationPingResult? = null
        while (scope.isActive) {
            val config = when (val r = repository.config()) {
                is ApiResult.Success -> r.data
                is ApiResult.Failure -> {
                    when (TrackingPolicy.onFailure(r.error)) {
                        FailureAction.STOP -> { finish(TrackingPhase.STOPPED); return }
                        else -> {
                            if (r.error.isNetwork) store.update { it.copy(phase = TrackingPhase.DELAYED) }
                            delay(TrackingPolicy.RETRY_DELAY_SECONDS * 1000L)
                            continue
                        }
                    }
                }
            }
            if (!TrackingPolicy.shouldCollect(config)) { finish(TrackingPhase.OFF); return }
            val interval = TrackingPolicy.intervalSeconds(config, lastPing)
            store.update { it.copy(intervalSeconds = interval) }

            if (isBackgroundRestricted()) reportOnce(TrackingStatus.BATTERY_RESTRICTED)

            if (!flushQueue()) { finish(TrackingPhase.STOPPED); return }

            when (val outcome = locationClient.currentFix()) {
                LocationOutcome.PermissionDenied -> {
                    reportOnce(TrackingStatus.PERMISSION_DENIED)
                    finish(TrackingPhase.PERMISSION_DENIED)
                    return
                }
                LocationOutcome.ServicesDisabled -> {
                    reportOnce(TrackingStatus.SERVICES_DISABLED)
                    store.update { it.copy(phase = TrackingPhase.SERVICES_DISABLED) }
                }
                LocationOutcome.Timeout -> {
                    reportOnce(TrackingStatus.TIMEOUT)
                    store.update { it.copy(phase = TrackingPhase.UNAVAILABLE) }
                }
                is LocationOutcome.Fix -> {
                    lastReportedProblem = null
                    val request = repository.pingRequest(outcome.fix)
                    when (val r = repository.ping(request)) {
                        is ApiResult.Success -> {
                            lastPing = r.data
                            store.update {
                                it.copy(phase = TrackingPhase.ACTIVE, lastSentAtMs = System.currentTimeMillis())
                            }
                            if (r.data?.trackingActive == false) { finish(TrackingPhase.OFF); return }
                        }
                        is ApiResult.Failure -> when (TrackingPolicy.onFailure(r.error)) {
                            FailureAction.QUEUE -> {
                                store.saveQueue(store.queue().add(QueuedPing(request, System.currentTimeMillis())))
                                store.update { it.copy(phase = TrackingPhase.DELAYED) }
                            }
                            FailureAction.DROP -> store.update { it.copy(phase = TrackingPhase.ACTIVE) }
                            FailureAction.STOP -> { finish(TrackingPhase.STOPPED); return }
                        }
                    }
                }
            }
            delay(interval * 1000L)
        }
    }

    /** Re-sends queued captures with their original client_ref. Returns false to stop collecting. */
    private suspend fun flushQueue(): Boolean {
        var queue = store.queue().fresh(System.currentTimeMillis())
        for (item in queue.items) {
            when (val r = repository.ping(item.request)) {
                is ApiResult.Success -> {
                    queue = queue.remove(item.request.clientRef)
                    store.update { it.copy(lastSentAtMs = System.currentTimeMillis()) }
                }
                is ApiResult.Failure -> when (TrackingPolicy.onFailure(r.error)) {
                    FailureAction.QUEUE -> break          // still offline: keep the rest for later
                    FailureAction.DROP -> queue = queue.remove(item.request.clientRef)
                    FailureAction.STOP -> { store.saveQueue(queue); return false }
                }
            }
        }
        store.saveQueue(queue)
        return true
    }

    /** Tells the server once per problem (no coordinates); repeated cycles do not re-send it. */
    private suspend fun reportOnce(status: String) {
        if (lastReportedProblem == status) return
        if (repository.reportStatus(status) is ApiResult.Success) lastReportedProblem = status
    }

    private fun isBackgroundRestricted(): Boolean = runCatching {
        (getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).isBackgroundRestricted
    }.getOrDefault(false)

    private fun finish(phase: TrackingPhase) {
        // Session/device no longer valid: do not keep unsent coordinates on the device.
        if (phase == TrackingPhase.STOPPED) store.saveQueue(PingQueue())
        store.update { it.copy(phase = phase) }
        loop?.cancel()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    private fun buildNotification(): Notification {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, getString(R.string.tracking_channel_name), NotificationManager.IMPORTANCE_LOW)
                    .apply { description = getString(R.string.tracking_channel_description) }
            )
        }
        val open = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_location)
            .setContentTitle(getString(R.string.tracking_notification_title))
            .setContentText(getString(R.string.tracking_notification_text))
            .setStyle(NotificationCompat.BigTextStyle().bigText(getString(R.string.tracking_notification_text)))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .setContentIntent(open)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "location_tracking"
        private const val NOTIFICATION_ID = 4101
        private const val ACTION_STOP = "com.mark2day.eams.tracking.STOP" // reserved; stop() uses stopService

        /** Call only from a visible Activity, and only when the server shows the employee on duty. */
        fun start(context: Context) {
            runCatching {
                androidx.core.content.ContextCompat.startForegroundService(
                    context, Intent(context, LocationTrackingService::class.java)
                )
            }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, LocationTrackingService::class.java)) }
        }
    }
}
