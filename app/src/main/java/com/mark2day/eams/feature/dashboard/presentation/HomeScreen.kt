package com.mark2day.eams.feature.dashboard.presentation

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mark2day.eams.core.location.tracking.TrackingPhase
import com.mark2day.eams.core.theme.DashboardBgGradient
import com.mark2day.eams.core.theme.ErrorContainer
import com.mark2day.eams.core.theme.ErrorRed
import com.mark2day.eams.core.theme.SuccessContainer
import com.mark2day.eams.core.theme.SuccessDark
import com.mark2day.eams.core.theme.TextMuted
import com.mark2day.eams.core.theme.WarningAmber
import com.mark2day.eams.core.theme.WarningContainer
import com.mark2day.eams.core.ui.AnimatedBanner
import com.mark2day.eams.core.ui.BannerKind
import com.mark2day.eams.core.ui.GradientButton
import com.mark2day.eams.core.ui.MotionTokens
import com.mark2day.eams.core.ui.SecondaryButton
import com.mark2day.eams.core.ui.SkeletonBlock
import com.mark2day.eams.core.ui.StatusChip
import com.mark2day.eams.core.ui.pressScale
import com.mark2day.eams.core.ui.prettyStatus
import com.mark2day.eams.core.ui.statusColors
import com.mark2day.eams.core.util.TimeUtils
import com.mark2day.eams.feature.attendance.model.ActionKind
import com.mark2day.eams.feature.attendance.model.ActionTone
import com.mark2day.eams.feature.attendance.model.ShiftState
import com.mark2day.eams.feature.attendance.model.ShiftWindow

@Composable
fun HomeScreen(
    state: HomeUiState,
    onMarkAttendance: () -> Unit,
    onStartBreak: (String) -> Unit,
    onEndBreak: () -> Unit,
    onNavigateToLeave: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToNotices: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onRefresh: () -> Unit,
    locationPermissionGranted: Boolean = true,
    onRequestLocationPermission: () -> Unit = {}
) {
    var showBreakPicker by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DashboardBgGradient)
    ) {
        // Background abstract glowing waves
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height
            val path1 = Path().apply {
                moveTo(0f, height * 0.78f)
                cubicTo(width * 0.3f, height * 0.72f, width * 0.7f, height * 0.88f, width, height * 0.75f)
                lineTo(width, height)
                lineTo(0f, height)
                close()
            }
            drawPath(
                path = path1,
                brush = Brush.verticalGradient(colors = listOf(Color(0x2200E5FF), Color(0x5500838F)))
            )
        }

        Column(modifier = Modifier.fillMaxSize()) {
            Spacer(modifier = Modifier.height(8.dp))
            // Header on Dark Teal Background
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // v1.2.0 — profile photo (or default avatar); tap opens the profile
                IconButton(onClick = onNavigateToProfile, modifier = Modifier.size(52.dp)) {
                    com.mark2day.eams.core.ui.EmployeeAvatar(
                        photo = state.photo,
                        name = state.profile?.fullName ?: state.cachedName,
                        size = 46.dp
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val name = (state.profile?.fullName ?: state.cachedName)?.substringBefore(' ')
                    Text(
                        text = if (name.isNullOrBlank()) "Hello ✌️" else "Hello $name ✌️",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = state.profile?.designation ?: "Employee",
                        color = Color(0xFF80DEEA),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                IconButton(
                    onClick = onRefresh,
                    enabled = !state.loading
                ) {
                    if (state.loading) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = Color.White)
                    }
                }
                BadgedBox(
                    badge = {
                        if (state.unreadNotifications > 0) {
                            Badge { Text(if (state.unreadNotifications > 99) "99+" else state.unreadNotifications.toString()) }
                        }
                    }
                ) {
                    IconButton(
                        onClick = onNavigateToNotifications,
                        modifier = Modifier
                            .background(Color(0x2200E5FF), CircleShape)
                            .border(1.dp, Color(0xFF00E5FF), CircleShape)
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = Color.White)
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = Color.White,
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(20.dp)
                ) {
                    // Errors keep the last confirmed server state on screen; they never replace it.
                    AnimatedBanner(
                        text = state.error?.let { if (state.loadedOnce) "$it Showing the last status received." else it },
                        kind = if (state.loadedOnce) BannerKind.Warning else BannerKind.Error
                    )
                    if (state.error != null) Spacer(modifier = Modifier.height(12.dp))

                    if (!state.loadedOnce && state.loading) {
                        TodayCardSkeleton()
                    } else {
                        TodayCard(state)
                    }

                    state.status?.shiftWindow?.let { sw ->
                        if (sw.shift != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            ShiftCard(sw)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Main action: the server's next_action and shift_window decide; the
                    // punch endpoints re-check everything anyway.
                    val action = state.actionState
                    val options = state.modeOptions
                    val anyAvailable = options.any { it.available }
                    val actionable = action.kind == ActionKind.CHECK_IN || action.kind == ActionKind.CHECK_OUT
                    GradientButton(
                        text = action.buttonLabel,
                        onClick = onMarkAttendance,
                        loading = action.kind == ActionKind.LOADING && state.loading,
                        enabled = actionable && action.enabled && anyAvailable && !state.loading
                    )
                    val note = when {
                        !actionable || !action.enabled -> action.note
                        state.status != null && !anyAvailable ->
                            options.firstNotNullOfOrNull { it.reason } ?: "Attendance is not available right now"
                        else -> action.note
                    }
                    val noteTone = if (actionable && action.enabled && !anyAvailable) ActionTone.WARNING else action.tone
                    AnimatedContent(
                        targetState = note to noteTone,
                        transitionSpec = { fadeIn(tween(MotionTokens.MEDIUM)) togetherWith fadeOut(tween(MotionTokens.SHORT)) },
                        label = "actionNote"
                    ) { (text, tone) ->
                        if (text != null) {
                            Text(
                                text = text,
                                color = when (tone) {
                                    ActionTone.ERROR -> ErrorRed
                                    ActionTone.WARNING -> WarningAmber
                                    ActionTone.OK -> SuccessDark
                                    ActionTone.NEUTRAL -> TextMuted
                                },
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .semantics { liveRegion = LiveRegionMode.Polite }
                            )
                        } else {
                            Spacer(modifier = Modifier.height(0.dp))
                        }
                    }

                    // Breaks (A-10): only inside an open session the server still lets you check out of
                    AnimatedVisibility(visible = state.breaksAvailable) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            val open = state.today?.openBreak
                            if (open != null) {
                                SecondaryButton(
                                    text = "End ${prettyStatus(open.type)} Break" +
                                        (TimeUtils.formatIsoTime(open.startedAt)?.let { " (since $it)" } ?: ""),
                                    onClick = onEndBreak,
                                    enabled = !state.breakBusy
                                )
                            } else {
                                SecondaryButton(text = "Start Break", onClick = { showBreakPicker = true }, enabled = !state.breakBusy)
                            }
                        }
                    }
                    if (state.breakMessage != null || state.breakError != null) Spacer(modifier = Modifier.height(8.dp))
                    AnimatedBanner(text = state.breakMessage, kind = BannerKind.Success)
                    AnimatedBanner(text = state.breakError, kind = BannerKind.Error)

                    // Periodic location status while on duty
                    AnimatedVisibility(visible = state.onDuty) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            TrackingCard(
                                state = state,
                                permissionGranted = locationPermissionGranted,
                                onRequestPermission = onRequestLocationPermission
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Grid Menu
                    val gridItems = listOf(
                        Triple("Attendance History", Icons.Default.Assessment, onNavigateToHistory),
                        Triple("Apply Leave", Icons.Default.DateRange, onNavigateToLeave),
                        Triple("Notices & News", Icons.AutoMirrored.Filled.Article, onNavigateToNotices),
                        Triple("Profile", Icons.Default.Person, onNavigateToProfile)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        for (i in gridItems.indices step 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                DashboardShortcutCard(
                                    title = gridItems[i].first,
                                    icon = gridItems[i].second,
                                    modifier = Modifier.weight(1f),
                                    onClick = gridItems[i].third
                                )
                                if (i + 1 < gridItems.size) {
                                    DashboardShortcutCard(
                                        title = gridItems[i + 1].first,
                                        icon = gridItems[i + 1].second,
                                        modifier = Modifier.weight(1f),
                                        onClick = gridItems[i + 1].third
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBreakPicker) {
        BreakTypeDialog(
            onDismiss = { showBreakPicker = false },
            onSelect = { type ->
                showBreakPicker = false
                onStartBreak(type)
            }
        )
    }
}

@Composable
private fun TodayCard(state: HomeUiState) {
    val today = state.today
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Today's Attendance", color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.semantics { heading() }
                )
                AnimatedContent(
                    targetState = today?.status,
                    transitionSpec = { fadeIn(tween(MotionTokens.MEDIUM)) togetherWith fadeOut(tween(MotionTokens.SHORT)) },
                    label = "todayStatus"
                ) { status ->
                    if (status != null) {
                        val (fg, bg) = statusColors(status)
                        StatusChip(text = prettyStatus(status), color = fg, container = bg)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "Checked In", color = Color.Gray, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = today?.checkInTimeLocal ?: "--",
                        color = if (today?.checkInTimeLocal != null) Color(0xFF2E7D32) else Color.Black,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "Check Out", color = Color.Gray, fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = today?.checkOutTimeLocal ?: "--", color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
            val details = buildList {
                if (today?.isLate == true) add("Late by ${today?.lateByMinutes ?: 0} min")
                if (today?.checkInShiftState == ShiftState.EXCEPTION) add("Checked in under an approved exception")
                today?.totalBreakMinutes?.takeIf { it > 0 }?.let { add("Breaks ${it} min") }
                today?.netMinutes?.takeIf { it > 0 }?.let { add("Worked ${TimeUtils.minutesToHours(it)}") }
                today?.office?.name?.let { add(it) }
            }
            if (details.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = details.joinToString("  •  "), color = Color.Gray, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun BreakTypeDialog(onDismiss: () -> Unit, onSelect: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Start a break") },
        text = {
            Column {
                listOf("LUNCH" to "Lunch break", "TEA" to "Tea break", "OTHER" to "Other break").forEach { (code, label) ->
                    Text(
                        text = label,
                        fontSize = 16.sp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(code) }
                            .padding(vertical = 14.dp)
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun DashboardShortcutCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Card(
        modifier = modifier
            .heightIn(min = 110.dp)
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, role = Role.Button) { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFF00B0FF), modifier = Modifier.size(28.dp))
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = title, color = Color.Black, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Mark Attendance mode chooser (A-09b): only permitted modes, unavailable ones disabled with the reason. */
@Composable
fun ModeChooserDialog(
    options: List<ModeOption>,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Mark attendance with") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                options.forEach { option ->
                    val label = if (option.mode == "QR") "Scan office QR code" else "Face verification"
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = option.available) { onSelect(option.mode) },
                        colors = CardDefaults.cardColors(
                            containerColor = if (option.available) Color(0xFFE1F5FE) else Color(0xFFF1F1F1)
                        )
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (option.mode == "QR") Icons.Default.QrCodeScanner else Icons.Default.Face,
                                contentDescription = null,
                                tint = if (option.available) Color(0xFF00B0FF) else Color.Gray
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(label, fontWeight = FontWeight.Bold, color = if (option.available) Color.Black else Color.Gray)
                                if (!option.available) {
                                    option.reason?.let { Text(it, fontSize = 12.sp, color = Color(0xFFE65100)) }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun TodayCardSkeleton() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Loading today's attendance" },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SkeletonBlock(modifier = Modifier.fillMaxWidth(0.5f), height = 18.dp)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SkeletonBlock(modifier = Modifier.width(90.dp), height = 32.dp)
                SkeletonBlock(modifier = Modifier.width(90.dp), height = 32.dp)
            }
        }
    }
}

/**
 * The employee's shift and today's check-in window as computed by the server
 * (`shift_window`). Times are converted from UTC to the device zone for display only.
 */
@Composable
private fun ShiftCard(sw: ShiftWindow) {
    val shift = sw.shift ?: return
    val (chipText, fg, bg) = when (sw.state) {
        ShiftState.OPEN -> Triple("Window open", SuccessDark, SuccessContainer)
        ShiftState.LATE -> Triple("Late", WarningAmber, WarningContainer)
        ShiftState.NOT_STARTED -> Triple("Not open yet", Color(0xFF01579B), Color(0xFFE1F5FE))
        ShiftState.ENDED -> Triple("Window closed", ErrorRed, ErrorContainer)
        ShiftState.NON_WORKING_DAY -> Triple(
            if (sw.nonWorkingReason == "HOLIDAY") "Holiday" else "Week off", WarningAmber, WarningContainer
        )
        ShiftState.EXCEPTION -> Triple("Exception approved", SuccessDark, SuccessContainer)
        else -> Triple(null, Color.Unspecified, Color.Unspecified)
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF1FAFD)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = Color(0xFF00838F), modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = shift.name ?: "Your shift",
                            color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                            modifier = Modifier.semantics { heading() }
                        )
                        Text(
                            text = "${shift.start ?: "--"} – ${shift.end ?: "--"}" +
                                (if (shift.overnight == true) " (overnight)" else "") +
                                (shift.graceMinutes?.takeIf { it > 0 }?.let { " · $it min grace" } ?: ""),
                            color = TextMuted, fontSize = 12.sp
                        )
                    }
                }
                AnimatedContent(
                    targetState = chipText,
                    transitionSpec = { fadeIn(tween(MotionTokens.MEDIUM)) togetherWith fadeOut(tween(MotionTokens.SHORT)) },
                    label = "shiftChip"
                ) { text -> if (text != null) StatusChip(text = text, color = fg, container = bg) }
            }
            val w = sw.window
            if (w != null && sw.state != ShiftState.NOT_ENFORCED && sw.state != ShiftState.NO_SHIFT) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    WindowTime("Opens", TimeUtils.formatIsoTime(w.opensAt))
                    WindowTime("On time until", TimeUtils.formatIsoTime(w.lateAfter))
                    WindowTime("Closes", TimeUtils.formatIsoTime(w.closesAt))
                }
            }
            sw.exception?.let { ex ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Approved exception" + (ex.reason?.let { ": $it" } ?: "") +
                        (TimeUtils.formatIsoTime(ex.validTo)?.let { " (valid until $it)" } ?: ""),
                    color = SuccessDark, fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun WindowTime(label: String, value: String?) {
    Column {
        Text(text = label, color = TextMuted, fontSize = 11.sp)
        Text(text = value ?: "--", color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

/** Periodic location status. Only reports what the device actually sent or failed to send. */
@Composable
private fun TrackingCard(state: HomeUiState, permissionGranted: Boolean, onRequestPermission: () -> Unit) {
    val snap = state.tracking
    val minutes = snap.lastSentAtMs?.let { ((System.currentTimeMillis() - it) / 60_000L).coerceAtLeast(0) }
    val phase = if (!permissionGranted) TrackingPhase.PERMISSION_DENIED else snap.phase
    val text = if (phase == TrackingPhase.OFF && state.onDuty) {
        "Starting location updates…"
    } else snap.copy(phase = phase).label(minutes)
    val ok = phase == TrackingPhase.ACTIVE
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (ok) Color(0xFFE8F5E9) else WarningContainer, RoundedCornerShape(12.dp))
            .padding(12.dp)
            .semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (ok) Icons.Default.MyLocation else Icons.Default.LocationOff,
            contentDescription = null,
            tint = if (ok) SuccessDark else WarningAmber,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = text, color = if (ok) SuccessDark else WarningAmber, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.weight(1f))
        if (!permissionGranted) {
            TextButton(onClick = onRequestPermission) { Text("Allow") }
        }
    }
}
