package com.mark2day.eams

import com.google.gson.Gson
import com.mark2day.eams.core.network.ErrorCodes
import com.mark2day.eams.core.util.TimeUtils
import com.mark2day.eams.feature.auth.model.PasswordPolicy
import com.mark2day.eams.feature.auth.model.VerifyOtpResponse
import com.mark2day.eams.feature.auth.presentation.LoginMode
import com.mark2day.eams.feature.auth.presentation.LoginUiState
import com.mark2day.eams.feature.profile.data.ProfileMe
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** v1.2.0 — password sign-in, change-password rules and the new response fields. Pure JVM tests. */
class PasswordLoginLogicTest {

    @Test fun policyAcceptsAGoodPassword() {
        assertNull(PasswordPolicy.problem("MyOwnPass9", "MyOwnPass9", "919999900013"))
    }

    @Test fun policyMirrorsServerRules() {
        assertNotNull(PasswordPolicy.problem("short1", null, null))                  // < 8
        assertNotNull(PasswordPolicy.problem("abcdefghij", null, null))              // no digit
        assertNotNull(PasswordPolicy.problem("1234567890", null, null))              // no letter
        assertNotNull(PasswordPolicy.problem("MyOwnPass9", "MyOwnPass8", null))      // mismatch
        assertNotNull(PasswordPolicy.problem("Ab9999900013", null, "919999900013"))  // contains mobile
        assertNotNull(PasswordPolicy.problem("a".repeat(60) + "12345", null, null))  // > 64
    }

    @Test fun policyIgnoresSurroundingSpacesLikeTheServer() {
        assertNull(PasswordPolicy.problem("  MyOwnPass9 ", "MyOwnPass9", null))
    }

    @Test fun loginResponseParsesNewFieldsAndStaysCompatible() {
        val gson = Gson()
        val v12 = gson.fromJson("""{"token":"t","scope":"FULL","device_status":"APPROVED","login_method":"PASSWORD","must_change_password":true}""",
            VerifyOtpResponse::class.java)
        assertEquals("PASSWORD", v12.loginMethod)
        assertTrue(v12.mustChangePassword == true)
        // An older server (no new fields) must still parse
        val old = gson.fromJson("""{"token":"t","scope":"FULL","device_status":"APPROVED"}""", VerifyOtpResponse::class.java)
        assertNull(old.mustChangePassword)
    }

    @Test fun profileParsesPhotoAndLoginBlocks() {
        val me = Gson().fromJson(
            """{"employee_id":3,"photo":{"available":true,"version":"1761300000","path":"profile/photo"},"login":{"otp":true,"password_enabled":false,"must_change_password":false}}""",
            ProfileMe::class.java)
        assertTrue(me.photo?.available == true)
        assertEquals("1761300000", me.photo?.version)
        assertFalse(me.login?.passwordEnabled == true)
        assertNull(Gson().fromJson("""{"employee_id":3}""", ProfileMe::class.java).photo)
    }

    @Test fun loginDefaultsToOtpMode() {
        val s = LoginUiState()
        assertEquals(LoginMode.Otp, s.mode)
        assertEquals(0, s.passwordLockedFor)
    }

    @Test fun newErrorCodesHaveFriendlyText() {
        assertNotNull(ErrorCodes.friendly(ErrorCodes.INVALID_CREDENTIALS))
        assertNotNull(ErrorCodes.friendly(ErrorCodes.LOGIN_LOCKED))
        assertNotNull(ErrorCodes.friendly(ErrorCodes.PASSWORD_CHANGE_REQUIRED))
        assertTrue(ErrorCodes.showsDetail(ErrorCodes.PASSWORD_POLICY))
    }

    @Test fun lockCountdownFormat() {
        assertEquals("14:05", TimeUtils.formatCountdown(845))
        assertEquals("0:00", TimeUtils.formatCountdown(-3))
    }
}
