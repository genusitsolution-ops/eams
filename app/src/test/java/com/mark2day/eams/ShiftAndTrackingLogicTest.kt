package com.mark2day.eams

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.mark2day.eams.core.location.tracking.FailureAction
import com.mark2day.eams.core.location.tracking.LocationPingRequest
import com.mark2day.eams.core.location.tracking.LocationPingResult
import com.mark2day.eams.core.location.tracking.PingQueue
import com.mark2day.eams.core.location.tracking.QueuedPing
import com.mark2day.eams.core.location.tracking.TrackingConfig
import com.mark2day.eams.core.location.tracking.TrackingPhase
import com.mark2day.eams.core.location.tracking.TrackingPolicy
import com.mark2day.eams.core.location.tracking.TrackingSnapshot
import com.mark2day.eams.core.network.ApiError
import com.mark2day.eams.core.network.ErrorCodes
import com.mark2day.eams.core.network.ErrorEnvelope
import com.mark2day.eams.core.network.ErrorEnvelopeType
import com.mark2day.eams.feature.attendance.model.ActionKind
import com.mark2day.eams.feature.attendance.model.ActionTone
import com.mark2day.eams.feature.attendance.model.AttendanceActionState
import com.mark2day.eams.feature.attendance.model.AttendanceDay
import com.mark2day.eams.feature.attendance.model.AttendanceStatus
import com.mark2day.eams.feature.attendance.model.shiftRejectionText
import com.mark2day.eams.feature.dashboard.presentation.HomeUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

/**
 * v1.1.0 logic: shift-window button states (parsed from the exact JSON shape the v4 backend's
 * ShiftService::present() emits), shift rejection messages, and periodic-location policy.
 */
class ShiftAndTrackingLogicTest {
    private val gson = Gson()
    private val ist: ZoneId = ZoneId.of("Asia/Kolkata")

    private fun status(json: String): AttendanceStatus = gson.fromJson(json, AttendanceStatus::class.java)

    /** 09:00–18:00 IST day shift, 15 min grace, 60 min early open; window instants in UTC. */
    private fun dayShiftStatus(state: String, allowed: Boolean, code: String?, late: Int = 0, next: String = "CHECK_IN") = status(
        """
        {"date":"2026-10-12","next_action":"$next","can_check_in":$allowed,"blockers":${if (code == null) "[]" else "[\"$code\"]"},
         "shift_window":{"state":"$state","check_in_allowed":$allowed,"rejection_code":${code?.let { "\"$it\"" } ?: "null"},
           "non_working_reason":null,"work_date":"2026-10-12",
           "shift":{"shift_id":1,"name":"General","start":"09:00","end":"18:00","overnight":false,"grace_minutes":15,"week_offs":"SUN"},
           "window":{"work_date":"2026-10-12","opens_at":"2026-10-12T02:30:00Z","starts_at":"2026-10-12T03:30:00Z",
             "late_after":"2026-10-12T03:45:00Z","closes_at":"2026-10-12T12:30:00Z","ends_at":"2026-10-12T12:30:00Z"},
           "would_be_late":${late > 0},"late_minutes":$late,"exception":null}}
        """.trimIndent()
    )

    // ------------------------------------------------------------------ button states

    @Test
    fun referenceIssue_ninePmCheckInOnDayShift_isBlockedWithClosingTime() {
        // The reported case: 09:00–18:00 shift, attempt at 21:02 IST. The server says ENDED.
        val now = Instant.parse("2026-10-12T15:32:00Z") // 21:02 IST
        val s = AttendanceActionState.from(dayShiftStatus("ENDED", false, "E_SHIFT_ENDED"), null, ist, now)
        assertEquals(ActionKind.BLOCKED, s.kind)
        assertFalse(s.enabled)
        assertEquals(ActionTone.ERROR, s.tone)
        assertEquals(
            "The check-in window for your shift General (09:00–18:00) closed at 06:00 PM. Contact HR if you need an exception.",
            s.note
        )
    }

    @Test
    fun beforeWindowOpens_showsOpeningTime() {
        val now = Instant.parse("2026-10-12T01:00:00Z") // 06:30 IST
        val s = AttendanceActionState.from(dayShiftStatus("NOT_STARTED", false, "E_SHIFT_NOT_STARTED"), null, ist, now)
        assertEquals(ActionKind.BLOCKED, s.kind)
        assertEquals("Check-in for your shift General (09:00–18:00) opens at 08:00 AM.", s.note)
    }

    @Test
    fun openAndLateWindows_enableCheckInWithNotes() {
        val now = Instant.parse("2026-10-12T03:00:00Z")
        val open = AttendanceActionState.from(dayShiftStatus("OPEN", true, null), null, ist, now)
        assertEquals(ActionKind.CHECK_IN, open.kind)
        assertTrue(open.enabled)
        assertEquals("On time until 09:15 AM.", open.note)

        val late = AttendanceActionState.from(dayShiftStatus("LATE", true, null, late = 22), null, ist, now)
        assertTrue(late.enabled)
        assertEquals(ActionTone.WARNING, late.tone)
        assertEquals("Shift started at 09:00. Checking in now will be marked late (22 min).", late.note)
    }

    @Test
    fun overnightShift_nextDayTimesShowTheDay() {
        // 22:00–06:00 shift; at 21:00 IST on 12 Oct the window opens the same day; closes next morning.
        val st = status(
            """
            {"next_action":"CHECK_IN","shift_window":{"state":"OPEN","check_in_allowed":true,"work_date":"2026-10-12",
              "shift":{"name":"Night","start":"22:00","end":"06:00","overnight":true,"grace_minutes":10},
              "window":{"opens_at":"2026-10-12T15:30:00Z","late_after":"2026-10-12T16:40:00Z","closes_at":"2026-10-13T00:30:00Z"}}}
            """.trimIndent()
        )
        val now = Instant.parse("2026-10-12T15:35:00Z")
        val s = AttendanceActionState.from(st, null, ist, now)
        assertTrue(s.enabled)
        assertEquals("On time until 10:10 PM.", s.note)
        val ended = shiftRejectionText("E_SHIFT_ENDED", null, st.shiftWindow!!.shift, st.shiftWindow.window, ist, now)
        assertEquals(
            "The check-in window for your shift Night (22:00–06:00, overnight) closed at Tue 13 Oct, 06:00 AM. Contact HR if you need an exception.",
            ended
        )
    }

    @Test
    fun approvedException_allowsCheckInOutsideWindow() {
        val st = status(
            """
            {"next_action":"CHECK_IN","shift_window":{"state":"EXCEPTION","check_in_allowed":true,
              "shift":{"name":"General","start":"09:00","end":"18:00"},
              "exception":{"exception_id":7,"valid_from":"2026-10-12T14:00:00Z","valid_to":"2026-10-12T17:00:00Z","reason":"Client visit"}}}
            """.trimIndent()
        )
        val s = AttendanceActionState.from(st, null, ist, Instant.parse("2026-10-12T15:00:00Z"))
        assertEquals(ActionKind.CHECK_IN, s.kind)
        assertTrue(s.enabled)
        assertEquals("Approved exception — check-in allowed until 10:30 PM.", s.note)
    }

    @Test
    fun nonWorkingDay_weekOffAndHoliday() {
        val st = status(
            """{"next_action":"CHECK_IN","shift_window":{"state":"NON_WORKING_DAY","check_in_allowed":false,
                "rejection_code":"E_NON_WORKING_DAY","non_working_reason":"WEEK_OFF"}}"""
        )
        val s = AttendanceActionState.from(st, null, ist)
        assertEquals(ActionKind.BLOCKED, s.kind)
        assertEquals("Today is your weekly off. Contact HR if you need an exception.", s.note)
        assertEquals(
            "Today is a company holiday. Contact HR if you need an exception.",
            shiftRejectionText("E_NON_WORKING_DAY", "HOLIDAY", null, null, ist)
        )
    }

    @Test
    fun checkOutDoneClosed_andLoading() {
        assertEquals(ActionKind.CHECK_OUT, AttendanceActionState.from(AttendanceStatus(nextAction = "CHECK_OUT"), null).kind)
        // A shift window that has ended never blocks the check-out of an open session.
        val out = AttendanceActionState.from(dayShiftStatus("ENDED", false, "E_SHIFT_ENDED", next = "CHECK_OUT"), null, ist)
        assertEquals(ActionKind.CHECK_OUT, out.kind)
        assertTrue(out.enabled)

        val done = AttendanceActionState.from(AttendanceStatus(nextAction = "DONE"), null)
        assertEquals(ActionKind.DONE, done.kind)
        assertFalse(done.enabled)

        val closed = AttendanceActionState.from(AttendanceStatus(nextAction = "CLOSED"), null)
        assertEquals(ActionKind.CLOSED, closed.kind)
        assertFalse(closed.enabled)
        assertEquals(ErrorCodes.CHECKOUT_CLOSED, closed.code)

        assertEquals(ActionKind.LOADING, AttendanceActionState.from(null, null).kind)
        // Status not loaded yet but today is: fall back to today's next_action.
        assertEquals(ActionKind.CHECK_OUT, AttendanceActionState.from(null, AttendanceDay(nextAction = "CHECK_OUT")).kind)
        // Unknown future value: do not guess.
        assertFalse(AttendanceActionState.from(AttendanceStatus(nextAction = "SOMETHING_NEW"), null).enabled)
    }

    @Test
    fun olderServerWithoutShiftWindow_behavesAsBefore() {
        val s = AttendanceActionState.from(AttendanceStatus(nextAction = "CHECK_IN", blockers = emptyList()), null)
        assertEquals(ActionKind.CHECK_IN, s.kind)
        assertTrue(s.enabled)
        assertNull(s.note)
    }

    @Test
    fun onApprovedLeave_blocksCheckIn() {
        val s = AttendanceActionState.from(AttendanceStatus(nextAction = "CHECK_IN", blockers = listOf("E_ON_APPROVED_LEAVE")), null)
        assertEquals(ActionKind.BLOCKED, s.kind)
        assertEquals("You are on approved leave today.", s.note)
    }

    @Test
    fun homeUiState_onDutyAndBreaks() {
        val open = HomeUiState(
            status = AttendanceStatus(nextAction = "CHECK_OUT"),
            today = AttendanceDay(checkInTime = "2026-10-12T03:31:00Z", nextAction = "CHECK_OUT")
        )
        assertTrue(open.onDuty)
        assertTrue(open.breaksAvailable)
        // A session the server closed as MISSING_CHECKOUT: no breaks, no check-out, no tracking.
        val closed = open.copy(status = AttendanceStatus(nextAction = "CLOSED"))
        assertFalse(closed.onDuty)
        assertFalse(closed.breaksAvailable)
        assertEquals(ActionKind.CLOSED, closed.actionState.kind)
    }

    // ------------------------------------------------------------------ API rejection parsing

    @Test
    fun rejectionFromPunchEndpoint_readsNestedWindow() {
        // Exact `data` shape of ShiftService::assertCheckIn's ApiException.
        val data = JsonParser.parseString(
            """{"shift_state":"ENDED","reason":null,"work_date":"2026-10-12",
               "shift":{"shift_id":1,"name":"General","start":"09:00","end":"18:00","overnight":false,"grace_minutes":15,"week_offs":"SUN"},
               "window":{"opens_at":"2026-10-12T02:30:00Z","closes_at":"2026-10-12T12:30:00Z"}}"""
        )
        val err = ApiError("E_SHIFT_ENDED", "Your shift check-in window has closed", 409, data = data)
        assertEquals("12:30:00Z", err.dataPath("window", "closes_at")?.takeLast(9))
        assertEquals("false", err.dataPath("shift", "overnight"))
        assertNull(err.dataPath("window", "missing"))
        assertNull(err.dataPath("shift")) // an object is not a scalar
        assertEquals(
            "The check-in window for your shift General (09:00–18:00) closed at 06:00 PM. Contact HR if you need an exception.",
            shiftRejectionText(err, ist, Instant.parse("2026-10-12T15:32:00Z"))
        )
        assertTrue(err.code in ErrorCodes.SHIFT_REJECTIONS)
        assertEquals(
            "Your shift check-in window has closed. Contact HR if you need an exception.",
            err.userMessage()
        )
    }

    @Test
    fun errorEnvelope_dataObjectIsAJsonElement() {
        // Regression (v1.0.0 crash): parsing with ErrorEnvelope::class.java erased <JsonElement>,
        // so `data` became a LinkedTreeMap and reading it threw ClassCastException.
        val body = """{"success":false,"message":"Your shift check-in window has closed","data":{"window":{"closes_at":"2026-10-12T12:30:00Z"}},"errors":[{"code":"E_SHIFT_ENDED","field":null,"detail":null}]}"""
        val env: ErrorEnvelope = gson.fromJson(body, ErrorEnvelopeType)
        val data = env.data!!
        assertTrue(data.isJsonObject)
        assertEquals("2026-10-12T12:30:00Z", ApiError("E_SHIFT_ENDED", "m", 409, data = data).dataPath("window", "closes_at"))
        assertEquals("E_SHIFT_ENDED", env.errors!!.single().code)
        // `data: null` (most errors) arrives as JsonNull, which ApiResult drops before use.
        val plain: ErrorEnvelope = gson.fromJson("""{"success":false,"message":"x","data":null,"errors":[]}""", ErrorEnvelopeType)
        assertTrue(plain.data == null || plain.data.isJsonNull)
    }

    @Test
    fun rejectionWithoutData_stillReadable() {
        val err = ApiError("E_SHIFT_NOT_STARTED", "Your shift check-in window has not opened yet", 409)
        assertEquals("Check-in for your shift opens at the start of the window.", shiftRejectionText(err, ist))
        assertEquals(
            "This attendance session was closed as a missing check-out. Please ask HR to correct it.",
            shiftRejectionText(ApiError("E_CHECKOUT_CLOSED", "x", 409), ist)
        )
    }

    // ------------------------------------------------------------------ periodic location

    @Test
    fun interval_followsServerAndIsClamped() {
        assertEquals(600, TrackingPolicy.intervalSeconds(null))
        assertEquals(600, TrackingPolicy.intervalSeconds(TrackingConfig(intervalSeconds = 600)))
        assertEquals(900, TrackingPolicy.intervalSeconds(TrackingConfig(intervalSeconds = 600), LocationPingResult(nextUpdateSeconds = 900)))
        assertEquals(300, TrackingPolicy.intervalSeconds(TrackingConfig(intervalSeconds = 5)))
        assertEquals(3600, TrackingPolicy.intervalSeconds(TrackingConfig(intervalSeconds = 99_999)))
    }

    @Test
    fun collectsOnlyWhenServerSaysActive() {
        assertFalse(TrackingPolicy.shouldCollect(null))
        assertFalse(TrackingPolicy.shouldCollect(TrackingConfig(trackingActive = false, trackingContext = "OFF_DUTY")))
        assertTrue(TrackingPolicy.shouldCollect(TrackingConfig(trackingActive = true, trackingContext = "CHECKED_IN")))
        val cfg = gson.fromJson(
            """{"tracking_active":true,"tracking_context":"FIELD_VISIT","interval_seconds":600,"android_min_interval_seconds":900,"field_visit_id":3,"max_accuracy_m":100}""",
            TrackingConfig::class.java
        )
        assertTrue(TrackingPolicy.shouldCollect(cfg))
        assertEquals(3L, cfg.fieldVisitId)
    }

    @Test
    fun failureClassification_onlyRetriesWhatCannotDuplicate() {
        assertEquals(FailureAction.QUEUE, TrackingPolicy.onFailure(ApiError(ErrorCodes.NETWORK, "offline")))
        assertEquals(FailureAction.QUEUE, TrackingPolicy.onFailure(ApiError(ErrorCodes.TIMEOUT, "slow")))
        assertEquals(FailureAction.QUEUE, TrackingPolicy.onFailure(ApiError(ErrorCodes.SERVER, "x", 503)))
        assertEquals(FailureAction.QUEUE, TrackingPolicy.onFailure(ApiError(ErrorCodes.RATE_LIMITED, "x", 429)))
        assertEquals(FailureAction.DROP, TrackingPolicy.onFailure(ApiError(ErrorCodes.LOW_GPS_ACCURACY, "x", 422)))
        assertEquals(FailureAction.DROP, TrackingPolicy.onFailure(ApiError(ErrorCodes.MOCK_LOCATION, "x", 422)))
        assertEquals(FailureAction.DROP, TrackingPolicy.onFailure(ApiError(ErrorCodes.VALIDATION, "x", 422)))
        assertEquals(FailureAction.STOP, TrackingPolicy.onFailure(ApiError(ErrorCodes.UNAUTHENTICATED, "x", 401)))
        assertEquals(FailureAction.STOP, TrackingPolicy.onFailure(ApiError(ErrorCodes.DEVICE_NOT_APPROVED, "x", 403)))
    }

    private fun ping(ref: String) = LocationPingRequest(
        latitude = 22.7196, longitude = 75.8577, accuracyM = 12.0, altitudeM = null, speedMps = null,
        providerSource = "FUSED", isMock = false, batteryLevel = 80, networkType = "WIFI",
        deviceTime = "2026-10-12T10:00:00+05:30", clientRef = ref
    )

    @Test
    fun queue_isBoundedDeduplicatedAndExpires() {
        var q = PingQueue()
        for (i in 1..10) q = q.add(QueuedPing(ping("r$i"), capturedAtMs = i * 1000L))
        assertEquals(PingQueue.MAX_SIZE, q.size)
        assertEquals("r3", q.items.first().request.clientRef) // oldest dropped first
        assertEquals(q, q.add(QueuedPing(ping("r5"), 99_000L))) // same client_ref never queued twice
        assertEquals(7, q.remove("r4").size)

        val now = 40 * 60 * 1000L
        val aged = PingQueue().add(QueuedPing(ping("old"), 0L)).add(QueuedPing(ping("new"), now - 60_000L))
        assertEquals(listOf("new"), aged.fresh(now).items.map { it.request.clientRef })
    }

    @Test
    fun queue_survivesJsonRoundTripWithSameClientRef() {
        val q = PingQueue().add(QueuedPing(ping("and-123"), 5L))
        val json = gson.toJson(q.items)
        val back = gson.fromJson(json, Array<QueuedPing>::class.java).toList()
        assertEquals("and-123", back.single().request.clientRef)
        assertTrue(json.contains("\"client_ref\":\"and-123\""))
        assertTrue(json.contains("\"tracking_status\":\"OK\""))
    }

    @Test
    fun clientRefs_areUniqueAndWithinApiLimit() {
        val a = TrackingPolicy.newClientRef()
        val b = TrackingPolicy.newClientRef()
        assertNotEquals(a, b)
        assertTrue(a.length <= 64)
    }

    @Test
    fun trackingLabels_neverOverclaim() {
        assertEquals(
            "Location updates on, about every 10 min · last sent 3 min ago.",
            TrackingSnapshot(phase = TrackingPhase.ACTIVE, intervalSeconds = 600).label(3)
        )
        assertEquals("Location updates on, about every 10 min.", TrackingSnapshot(phase = TrackingPhase.ACTIVE).label(null))
        assertEquals(
            "Location update delayed — no connection. 2 waiting to send.",
            TrackingSnapshot(phase = TrackingPhase.DELAYED, pending = 2).label(12)
        )
        assertTrue(TrackingSnapshot(phase = TrackingPhase.PERMISSION_DENIED).label(null).startsWith("Location permission is off"))
    }
}

/** v1.1.1 — QR refusal handling (the "already used" loop). */
class QrScanPolicyTest {
    @Test
    fun locationRefusals_takeAFreshFixBeforeTheNextScan() {
        for (c in listOf("E_OUTSIDE_GEOFENCE", "E_VERIFICATION_CONSUMED", "E_VERIFICATION_EXPIRED", "E_LOW_GPS_ACCURACY", "E_MOCK_LOCATION")) {
            assertTrue(c, com.mark2day.eams.feature.attendance.model.QrScanPolicy.needsFreshFix(c))
        }
        for (c in listOf("E_QR_EXPIRED", "E_QR_REPLAYED", "E_QR_INVALID", "E_QR_WRONG_OFFICE", "E_QR_TOO_SOON")) {
            assertFalse(c, com.mark2day.eams.feature.attendance.model.QrScanPolicy.needsFreshFix(c))
        }
    }

    @Test
    fun finalRefusals_endTheFlow() {
        val p = com.mark2day.eams.feature.attendance.model.QrScanPolicy
        assertTrue(p.isFinal("E_SHIFT_ENDED"))
        assertTrue(p.isFinal("E_ALREADY_CHECKED_OUT"))
        assertFalse(p.isFinal("E_OUTSIDE_GEOFENCE"))
        assertFalse(p.isFinal("E_QR_WRONG_OFFICE"))
        assertEquals(
            "This QR code belongs to another office. Scan the code at your assigned office.",
            ApiError("E_QR_WRONG_OFFICE", "x", 409).userMessage()
        )
    }
}
