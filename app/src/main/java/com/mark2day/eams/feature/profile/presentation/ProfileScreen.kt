package com.mark2day.eams.feature.profile.presentation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mark2day.eams.BuildConfig
import com.mark2day.eams.core.ui.BannerKind
import com.mark2day.eams.core.ui.InfoRow
import com.mark2day.eams.core.ui.MessageBanner
import com.mark2day.eams.core.ui.StatusChip
import com.mark2day.eams.core.ui.TealScreen
import com.mark2day.eams.core.ui.prettyStatus
import com.mark2day.eams.core.ui.statusColors
import com.mark2day.eams.core.util.TimeUtils
import com.mark2day.eams.feature.profile.data.ProfileMe

/** Profile (A-19) from `GET /profile/me`. Employees can view; changes are made by HR. */
@Composable
fun ProfileScreen(
    profile: ProfileMe?,
    loading: Boolean,
    error: String?,
    currentDeviceUuid: String,
    onBack: (() -> Unit)? = null,
    onAttendanceHistory: () -> Unit,
    onLeaveHistory: () -> Unit,
    onFaceEnrollment: () -> Unit,
    onRefresh: () -> Unit,
    onLogout: () -> Unit,
    photo: android.graphics.Bitmap? = null,
    onChangePassword: (hasPassword: Boolean) -> Unit = {}
) {
    var showPersonal by rememberSaveable { mutableStateOf(true) }
    var showDevices by rememberSaveable { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }

    TealScreen(
        title = "Profile",
        onBack = onBack,
        applyStatusBarPadding = false,
        sheetPadding = 20.dp,
        headerContent = {
            Spacer(modifier = Modifier.height(8.dp))
            com.mark2day.eams.core.ui.EmployeeAvatar(photo = photo, name = profile?.fullName, size = 90.dp)
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = profile?.fullName ?: if (loading) "Loading…" else "--", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(
                text = listOfNotNull(profile?.designation, profile?.company?.name).joinToString("\n"),
                color = Color(0xFF80DEEA),
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            error?.let {
                MessageBanner(text = it, kind = BannerKind.Error)
                TextButton(onClick = onRefresh) { Text("Retry") }
            }

            ProfileMenuItem(
                title = "Personal Information",
                icon = Icons.Default.Person,
                expanded = showPersonal,
                onClick = { showPersonal = !showPersonal }
            )
            AnimatedVisibility(visible = showPersonal) {
                Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                    InfoRow("Employee code", profile?.employeeCode)
                    InfoRow("Mobile", profile?.mobile)
                    InfoRow("Email", profile?.email)
                    InfoRow("Department", profile?.department)
                    InfoRow("Designation", profile?.designation)
                    InfoRow("Office", profile?.office?.name)
                    InfoRow("Joined", profile?.dateOfJoining?.let { TimeUtils.formatDate(it) })
                    val shift = profile?.shift
                    InfoRow(
                        "Shift",
                        if (shift?.start != null && shift?.end != null) "${shift?.start} – ${shift?.end}" else null
                    )
                    shift?.graceMinutes?.let { InfoRow("Grace time", "$it min") }
                    Text(
                        text = "To change these details, contact HR.",
                        color = Color.Gray,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                }
            }

            ProfileMenuItem(title = "Attendance History", icon = Icons.Default.Assessment, onClick = onAttendanceHistory)
            ProfileMenuItem(title = "Leave History", icon = Icons.Default.DateRange, onClick = onLeaveHistory)

            val face = profile?.face
            ProfileMenuItem(
                title = "Face Enrollment",
                icon = Icons.Default.Face,
                statusText = face?.status,
                onClick = onFaceEnrollment
            )

            // v1.2.0 — app password: change it, or set a first one after an OTP sign-in
            val hasPassword = profile?.login?.passwordEnabled == true
            ProfileMenuItem(
                title = if (hasPassword) "Change Password" else "Set a Password",
                icon = Icons.Default.Lock,
                onClick = { onChangePassword(hasPassword) }
            )

            ProfileMenuItem(
                title = "My Devices",
                icon = Icons.Default.PhoneAndroid,
                expanded = showDevices,
                onClick = { showDevices = !showDevices }
            )
            AnimatedVisibility(visible = showDevices) {
                Column(modifier = Modifier.padding(horizontal = 8.dp)) {
                    val devices = profile?.devices.orEmpty()
                    if (devices.isEmpty()) Text("No devices registered", color = Color.Gray, fontSize = 13.sp)
                    devices.forEach { device ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = (device.deviceName ?: device.model ?: "Device") +
                                        if (device.deviceUuid == currentDeviceUuid) " (this device)" else "",
                                    color = Color.Black,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                device.lastSeenAt?.let {
                                    Text("Last seen ${TimeUtils.formatIsoDateTime(it)}", color = Color.Gray, fontSize = 11.sp)
                                }
                            }
                            val (fg, bg) = statusColors(device.status)
                            StatusChip(text = prettyStatus(device.status), color = fg, container = bg)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { confirmLogout = true }
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = Color.Red)
                Spacer(modifier = Modifier.width(16.dp))
                Text(text = "Logout", color = Color.Red, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Version ${BuildConfig.VERSION_NAME}",
                color = Color.Gray,
                fontSize = 11.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { confirmLogout = false },
            title = { Text("Log out?") },
            text = {
                Text(
                    if (profile?.login?.passwordEnabled == true) "You will need an OTP or your password to log in again."
                    else "You will need an OTP to log in again."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmLogout = false
                    onLogout()
                }) { Text("Log Out", color = Color(0xFFD32F2F)) }
            },
            dismissButton = { TextButton(onClick = { confirmLogout = false }) { Text("Cancel") } }
        )
    }
}

@Composable
fun ProfileMenuItem(
    title: String,
    icon: ImageVector,
    expanded: Boolean? = null,
    statusText: String? = null,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = Color(0xFF00B0FF), modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = title, color = Color.Black, fontSize = 15.sp, fontWeight = FontWeight.Medium)
        }
        if (statusText != null) {
            val (fg, bg) = statusColors(if (statusText == "NOT_ENROLLED") "PENDING" else statusText)
            StatusChip(text = prettyStatus(statusText), color = fg, container = bg)
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(
            imageVector = when (expanded) {
                true -> Icons.Default.ExpandLess
                false -> Icons.Default.ExpandMore
                null -> Icons.Default.ChevronRight
            },
            contentDescription = null,
            tint = Color.Gray
        )
    }
}
