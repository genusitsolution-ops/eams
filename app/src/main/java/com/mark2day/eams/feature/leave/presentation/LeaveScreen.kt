package com.mark2day.eams.feature.leave.presentation

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mark2day.eams.core.ui.BannerKind
import com.mark2day.eams.core.ui.EmptyState
import com.mark2day.eams.core.ui.ErrorState
import com.mark2day.eams.core.ui.GradientButton
import com.mark2day.eams.core.ui.LoadingState
import com.mark2day.eams.core.ui.MessageBanner
import com.mark2day.eams.core.ui.PagedState
import com.mark2day.eams.core.ui.StatusChip
import com.mark2day.eams.core.ui.TealScreen
import com.mark2day.eams.core.ui.prettyStatus
import com.mark2day.eams.core.ui.statusColors
import com.mark2day.eams.core.util.TimeUtils
import com.mark2day.eams.feature.dashboard.presentation.PagingFooter
import com.mark2day.eams.feature.leave.data.LeaveItem
import java.time.LocalDate
import java.time.ZoneId

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color(0xFFF8F9FA),
    unfocusedContainerColor = Color(0xFFF8F9FA),
    disabledContainerColor = Color(0xFFF8F9FA),
    focusedBorderColor = Color(0xFF00E5FF),
    unfocusedBorderColor = Color(0xFFE0E0E0),
    disabledBorderColor = Color(0xFFE0E0E0),
    disabledTextColor = Color.Black,
    disabledTrailingIconColor = Color.Gray,
    focusedTextColor = Color.Black,
    unfocusedTextColor = Color.Black
)

/** Leave tab: Apply Leave (A-13) and My Leaves (A-14). */
@Composable
fun LeaveScreen(
    viewModel: LeaveViewModel,
    selectedSubTab: Int,
    onSubTabChange: (Int) -> Unit
) {
    val form by viewModel.form.collectAsState()
    val history by viewModel.history.collectAsState()
    val cancelling by viewModel.cancelling.collectAsState()
    val historyMessage by viewModel.historyMessage.collectAsState()

    LaunchedEffect(Unit) { viewModel.loadSetup() }
    LaunchedEffect(selectedSubTab) { if (selectedSubTab == 1 && !history.loadedOnce) viewModel.refreshHistory() }

    TealScreen(
        title = if (selectedSubTab == 0) "Apply Leave" else "My Leaves",
        applyStatusBarPadding = false,
        actions = {
            if (selectedSubTab == 1) {
                IconButton(onClick = viewModel::refreshHistory, enabled = !history.loading) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                }
            }
        }
    ) {
        SegmentedTabs(
            titles = listOf("Apply", "My Leaves"),
            selected = selectedSubTab,
            onSelect = onSubTabChange
        )
        Spacer(modifier = Modifier.height(16.dp))
        if (selectedSubTab == 0) {
            ApplyLeaveForm(form = form, viewModel = viewModel)
        } else {
            LeaveHistoryList(
                state = history,
                cancellingId = cancelling,
                message = historyMessage,
                onRefresh = viewModel::refreshHistory,
                onLoadMore = viewModel::loadMoreHistory,
                onCancel = viewModel::cancel
            )
        }
    }
}

@Composable
fun SegmentedTabs(titles: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF0F4F8), RoundedCornerShape(24.dp))
            .padding(4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        titles.forEachIndexed { index, title ->
            val isSelected = selected == index
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isSelected) Color(0xFF00B0FF) else Color.Transparent)
                    .clickable { onSelect(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    color = if (isSelected) Color.White else Color.Gray,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }
        }
    }
}

@Composable
private fun ApplyLeaveForm(form: LeaveFormState, viewModel: LeaveViewModel) {
    val context = LocalContext.current
    var typeMenuOpen by remember { mutableStateOf(false) }

    fun pickDate(initial: LocalDate?, minDate: LocalDate?, onPicked: (LocalDate) -> Unit) {
        val start = initial ?: minDate ?: LocalDate.now()
        DatePickerDialog(
            context,
            { _, year, month, day -> onPicked(LocalDate.of(year, month + 1, day)) },
            start.year, start.monthValue - 1, start.dayOfMonth
        ).apply {
            minDate?.let { datePicker.minDate = it.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() }
        }.show()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        when {
            form.loadingSetup && form.types.isEmpty() -> {
                LoadingState(label = "Loading leave types…")
                return@Column
            }
            form.setupError != null && form.types.isEmpty() -> {
                ErrorState(message = form.setupError ?: "", onRetry = { viewModel.loadSetup(force = true) })
                return@Column
            }
            form.types.isEmpty() -> {
                EmptyState(icon = Icons.Default.EventAvailable, title = "No leave types available", subtitle = "Please contact HR.")
                return@Column
            }
        }

        form.success?.let {
            MessageBanner(text = it, kind = BannerKind.Success)
            Spacer(modifier = Modifier.height(12.dp))
        }

        Text(text = "Leave Type", color = Color(0xFF666666), fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))
        Box {
            OutlinedTextField(
                value = form.selectedType?.name ?: "Select Leave Type",
                onValueChange = {},
                readOnly = true,
                enabled = false,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                trailingIcon = { Icon(Icons.Default.ArrowDropDown, contentDescription = null) },
                colors = fieldColors()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { typeMenuOpen = true }
            )
            DropdownMenu(expanded = typeMenuOpen, onDismissRequest = { typeMenuOpen = false }) {
                form.types.forEach { type ->
                    val bal = form.balances.firstOrNull { it.leaveTypeId == type.leaveTypeId }
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(type.name ?: type.code ?: "Leave", fontWeight = FontWeight.SemiBold)
                                val sub = buildList {
                                    bal?.balanceDays?.let { add("${formatDays(it)} day(s) available") }
                                    if (type.balanceSource == "REWARD") add("Reward leave")
                                    if (type.isPaid == false) add("Unpaid")
                                }
                                if (sub.isNotEmpty()) Text(sub.joinToString(" • "), fontSize = 12.sp, color = Color.Gray)
                            }
                        },
                        onClick = {
                            typeMenuOpen = false
                            viewModel.selectType(type)
                        }
                    )
                }
            }
        }
        form.selectedType?.let { type ->
            val notes = buildList {
                form.selectedBalance?.let { b ->
                    add("Balance: ${formatDays(b.balanceDays ?: 0.0)} day(s)" +
                        (b.pendingDays?.takeIf { it > 0 }?.let { " (${formatDays(it)} pending)" } ?: ""))
                }
                type.minNoticeDays?.takeIf { it > 0 }?.let { add("$it day(s) notice required") }
                type.maxConsecutiveDays?.let { add("Max $it consecutive day(s)") }
            }
            if (notes.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = notes.joinToString("  •  "), color = Color.Gray, fontSize = 12.sp)
            }
        }

        if (form.selectedType?.allowHalfDay == true) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = form.halfDay, onCheckedChange = viewModel::setHalfDay)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Half day", color = Color.Black)
            }
            if (form.halfDay) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    listOf("FIRST" to "First half", "SECOND" to "Second half").forEach { (code, label) ->
                        RadioButton(
                            selected = form.halfDaySession == code,
                            onClick = { viewModel.setSession(code) }
                        )
                        Text(label, fontSize = 13.sp, color = Color.Black)
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            DateField(
                label = "From Date",
                value = form.fromDate,
                modifier = Modifier.weight(1f),
                onClick = { pickDate(form.fromDate, LocalDate.now(), viewModel::setFrom) }
            )
            DateField(
                label = "To Date",
                value = form.toDate,
                modifier = Modifier.weight(1f),
                enabled = !form.halfDay,
                onClick = { pickDate(form.toDate ?: form.fromDate, form.fromDate ?: LocalDate.now(), viewModel::setTo) }
            )
        }
        form.requestedDays?.let {
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = "${formatDays(it)} day(s) requested", color = Color.Gray, fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(text = "Reason", color = Color(0xFF666666), fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = form.reason,
            onValueChange = viewModel::setReason,
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp),
            placeholder = { Text("Enter reason...", color = Color.Gray) },
            shape = RoundedCornerShape(12.dp),
            colors = fieldColors()
        )

        form.error?.let {
            Spacer(modifier = Modifier.height(12.dp))
            MessageBanner(text = it, kind = BannerKind.Error)
        }

        Spacer(modifier = Modifier.height(24.dp))
        GradientButton(
            text = "Submit",
            onClick = viewModel::submit,
            enabled = form.canSubmit,
            loading = form.submitting
        )
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun DateField(
    label: String,
    value: LocalDate?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Column(modifier = modifier) {
        Text(text = label, color = Color(0xFF666666), fontSize = 13.sp, fontWeight = FontWeight.Medium)
        Spacer(modifier = Modifier.height(8.dp))
        Box {
            OutlinedTextField(
                value = value?.let { TimeUtils.formatDate(it.toString()) } ?: "Select",
                onValueChange = {},
                readOnly = true,
                enabled = false,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                trailingIcon = { Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(18.dp)) },
                colors = fieldColors(),
                singleLine = true
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = enabled, onClick = onClick)
            )
        }
    }
}

@Composable
private fun LeaveHistoryList(
    state: PagedState<LeaveItem>,
    cancellingId: Long?,
    message: String?,
    onRefresh: () -> Unit,
    onLoadMore: () -> Unit,
    onCancel: (Long) -> Unit
) {
    var confirmId by remember { mutableStateOf<Long?>(null) }

    message?.let {
        MessageBanner(text = it, kind = BannerKind.Info)
        Spacer(modifier = Modifier.height(12.dp))
    }
    when {
        state.isInitialLoading -> LoadingState()
        state.error != null && state.items.isEmpty() -> ErrorState(message = state.error ?: "", onRetry = onRefresh)
        state.isEmpty -> EmptyState(icon = Icons.Default.EventAvailable, title = "No leave applications yet")
        else -> LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(state.items, key = { it.leaveId ?: it.hashCode().toLong() }) { leave ->
                LeaveRow(
                    leave = leave,
                    cancelling = cancellingId == leave.leaveId,
                    onCancel = { leave.leaveId?.let { id -> confirmId = id } }
                )
            }
            item { PagingFooter(state = state, onLoadMore = onLoadMore) }
        }
    }

    confirmId?.let { id ->
        AlertDialog(
            onDismissRequest = { confirmId = null },
            title = { Text("Cancel leave?") },
            text = { Text("This leave application will be cancelled.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmId = null
                    onCancel(id)
                }) { Text("Cancel Leave", color = Color(0xFFD32F2F)) }
            },
            dismissButton = { TextButton(onClick = { confirmId = null }) { Text("Keep") } }
        )
    }
}

@Composable
private fun LeaveRow(leave: LeaveItem, cancelling: Boolean, onCancel: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = leave.leaveType ?: leave.code ?: "Leave", fontWeight = FontWeight.Bold, color = Color.Black)
                val (fg, bg) = statusColors(leave.status)
                StatusChip(text = prettyStatus(leave.status), color = fg, container = bg)
            }
            Spacer(modifier = Modifier.height(4.dp))
            val range = if (leave.fromDate == leave.toDate) TimeUtils.formatDate(leave.fromDate)
            else "${TimeUtils.formatDate(leave.fromDate)} – ${TimeUtils.formatDate(leave.toDate)}"
            Text(
                text = range + (leave.totalDays?.let { "  •  ${formatDays(it)} day(s)" } ?: "") +
                    if (leave.isHalfDay == true) "  •  Half day" else "",
                color = Color.Gray,
                fontSize = 12.sp
            )
            leave.reason?.takeIf { it.isNotBlank() }?.let {
                Text(text = it, color = Color(0xFF444444), fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
            }
            leave.decisionRemarks?.takeIf { it.isNotBlank() }?.let {
                Text(text = "Remarks: $it", color = Color(0xFF01579B), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
            // The server decides what is cancellable (e.g. not approved leave that has started).
            val cancellable = leave.status == "PENDING" ||
                (leave.status == "APPROVED" && leave.fromDate?.let { runCatching { LocalDate.parse(it).isAfter(LocalDate.now()) }.getOrDefault(false) } == true)
            if (cancellable) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(onClick = onCancel, enabled = !cancelling, contentPadding = PaddingValues(0.dp)) {
                    Text(if (cancelling) "Cancelling…" else "Cancel", color = Color(0xFFD32F2F), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
