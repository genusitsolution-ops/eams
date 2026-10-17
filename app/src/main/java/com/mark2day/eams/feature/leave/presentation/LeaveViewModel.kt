package com.mark2day.eams.feature.leave.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.dataOrNull
import com.mark2day.eams.core.ui.Pager
import com.mark2day.eams.feature.leave.data.LeaveApplyRequest
import com.mark2day.eams.feature.leave.data.LeaveItem
import com.mark2day.eams.feature.leave.data.LeaveRepository
import com.mark2day.eams.feature.leave.data.LeaveType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

/** Apply Leave (A-13) and Leave History (A-14), including cancellation. */
@HiltViewModel
class LeaveViewModel @Inject constructor(
    private val repository: LeaveRepository
) : ViewModel() {
    private val _form = MutableStateFlow(LeaveFormState())
    val form = _form.asStateFlow()

    private val pager = Pager<LeaveItem>(viewModelScope) { page -> repository.history(page) }
    val history = pager.state

    private val _cancelling = MutableStateFlow<Long?>(null)
    val cancelling = _cancelling.asStateFlow()
    private val _historyMessage = MutableStateFlow<String?>(null)
    val historyMessage = _historyMessage.asStateFlow()

    fun loadSetup(force: Boolean = false) {
        val s = _form.value
        if (s.loadingSetup || (!force && s.types.isNotEmpty())) return
        _form.update { it.copy(loadingSetup = true, setupError = null) }
        viewModelScope.launch {
            val types = async { repository.types() }
            val balance = async { repository.balance() }
            val t = types.await()
            val b = balance.await()
            _form.update {
                val list = t.dataOrNull()?.items.orEmpty()
                it.copy(
                    loadingSetup = false,
                    types = list,
                    balances = b.dataOrNull()?.balances.orEmpty(),
                    selectedType = it.selectedType?.let { sel -> list.firstOrNull { x -> x.leaveTypeId == sel.leaveTypeId } },
                    setupError = (t as? ApiResult.Failure)?.error?.userMessage()
                )
            }
        }
    }

    fun selectType(type: LeaveType) = _form.update {
        it.copy(selectedType = type, halfDay = if (type.allowHalfDay == true) it.halfDay else false, error = null, success = null)
    }

    fun setFrom(date: LocalDate) = _form.update {
        val to = it.toDate?.takeIf { t -> !t.isBefore(date) } ?: date
        it.copy(fromDate = date, toDate = if (it.halfDay) date else to, error = null, success = null)
    }

    fun setTo(date: LocalDate) = _form.update {
        it.copy(toDate = date, fromDate = if (it.halfDay) date else it.fromDate, error = null, success = null)
    }

    fun setHalfDay(enabled: Boolean) = _form.update {
        it.copy(halfDay = enabled, toDate = if (enabled) it.fromDate else it.toDate, error = null)
    }

    fun setSession(session: String) = _form.update { it.copy(halfDaySession = session) }

    fun setReason(text: String) = _form.update { it.copy(reason = text.take(1000), error = null, success = null) }

    fun submit() {
        val s = _form.value
        val type = s.selectedType ?: return
        val typeId = type.leaveTypeId ?: return
        val from = s.fromDate ?: return
        val to = s.toDate ?: return
        if (to.isBefore(from)) {
            _form.update { it.copy(error = "To date cannot be before From date") }
            return
        }
        if (s.reason.trim().length < 5) {
            _form.update { it.copy(error = "Please enter a reason of at least 5 characters") }
            return
        }
        _form.update { it.copy(submitting = true, error = null, success = null) }
        viewModelScope.launch {
            val request = LeaveApplyRequest(
                leaveTypeId = typeId,
                fromDate = from.toString(),
                toDate = to.toString(),
                isHalfDay = s.halfDay,
                halfDaySession = if (s.halfDay) s.halfDaySession else null,
                reason = s.reason.trim()
            )
            when (val r = repository.apply(request)) {
                is ApiResult.Success -> {
                    _form.update {
                        LeaveFormState(
                            types = it.types,
                            balances = it.balances,
                            success = (r.message ?: "Leave application submitted") +
                                (r.data?.totalDays?.let { d -> " (${formatDays(d)} day(s), pending approval)" } ?: "")
                        )
                    }
                    loadSetup(force = true)
                    pager.refresh()
                }
                is ApiResult.Failure -> _form.update { it.copy(submitting = false, error = r.error.userMessage()) }
            }
        }
    }

    fun refreshHistory() = pager.refresh()
    fun loadMoreHistory() = pager.loadMore()

    fun cancel(leaveId: Long) {
        if (_cancelling.value != null) return
        _cancelling.value = leaveId
        _historyMessage.value = null
        viewModelScope.launch {
            val r = repository.cancel(leaveId, "Cancelled by employee from the mobile app")
            _cancelling.value = null
            _historyMessage.value = when (r) {
                is ApiResult.Success -> r.message ?: "Leave cancelled"
                is ApiResult.Failure -> r.error.userMessage()
            }
            pager.refresh()
            loadSetup(force = true)
        }
    }

    fun clearHistoryMessage() {
        _historyMessage.value = null
    }
}

fun formatDays(days: Double): String =
    if (days % 1.0 == 0.0) days.toInt().toString() else days.toString()
