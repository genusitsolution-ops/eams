package com.mark2day.eams.feature.notices.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mark2day.eams.core.ui.EmptyState
import com.mark2day.eams.core.ui.ErrorState
import com.mark2day.eams.core.ui.LoadingState
import com.mark2day.eams.core.ui.PagedState
import com.mark2day.eams.core.ui.TealScreen
import com.mark2day.eams.core.util.TimeUtils
import com.mark2day.eams.feature.dashboard.presentation.PagingFooter
import com.mark2day.eams.feature.leave.presentation.SegmentedTabs
import com.mark2day.eams.feature.notices.data.NoticeItem
import com.mark2day.eams.feature.notices.data.NoticeType
import com.mark2day.eams.feature.notices.data.NotificationItem

/** Notices & News (A-15). Content arrives in Marathi or English per the device language. */
@Composable
fun NoticesScreen(viewModel: NoticesViewModel, onBack: () -> Unit) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val type = if (selectedTab == 0) NoticeType.NOTICE else NoticeType.NEWS
    val notices by viewModel.notices.collectAsState()
    val news by viewModel.news.collectAsState()
    val detail by viewModel.detail.collectAsState()
    val state = if (selectedTab == 0) notices else news

    LaunchedEffect(type) { if (!state.loadedOnce) viewModel.refresh(type) }

    TealScreen(
        title = "Notices & News",
        onBack = onBack,
        applyStatusBarPadding = false,
        actions = {
            IconButton(onClick = { viewModel.refresh(type) }, enabled = !state.loading) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
            }
        }
    ) {
        SegmentedTabs(titles = listOf("Notices", "News"), selected = selectedTab, onSelect = { selectedTab = it })
        Spacer(modifier = Modifier.height(20.dp))
        NoticeList(
            state = state,
            onRefresh = { viewModel.refresh(type) },
            onLoadMore = { viewModel.loadMore(type) },
            onOpen = { it.noticeId?.let(viewModel::open) }
        )
    }

    detail?.let { d ->
        NoticeDetailDialog(
            state = d,
            onAcknowledge = viewModel::acknowledge,
            onDismiss = viewModel::closeDetail
        )
    }
}

@Composable
private fun NoticeList(
    state: PagedState<NoticeItem>,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onOpen: (NoticeItem) -> Unit
) {
    when {
        state.isInitialLoading -> LoadingState()
        state.error != null && state.items.isEmpty() -> ErrorState(message = state.error ?: "", onRetry = onRefresh)
        state.isEmpty -> EmptyState(icon = Icons.Default.Campaign, title = "Nothing published yet")
        else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(state.items, key = { it.noticeId ?: it.hashCode().toLong() }) { notice ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpen(notice) },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(
                                if (notice.isPinned == true) Icons.Default.PushPin else Icons.Default.Info,
                                contentDescription = null,
                                tint = Color(0xFF00B0FF),
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(
                                    text = notice.title ?: "Notice",
                                    color = Color.Black,
                                    fontWeight = if (notice.isRead == true) FontWeight.Medium else FontWeight.Bold,
                                    fontSize = 15.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = TimeUtils.formatIsoDateTime(notice.publishedAt),
                                    color = Color.Gray,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        if (notice.isRead != true) {
                            Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFFFEBEE)) {
                                Text(
                                    text = "New",
                                    color = Color(0xFFD32F2F),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
            item { PagingFooter(state = state, onLoadMore = onLoadMore) }
        }
    }
}

@Composable
private fun NoticeDetailDialog(state: NoticeDetailState, onAcknowledge: () -> Unit, onDismiss: () -> Unit) {
    val d = state.detail
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(d?.title ?: if (state.loading) "Loading…" else "Notice") },
        text = {
            Column(modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState())) {
                when {
                    state.loading -> LoadingState()
                    d != null -> {
                        Text(TimeUtils.formatIsoDateTime(d.publishedAt), color = Color.Gray, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(d.body ?: d.summary ?: "", fontSize = 14.sp, lineHeight = 20.sp)
                        if (state.acknowledged) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("Acknowledged", color = Color(0xFF2E7D32), fontWeight = FontWeight.Bold)
                        }
                    }
                }
                state.error?.let {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(it, color = Color(0xFFD32F2F), fontSize = 13.sp)
                }
            }
        },
        confirmButton = {
            if (d?.requiresAck == true && !state.acknowledged) {
                TextButton(onClick = onAcknowledge, enabled = !state.acknowledging) {
                    Text(if (state.acknowledging) "Acknowledging…" else "Acknowledge")
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        },
        dismissButton = {
            if (d?.requiresAck == true && !state.acknowledged) {
                TextButton(onClick = onDismiss) { Text("Later") }
            }
        }
    )
}

/** Notifications (A-17). */
@Composable
fun NotificationsScreen(viewModel: NotificationsViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val markingAll by viewModel.markingAll.collectAsState()
    LaunchedEffect(Unit) { viewModel.refresh() }

    TealScreen(
        title = "Notifications",
        onBack = onBack,
        applyStatusBarPadding = false,
        actions = {
            IconButton(onClick = viewModel::markAllRead, enabled = !markingAll && state.items.any { it.isRead != true }) {
                Icon(Icons.Default.DoneAll, contentDescription = "Mark all as read", tint = Color.White)
            }
        }
    ) {
        when {
            state.isInitialLoading -> LoadingState()
            state.error != null && state.items.isEmpty() -> ErrorState(message = state.error ?: "", onRetry = viewModel::refresh)
            state.isEmpty -> EmptyState(icon = Icons.Default.NotificationsNone, title = "No notifications")
            else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(state.items, key = { it.notificationId ?: it.hashCode().toLong() }) { n -> NotificationRow(n) }
                item { PagingFooter(state = state, onLoadMore = viewModel::loadMore) }
            }
        }
    }
}

@Composable
private fun NotificationRow(n: NotificationItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = if (n.isRead == true) Color(0xFFF8F9FA) else Color(0xFFE1F5FE))
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            Icon(Icons.Default.Notifications, contentDescription = null, tint = Color(0xFF00B0FF), modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(n.title ?: "Notification", fontWeight = if (n.isRead == true) FontWeight.Medium else FontWeight.Bold, color = Color.Black)
                n.body?.takeIf { it.isNotBlank() }?.let { Text(it, color = Color(0xFF444444), fontSize = 13.sp) }
                Spacer(modifier = Modifier.height(4.dp))
                Text(TimeUtils.formatIsoDateTime(n.createdAt), color = Color.Gray, fontSize = 11.sp)
            }
        }
    }
}
