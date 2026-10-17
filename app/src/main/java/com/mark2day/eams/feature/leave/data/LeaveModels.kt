package com.mark2day.eams.feature.leave.data

import com.google.gson.annotations.SerializedName

data class LeaveType(
    @SerializedName("leave_type_id") val leaveTypeId: Long? = null,
    @SerializedName("code") val code: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("name_mr") val nameMr: String? = null,
    @SerializedName("annual_quota_days") val annualQuotaDays: Double? = null,
    @SerializedName("is_paid") val isPaid: Boolean? = null,
    @SerializedName("allow_half_day") val allowHalfDay: Boolean? = null,
    @SerializedName("requires_document") val requiresDocument: Boolean? = null,
    @SerializedName("min_notice_days") val minNoticeDays: Int? = null,
    @SerializedName("max_consecutive_days") val maxConsecutiveDays: Int? = null,
    /** `ANNUAL` or `REWARD` (API v1.1.0). */
    @SerializedName("balance_source") val balanceSource: String? = null
)

data class LeaveBalanceResponse(
    @SerializedName("year") val year: Int? = null,
    @SerializedName("balances") val balances: List<LeaveBalance>? = null
)

data class LeaveBalance(
    @SerializedName("leave_type_id") val leaveTypeId: Long? = null,
    @SerializedName("code") val code: String? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("opening_days") val openingDays: Double? = null,
    @SerializedName("used_days") val usedDays: Double? = null,
    @SerializedName("pending_days") val pendingDays: Double? = null,
    @SerializedName("balance_days") val balanceDays: Double? = null
)

data class LeaveApplyRequest(
    @SerializedName("leave_type_id") val leaveTypeId: Long,
    @SerializedName("from_date") val fromDate: String,
    @SerializedName("to_date") val toDate: String,
    @SerializedName("is_half_day") val isHalfDay: Boolean,
    @SerializedName("half_day_session") val halfDaySession: String?,
    @SerializedName("reason") val reason: String
)

data class LeaveApplyResult(
    @SerializedName("leave_id") val leaveId: Long? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("total_days") val totalDays: Double? = null
)

data class LeaveItem(
    @SerializedName("leave_id") val leaveId: Long? = null,
    @SerializedName("leave_type") val leaveType: String? = null,
    @SerializedName("code") val code: String? = null,
    @SerializedName("from_date") val fromDate: String? = null,
    @SerializedName("to_date") val toDate: String? = null,
    @SerializedName("total_days") val totalDays: Double? = null,
    @SerializedName("is_half_day") val isHalfDay: Boolean? = null,
    /** `PENDING`, `APPROVED`, `REJECTED` or `CANCELLED`. */
    @SerializedName("status") val status: String? = null,
    @SerializedName("reason") val reason: String? = null,
    @SerializedName("applied_at") val appliedAt: String? = null,
    @SerializedName("decided_at") val decidedAt: String? = null,
    @SerializedName("decision_remarks") val decisionRemarks: String? = null
)

data class LeaveCancelRequest(
    @SerializedName("reason") val reason: String?
)
