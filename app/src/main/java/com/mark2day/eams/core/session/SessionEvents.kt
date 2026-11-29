package com.mark2day.eams.core.session

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import javax.inject.Inject
import javax.inject.Singleton

/** App-wide session conditions detected by the network layer, routed by [com.mark2day.eams.core.ui.BaseActivity]. */
sealed interface SessionEvent {
    /** The token and refresh token are no longer valid; the user must log in again. */
    data object Expired : SessionEvent
    /** The server refused a call because this device is not (or no longer) approved. */
    data object DeviceNotApproved : SessionEvent
    /** The server requires a newer app version (HTTP 426 E_FORCE_UPDATE). */
    data class ForceUpdate(val minVersion: String?) : SessionEvent
    /** v1.2.0: signed in with a temporary password; the server allows nothing else until it is changed. */
    data object PasswordChangeRequired : SessionEvent
}

@Singleton
class SessionEvents @Inject constructor() {
    private val _events = MutableSharedFlow<SessionEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<SessionEvent> = _events.asSharedFlow()

    fun emit(event: SessionEvent) {
        _events.tryEmit(event)
    }
}
