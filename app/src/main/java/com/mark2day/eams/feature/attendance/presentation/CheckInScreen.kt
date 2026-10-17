package com.mark2day.eams.feature.attendance.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mark2day.eams.core.ui.BannerKind
import com.mark2day.eams.core.ui.AnimatedBanner
import com.mark2day.eams.core.ui.GradientButton
import com.mark2day.eams.core.ui.MessageBanner
import com.mark2day.eams.core.ui.SecondaryButton
import com.mark2day.eams.core.ui.TealScreen

@Composable
fun CheckInScreen(
    state: CheckInUiState,
    showMyLocation: Boolean,
    onCheckInClicked: () -> Unit,
    onRetryLocation: () -> Unit,
    onGrantPermission: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onVerifyAgain: () -> Unit,
    onDone: () -> Unit,
    onBackClicked: () -> Unit
) {
    val action = if (state.isCheckOut) "Check-Out" else "Check-In"
    TealScreen(title = action, onBack = if (state.result == null) onBackClicked else null) {
        val result = state.result
        if (result != null) {
            Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                AttendanceResultContent(result = result, onDone = onDone)
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
            return@TealScreen
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Office Location Card
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(text = "Office Location", color = Color.Gray, fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        val office = state.verdict?.office
                        Text(
                            text = office?.locationName ?: office?.officeName
                                ?: state.approvedLocations.firstOrNull()?.let { it.locationName ?: it.officeName }
                                ?: "Nearest approved location",
                            color = Color.Black,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                        office?.address?.takeIf { it.isNotBlank() }?.let {
                            Text(text = it, color = Color.Gray, fontSize = 12.sp)
                        }
                    }
                    IconButton(
                        onClick = onRetryLocation,
                        enabled = state.stage != LocationStage.Locating && state.stage != LocationStage.Verifying
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = "Refresh location", tint = Color(0xFF00B0FF))
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            GeofenceMap(
                fix = state.fix,
                locations = state.approvedLocations,
                showMyLocation = showMyLocation,
                loading = state.stage == LocationStage.Locating || state.stage == LocationStage.Verifying
            )

            Spacer(modifier = Modifier.height(16.dp))

            GeofenceStatusCard(
                verdict = state.verdict,
                message = state.locationMessage,
                locating = state.stage == LocationStage.Locating || state.stage == LocationStage.Verifying
            )

            state.locationMessage?.let {
                Spacer(modifier = Modifier.height(12.dp))
                MessageBanner(text = it, kind = if (state.stage == LocationStage.Blocked) BannerKind.Error else BannerKind.Warning)
            }
            if (state.submitError != null) Spacer(modifier = Modifier.height(12.dp))
            AnimatedBanner(text = state.submitError, kind = BannerKind.Error)
            if (state.evidenceExpired) {
                Spacer(modifier = Modifier.height(12.dp))
                MessageBanner(
                    text = "Face verification is valid for 2 minutes and has expired. Please verify again.",
                    kind = BannerKind.Warning
                )
            } else if (state.secondsLeft > 0 && !state.rejectedFinal) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Verification valid for ${state.secondsLeft} s",
                    color = if (state.secondsLeft < 30) Color(0xFFE65100) else Color.Gray,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            when {
                state.rejectedFinal -> GradientButton(text = "Back to Home", onClick = onBackClicked)
                state.evidenceExpired -> GradientButton(text = "Verify Again", onClick = onVerifyAgain)
                state.needsPermission -> GradientButton(text = "Allow Location", onClick = onGrantPermission)
                state.servicesDisabled -> GradientButton(text = "Turn On Location", onClick = onOpenLocationSettings)
                state.stage == LocationStage.Failed || state.stage == LocationStage.Idle ->
                    GradientButton(text = "Get My Location", onClick = onRetryLocation)
                else -> GradientButton(
                    text = action,
                    onClick = onCheckInClicked,
                    enabled = state.canSubmit,
                    loading = state.submitting
                )
            }
            if (state.stage == LocationStage.Verified && state.verdict?.insideGeofence == false &&
                !state.evidenceExpired && !state.rejectedFinal
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                SecondaryButton(text = "Refresh Location", onClick = onRetryLocation)
            }

            Spacer(modifier = Modifier.height(16.dp))
            VerifiedFooter(faceVerified = true, gpsVerified = state.stage == LocationStage.Verified)
            Spacer(modifier = Modifier.height(12.dp))
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}
