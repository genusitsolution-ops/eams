package com.mark2day.eams.feature.leave.data

import com.google.gson.JsonElement
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.ApiService
import com.mark2day.eams.core.network.ItemList
import com.mark2day.eams.core.network.Paginated
import com.mark2day.eams.core.network.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

/** Leave types, balances, application, history and cancellation (`/leave` endpoints). */
@Singleton
class LeaveRepository @Inject constructor(private val api: ApiService) {
    suspend fun types(): ApiResult<ItemList<LeaveType>> = safeApiCall { api.leaveTypes() }

    suspend fun balance(): ApiResult<LeaveBalanceResponse> = safeApiCall { api.leaveBalance() }

    suspend fun apply(request: LeaveApplyRequest): ApiResult<LeaveApplyResult> = safeApiCall { api.applyLeave(request) }

    suspend fun history(page: Int): ApiResult<Paginated<LeaveItem>> = safeApiCall { api.leaveHistory(page) }

    suspend fun cancel(leaveId: Long, reason: String?): ApiResult<JsonElement> =
        safeApiCall { api.cancelLeave(leaveId, LeaveCancelRequest(reason)) }
}
