package com.mark2day.eams.feature.notices.data

import com.google.gson.JsonElement
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.ApiService
import com.mark2day.eams.core.network.CountResponse
import com.mark2day.eams.core.network.Paginated
import com.mark2day.eams.core.network.safeApiCall
import javax.inject.Inject
import javax.inject.Singleton

/** Notices / news (served in Marathi or English per Accept-Language) and in-app notifications. */
@Singleton
class NoticeRepository @Inject constructor(private val api: ApiService) {
    suspend fun notices(type: String, page: Int): ApiResult<Paginated<NoticeItem>> =
        safeApiCall { api.notices(type, page) }

    suspend fun detail(noticeId: Long): ApiResult<NoticeDetail> = safeApiCall { api.noticeDetail(noticeId) }

    suspend fun markRead(noticeId: Long, acknowledge: Boolean): ApiResult<JsonElement> =
        safeApiCall { api.markNoticeRead(noticeId, NoticeReadRequest(acknowledge)) }

    suspend fun notifications(page: Int): ApiResult<Paginated<NotificationItem>> =
        safeApiCall { api.notifications(page) }

    suspend fun unreadNotifications(): ApiResult<CountResponse> = safeApiCall { api.notificationsUnread() }

    suspend fun markAllNotificationsRead(): ApiResult<JsonElement> = safeApiCall { api.markAllNotificationsRead() }
}
