package com.mark2day.eams.feature.notices.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.ui.Pager
import com.mark2day.eams.feature.notices.data.NoticeDetail
import com.mark2day.eams.feature.notices.data.NoticeItem
import com.mark2day.eams.feature.notices.data.NoticeRepository
import com.mark2day.eams.feature.notices.data.NoticeType
import com.mark2day.eams.feature.notices.data.NotificationItem
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class NoticeDetailState(
    val loading: Boolean = false,
    val detail: NoticeDetail? = null,
    val error: String? = null,
    val acknowledging: Boolean = false,
    val acknowledged: Boolean = false
)

/** Notices & News (A-15 / A-16): lists per type, detail, mark-read and acknowledge. */
@HiltViewModel
class NoticesViewModel @Inject constructor(
    private val repository: NoticeRepository
) : ViewModel() {
    private val noticePager = Pager<NoticeItem>(viewModelScope) { page -> repository.notices(NoticeType.NOTICE, page) }
    private val newsPager = Pager<NoticeItem>(viewModelScope) { page -> repository.notices(NoticeType.NEWS, page) }
    val notices = noticePager.state
    val news = newsPager.state

    private val _detail = MutableStateFlow<NoticeDetailState?>(null)
    val detail = _detail.asStateFlow()

    fun refresh(type: String) = if (type == NoticeType.NEWS) newsPager.refresh() else noticePager.refresh()
    fun loadMore(type: String) = if (type == NoticeType.NEWS) newsPager.loadMore() else noticePager.loadMore()

    fun open(noticeId: Long) {
        _detail.value = NoticeDetailState(loading = true)
        viewModelScope.launch {
            when (val r = repository.detail(noticeId)) {
                is ApiResult.Success -> {
                    _detail.value = NoticeDetailState(detail = r.data)
                    if (r.data?.isRead != true) {
                        repository.markRead(noticeId, acknowledge = false)
                    }
                }
                is ApiResult.Failure -> _detail.value = NoticeDetailState(error = r.error.userMessage())
            }
        }
    }

    fun acknowledge() {
        val id = _detail.value?.detail?.noticeId ?: return
        _detail.update { it?.copy(acknowledging = true, error = null) }
        viewModelScope.launch {
            when (val r = repository.markRead(id, acknowledge = true)) {
                is ApiResult.Success -> _detail.update { it?.copy(acknowledging = false, acknowledged = true) }
                is ApiResult.Failure -> _detail.update { it?.copy(acknowledging = false, error = r.error.userMessage()) }
            }
        }
    }

    fun closeDetail() {
        _detail.value = null
        // Read state changed; refresh lists so the "New" badge disappears.
        noticePager.refresh()
        newsPager.refresh()
    }
}

/** Notifications (A-17): `GET /notifications`, mark all read. */
@HiltViewModel
class NotificationsViewModel @Inject constructor(
    private val repository: NoticeRepository
) : ViewModel() {
    private val pager = Pager<NotificationItem>(viewModelScope) { page -> repository.notifications(page) }
    val state = pager.state

    private val _markingAll = MutableStateFlow(false)
    val markingAll = _markingAll.asStateFlow()

    fun refresh() = pager.refresh()
    fun loadMore() = pager.loadMore()

    fun markAllRead() {
        if (_markingAll.value) return
        _markingAll.value = true
        viewModelScope.launch {
            repository.markAllNotificationsRead()
            _markingAll.value = false
            pager.refresh()
        }
    }
}
