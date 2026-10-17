package com.mark2day.eams

import com.mark2day.eams.core.network.ApiError
import com.mark2day.eams.core.network.ErrorCodes
import com.mark2day.eams.core.util.TimeUtils
import com.mark2day.eams.feature.attendance.model.AttendanceStatus
import com.mark2day.eams.feature.attendance.model.ModeAvailability
import com.mark2day.eams.feature.attendance.model.QrPolicy
import com.mark2day.eams.feature.dashboard.presentation.HomeUiState
import com.mark2day.eams.feature.leave.data.LeaveType
import com.mark2day.eams.feature.leave.presentation.LeaveFormState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** JVM tests for the app's decision logic (no device or server needed): `./gradlew test`. */
class AppLogicTest {

    @Test
    fun faceUnavailable_qrStillOffered() {
        // The hosted server today: face provider unconfigured, QR enabled (API v1.1.1 status shape).
        val state = HomeUiState(
            status = AttendanceStatus(
                nextAction = "CHECK_IN",
                blockers = listOf("E_FACE_PROVIDER_UNAVAILABLE"),
                permittedModes = listOf("FACE", "QR"),
                verificationModes = mapOf(
                    "FACE" to ModeAvailability(enabled = true, available = false, blockers = listOf("E_FACE_PROVIDER_UNAVAILABLE")),
                    "QR" to ModeAvailability(enabled = true, available = true, blockers = emptyList())
                ),
                qr = QrPolicy(enabled = true, requireFace = false)
            )
        )
        val options = state.modeOptions
        assertEquals(listOf("FACE", "QR"), options.map { it.mode })
        assertFalse(options[0].available)
        assertEquals("Face verification is currently unavailable", options[0].reason)
        assertTrue(options[1].available)
    }

    @Test
    fun olderServerWithoutPermittedModes_faceOnlyUnlessQrEnabled() {
        val state = HomeUiState(status = AttendanceStatus(nextAction = "CHECK_OUT", blockers = emptyList(), qr = QrPolicy(enabled = false)))
        assertEquals(listOf("FACE"), state.modeOptions.map { it.mode })
        assertTrue(state.modeOptions.single().available)
    }

    @Test
    fun errorMessages_useCodeAndDetail() {
        assertEquals(
            "Incorrect OTP. Attempts remaining: 3",
            ApiError("E_OTP_INVALID", "Incorrect OTP", 401, detail = "Attempts remaining: 3").userMessage()
        )
        assertEquals(
            "Reason: Too short (min 5)",
            ApiError("E_VALIDATION", "Validation failed", 422, detail = "Too short (min 5)", field = "reason").userMessage()
        )
        assertTrue(ApiError(ErrorCodes.NETWORK, "offline").isNetwork)
    }

    @Test
    fun leaveForm_daysAndValidation() {
        val form = LeaveFormState(
            selectedType = LeaveType(leaveTypeId = 1, name = "Casual Leave"),
            fromDate = LocalDate.of(2026, 10, 12),
            toDate = LocalDate.of(2026, 10, 14),
            reason = "Family function"
        )
        assertEquals(3.0, form.requestedDays!!, 0.0)
        assertTrue(form.canSubmit)
        assertEquals(0.5, form.copy(halfDay = true, toDate = form.fromDate).requestedDays!!, 0.0)
        assertFalse(form.copy(toDate = LocalDate.of(2026, 10, 10)).canSubmit)
        assertFalse(form.copy(reason = "abc").canSubmit)
    }

    @Test
    fun timeFormatting() {
        assertEquals("10 Oct 2026", TimeUtils.formatDate("2026-10-10"))
        assertEquals("7h 45m", TimeUtils.minutesToHours(465))
        assertTrue(Regex("""\d{4}-\d\d-\d\dT\d\d:\d\d:\d\d([+-]\d\d:\d\d|Z)""").matches(TimeUtils.deviceTimeIso()))
    }
}
