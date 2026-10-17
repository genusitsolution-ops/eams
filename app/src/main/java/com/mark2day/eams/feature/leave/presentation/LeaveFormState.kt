package com.mark2day.eams.feature.leave.presentation

import com.mark2day.eams.feature.leave.data.LeaveBalance
import com.mark2day.eams.feature.leave.data.LeaveType
import java.time.LocalDate

/** Apply Leave form state (moved out of LeaveViewModel.kt so it is JVM-testable; unchanged). */
data class LeaveFormState(
    val loadingSetup: Boolean = false,
    val setupError: String? = null,
    val types: List<LeaveType> = emptyList(),
    val balances: List<LeaveBalance> = emptyList(),
    val selectedType: LeaveType? = null,
    val fromDate: LocalDate? = null,
    val toDate: LocalDate? = null,
    val halfDay: Boolean = false,
    val halfDaySession: String = "FIRST",
    val reason: String = "",
    val submitting: Boolean = false,
    val error: String? = null,
    val success: String? = null
) {
    val selectedBalance: LeaveBalance?
        get() = balances.firstOrNull { it.leaveTypeId != null && it.leaveTypeId == selectedType?.leaveTypeId }

    /** Calendar days requested (the server is authoritative and applies its own rules). */
    val requestedDays: Double?
        get() {
            val from = fromDate ?: return null
            val to = toDate ?: return null
            if (to.isBefore(from)) return null
            return if (halfDay) 0.5 else (to.toEpochDay() - from.toEpochDay() + 1).toDouble()
        }

    val canSubmit: Boolean
        get() = selectedType != null && fromDate != null && toDate != null && requestedDays != null &&
            reason.trim().length >= 5 && !submitting
}
