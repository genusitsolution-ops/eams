package com.mark2day.eams.feature.dashboard.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mark2day.eams.core.ui.EmptyState
import com.mark2day.eams.core.ui.ErrorState
import com.mark2day.eams.core.ui.LoadingState
import com.mark2day.eams.core.ui.PagedState
import com.mark2day.eams.core.ui.StatusChip
import com.mark2day.eams.core.ui.TealScreen
import com.mark2day.eams.core.ui.prettyStatus
import com.mark2day.eams.core.ui.statusColors
import com.mark2day.eams.core.util.TimeUtils
import com.mark2day.eams.feature.attendance.model.AttendanceHistoryItem

/** Attendance History tab (A-11). */
@Composable
fun HistoryScreen(
    state: PagedState<AttendanceHistoryItem>,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onBack: (() -> Unit)? = null
) {
    // Re-fetch each time the tab is opened so a punch made elsewhere shows up.
    LaunchedEffect(Unit) { onRefresh() }

    TealScreen(
        title = "Attendance History",
        onBack = onBack,
        applyStatusBarPadding = false,
        actions = {
            IconButton(onClick = onRefresh, enabled = !state.loading) {
                Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
            }
        }
    ) {
        Text(text = "Recent Attendance", color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(12.dp))
        when {
            state.isInitialLoading -> LoadingState()
            state.error != null && state.items.isEmpty() -> ErrorState(message = state.error ?: "", onRetry = onRefresh)
            state.isEmpty -> EmptyState(
                icon = Icons.Default.EventBusy,
                title = "No attendance yet",
                subtitle = "Your check-ins will appear here."
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.items, key = { it.attendanceId ?: it.hashCode().toLong() }) { item ->
                    HistoryRow(item)
                }
                item {
                    PagingFooter(state = state, onLoadMore = onLoadMore)
                }
            }
        }
    }
}

@Composable
private fun HistoryRow(item: AttendanceHistoryItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = TimeUtils.formatDateShort(item.date), fontWeight = FontWeight.Bold, color = Color.Black)
                Text(
                    text = "In: ${item.checkInTimeLocal ?: "--"} | Out: ${item.checkOutTimeLocal ?: "--"}",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
                val extra = buildList {
                    item.netMinutes?.takeIf { it > 0 }?.let { add("Worked ${TimeUtils.minutesToHours(it)}") }
                    if (item.isLate == true) add("Late ${item.lateByMinutes ?: 0} min")
                    if (item.isCorrected == true) add("Corrected")
                    item.checkInMethod?.let { add(if (it == "QR") "QR" else "Face") }
                }
                if (extra.isNotEmpty()) {
                    Text(text = extra.joinToString("  •  "), color = Color.Gray, fontSize = 11.sp)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                val (fg, bg) = statusColors(item.status)
                StatusChip(text = prettyStatus(item.status), color = fg, container = bg)
                item.verificationStatus?.takeIf { it != "VERIFIED" }?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = prettyStatus(it), color = Color(0xFFE65100), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
fun <T> PagingFooter(state: PagedState<T>, onLoadMore: () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) {
        when {
            state.loading -> CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
            state.error != null -> TextButton(onClick = onLoadMore) { Text("Could not load more. Retry") }
            state.hasMore -> TextButton(onClick = onLoadMore) { Text("Load more") }
            else -> Spacer(modifier = Modifier.height(8.dp))
        }
    }
}
