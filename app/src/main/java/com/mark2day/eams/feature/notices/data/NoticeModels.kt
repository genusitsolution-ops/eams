package com.mark2day.eams.feature.notices.data

import com.google.gson.annotations.SerializedName

object NoticeType {
    const val NOTICE = "NOTICE"
    const val NEWS = "NEWS"
}

data class NoticeItem(
    @SerializedName("notice_id") val noticeId: Long? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("priority") val priority: String? = null,
    @SerializedName("is_pinned") val isPinned: Boolean? = null,
    @SerializedName("requires_ack") val requiresAck: Boolean? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("summary") val summary: String? = null,
    @SerializedName("locale") val locale: String? = null,
    @SerializedName("published_at") val publishedAt: String? = null,
    @SerializedName("is_read") val isRead: Boolean? = null
)

data class NoticeDetail(
    @SerializedName("notice_id") val noticeId: Long? = null,
    @SerializedName("type") val type: String? = null,
    @SerializedName("category") val category: String? = null,
    @SerializedName("priority") val priority: String? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("summary") val summary: String? = null,
    @SerializedName("body") val body: String? = null,
    @SerializedName("requires_ack") val requiresAck: Boolean? = null,
    @SerializedName("published_at") val publishedAt: String? = null,
    @SerializedName("expires_at") val expiresAt: String? = null,
    @SerializedName("is_read") val isRead: Boolean? = null
)

data class NoticeReadRequest(
    @SerializedName("acknowledge") val acknowledge: Boolean
)

data class NotificationItem(
    @SerializedName("notification_id") val notificationId: Long? = null,
    @SerializedName("title") val title: String? = null,
    @SerializedName("body") val body: String? = null,
    @SerializedName("entity_type") val entityType: String? = null,
    @SerializedName("priority") val priority: String? = null,
    @SerializedName("is_read") val isRead: Boolean? = null,
    @SerializedName("created_at") val createdAt: String? = null
)
