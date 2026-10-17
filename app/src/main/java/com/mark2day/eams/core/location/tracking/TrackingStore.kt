package com.mark2day.eams.core.location.tracking

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * App-private state of periodic collection: the latest status (for the Home screen) and the
 * bounded offline queue. Lives in its own private SharedPreferences file; `allowBackup=false`
 * and the data-extraction rules keep it on the device. Cleared on logout / session expiry.
 * Coordinates are never written to logs.
 */
@Singleton
class TrackingStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
    private val gson = Gson()
    private val _snapshot = MutableStateFlow(readSnapshot())
    val snapshot: StateFlow<TrackingSnapshot> = _snapshot.asStateFlow()

    @Synchronized
    fun queue(): PingQueue = runCatching {
        val json = prefs.getString(KEY_QUEUE, null) ?: return PingQueue()
        val type = object : TypeToken<List<QueuedPing>>() {}.type
        PingQueue(items = gson.fromJson<List<QueuedPing>>(json, type).orEmpty())
    }.getOrDefault(PingQueue())

    @Synchronized
    fun saveQueue(queue: PingQueue) {
        prefs.edit().putString(KEY_QUEUE, gson.toJson(queue.items)).apply()
        update { it.copy(pending = queue.size) }
    }

    @Synchronized
    fun update(change: (TrackingSnapshot) -> TrackingSnapshot) {
        val next = change(_snapshot.value)
        _snapshot.value = next
        prefs.edit()
            .putString(KEY_PHASE, next.phase.name)
            .putLong(KEY_LAST_SENT, next.lastSentAtMs ?: -1L)
            .putInt(KEY_PENDING, next.pending)
            .putInt(KEY_INTERVAL, next.intervalSeconds)
            .apply()
    }

    @Synchronized
    fun clear() {
        prefs.edit().clear().apply()
        _snapshot.value = TrackingSnapshot()
    }

    private fun readSnapshot(): TrackingSnapshot = TrackingSnapshot(
        phase = runCatching { TrackingPhase.valueOf(prefs.getString(KEY_PHASE, null) ?: "OFF") }
            .getOrDefault(TrackingPhase.OFF),
        lastSentAtMs = prefs.getLong(KEY_LAST_SENT, -1L).takeIf { it > 0 },
        pending = prefs.getInt(KEY_PENDING, 0),
        intervalSeconds = prefs.getInt(KEY_INTERVAL, TrackingPolicy.DEFAULT_INTERVAL_SECONDS)
    )

    private companion object {
        const val PREF_NAME = "eams_tracking"
        const val KEY_QUEUE = "queue"
        const val KEY_PHASE = "phase"
        const val KEY_LAST_SENT = "last_sent"
        const val KEY_PENDING = "pending"
        const val KEY_INTERVAL = "interval"
    }
}
