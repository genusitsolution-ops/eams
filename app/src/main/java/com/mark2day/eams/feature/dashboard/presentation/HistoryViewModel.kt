package com.mark2day.eams.feature.dashboard.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mark2day.eams.core.ui.Pager
import com.mark2day.eams.feature.attendance.data.AttendanceRepository
import com.mark2day.eams.feature.attendance.model.AttendanceHistoryItem
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

/** Attendance History (A-11): `GET /attendance/history`, newest first, paged. */
@HiltViewModel
class HistoryViewModel @Inject constructor(
    repository: AttendanceRepository
) : ViewModel() {
    private val pager = Pager<AttendanceHistoryItem>(viewModelScope) { page -> repository.history(page) }
    val state = pager.state

    fun refresh() = pager.refresh()
    fun loadMore() = pager.loadMore()
}
