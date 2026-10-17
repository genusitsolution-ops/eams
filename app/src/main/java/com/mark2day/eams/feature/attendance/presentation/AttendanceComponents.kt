package com.mark2day.eams.feature.attendance.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.mark2day.eams.BuildConfig
import com.mark2day.eams.core.location.LocationFix
import com.mark2day.eams.core.theme.ErrorContainer
import com.mark2day.eams.core.theme.ErrorRed
import com.mark2day.eams.core.theme.SuccessContainer
import com.mark2day.eams.core.theme.SuccessDark
import com.mark2day.eams.core.theme.SuccessGreen
import com.mark2day.eams.core.theme.TealCyan
import com.mark2day.eams.core.theme.WarningAmber
import com.mark2day.eams.core.theme.WarningContainer
import com.mark2day.eams.core.ui.InfoRow
import com.mark2day.eams.core.ui.prettyStatus
import com.mark2day.eams.feature.attendance.model.ApprovedLocation
import com.mark2day.eams.feature.attendance.model.AttendanceDay
import com.mark2day.eams.feature.attendance.model.LocationVerifyResult

/**
 * Map of the approved geofences and the employee's fresh fix. Shown only when a Maps API key
 * was configured at build time; otherwise a coordinate summary is shown instead of a blank map.
 */
@Composable
fun GeofenceMap(
    fix: LocationFix?,
    locations: List<ApprovedLocation>,
    showMyLocation: Boolean,
    loading: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(240.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFFEAEAEA)),
        contentAlignment = Alignment.Center
    ) {
        val first = locations.firstOrNull { it.latitude != null && it.longitude != null }
        val center = fix?.let { LatLng(it.latitude, it.longitude) }
            ?: first?.let { LatLng(it.latitude ?: 0.0, it.longitude ?: 0.0) }

        when {
            !BuildConfig.MAPS_ENABLED -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(16.dp)) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color(0xFF00B0FF), modifier = Modifier.size(36.dp))
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (fix != null) {
                        "Your location: %.5f, %.5f".format(fix.latitude, fix.longitude) +
                            (fix.accuracyM?.let { "\nAccuracy ±${it.toInt()} m" } ?: "")
                    } else if (loading) "Getting your location…" else "Location not taken yet",
                    color = Color(0xFF37474F),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
            center == null -> if (loading) CircularProgressIndicator(color = TealCyan) else
                Text("Location not taken yet", color = Color.Gray, fontSize = 13.sp)
            else -> {
                val cameraPositionState = rememberCameraPositionState {
                    position = CameraPosition.fromLatLngZoom(center, 16f)
                }
                LaunchedEffect(center) {
                    cameraPositionState.position = CameraPosition.fromLatLngZoom(center, 16f)
                }
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraPositionState,
                    // My-location layer needs the permission; enabling it without one crashes.
                    properties = MapProperties(isMyLocationEnabled = showMyLocation),
                    uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false)
                ) {
                    locations.forEach { loc ->
                        val lat = loc.latitude
                        val lng = loc.longitude
                        if (lat != null && lng != null) {
                            val pos = LatLng(lat, lng)
                            Marker(
                                state = remember(pos) { MarkerState(position = pos) },
                                title = loc.locationName ?: loc.officeName ?: "Approved location"
                            )
                            Circle(
                                center = pos,
                                radius = loc.radiusM ?: 0.0,
                                fillColor = Color(0x332196F3),
                                strokeColor = Color(0xFF2196F3),
                                strokeWidth = 3f
                            )
                        }
                    }
                }
                if (loading) CircularProgressIndicator(color = TealCyan)
            }
        }
    }
}

/** Server verdict for the fix: inside / outside / undetermined, with distance and radius. */
@Composable
fun GeofenceStatusCard(verdict: LocationVerifyResult?, message: String?, locating: Boolean) {
    val inside = verdict?.insideGeofence
    val (container, accent, title) = when {
        locating -> Triple(Color(0xFFE1F5FE), Color(0xFF01579B), "Checking your location…")
        verdict == null -> Triple(WarningContainer, WarningAmber, message ?: "Location not verified")
        inside == true -> Triple(SuccessContainer, SuccessGreen, "Within Geofence")
        inside == false -> Triple(ErrorContainer, ErrorRed, "Outside Geofence")
        else -> Triple(WarningContainer, WarningAmber, "No approved location configured")
    }
    val subtitle = when {
        locating -> null
        verdict == null -> null
        else -> buildString {
            verdict?.radiusM?.let { append("(${it.toInt()} m radius)") }
            verdict?.distanceM?.let { if (isNotEmpty()) append("  •  "); append("${it.toInt()} m from office") }
            if (inside == false) {
                when (verdict?.outsidePolicy) {
                    "BLOCK" -> append("\nAttendance is not allowed from outside.")
                    "FLAG" -> append("\nAttendance will be flagged for HR review.")
                    "ALLOW" -> append("\nRemote attendance is allowed for this location.")
                }
            }
        }.ifBlank { null }
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = container)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(accent, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (locating) {
                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                } else {
                    Icon(
                        imageVector = when (inside) { true -> Icons.Default.Check; false -> Icons.Default.Close; null -> Icons.Default.QuestionMark },
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(text = title, color = if (inside == true) SuccessDark else accent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                if (subtitle != null) Text(text = subtitle, color = accent, fontSize = 12.sp)
            }
        }
    }
}

@Composable
fun VerifiedFooter(faceVerified: Boolean, gpsVerified: Boolean, faceLabel: String = "Face Verified") {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        FooterItem(faceLabel, faceVerified)
        Text(text = "  •  ", color = Color(0xFF888888), fontSize = 12.sp)
        FooterItem("GPS Verified", gpsVerified)
    }
}

@Composable
private fun FooterItem(label: String, ok: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = if (ok) SuccessGreen else Color(0xFFBDBDBD),
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, color = Color(0xFF555555), fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

/** Success panel for check-in, check-out and QR punches, built from the server's record. */
@Composable
fun AttendanceResultContent(result: AttendanceDay, onDone: () -> Unit) {
    val isCheckOut = result.qrAction == "CHECK_OUT" ||
        (result.qrAction == null && result.checkOutTimeLocal != null)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(SuccessContainer, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(48.dp))
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = result.message ?: if (isCheckOut) "Check-out successful" else "Check-in successful",
            color = Color.Black,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(20.dp))
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                InfoRow("Checked in", result.checkInTimeLocal)
                InfoRow("Checked out", result.checkOutTimeLocal)
                InfoRow("Status", prettyStatus(result.status))
                InfoRow("Verification", prettyStatus(result.verificationStatus))
                if (result.isLate == true) InfoRow("Late by", "${result.lateByMinutes ?: 0} min")
                result.office?.name?.let { InfoRow("Office", it) }
                result.qrStation?.name?.let { InfoRow("QR station", it) }
                if (result.faceVerification == "NOT_PERFORMED") InfoRow("Face check", "Not performed (QR attendance)")
                val loc = if (isCheckOut) result.location?.checkOut else result.location?.checkIn
                loc?.let {
                    if (it.latitude != null && it.longitude != null) {
                        InfoRow("Location", "%.5f, %.5f".format(it.latitude, it.longitude))
                    }
                    it.geofenceResult?.let { g -> InfoRow("Geofence", prettyStatus(g)) }
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "Times are recorded by the server.",
            color = Color.Gray,
            fontSize = 12.sp
        )
        Spacer(modifier = Modifier.height(24.dp))
        com.mark2day.eams.core.ui.GradientButton(text = "Done", onClick = onDone)
    }
}
