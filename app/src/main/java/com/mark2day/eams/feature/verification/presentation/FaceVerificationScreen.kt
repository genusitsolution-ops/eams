package com.mark2day.eams.feature.verification.presentation

import androidx.camera.core.ImageCapture
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mark2day.eams.core.camera.SelfieCameraPreview
import com.mark2day.eams.core.ui.GradientButton
import com.mark2day.eams.feature.auth.presentation.AuthBackground

/**
 * Face Verification (A-06): front-camera preview inside the approved reticle, the three
 * checklist items driven by the real server results, and one primary action per step.
 */
@Composable
fun FaceVerificationScreen(
    title: String = "Face Verification",
    state: FaceUiState,
    imageCapture: ImageCapture?,
    hasCameraPermission: Boolean,
    onGrantCameraPermission: () -> Unit,
    onStartClicked: () -> Unit,
    onRetryClicked: () -> Unit,
    onContinueClicked: () -> Unit,
    onEnrollClicked: () -> Unit,
    onBackClicked: () -> Unit,
    showLivenessItems: Boolean = true,
    startLabel: String = "Start Verification"
) {
    var cameraError by remember { mutableStateOf<String?>(null) }

    AuthBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBackClicked, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Face reticle with the live camera inside
            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val strokeColor = Color(0xFF00E5FF)
                    val strokeWidth = 3.dp.toPx()
                    val length = 30.dp.toPx()
                    drawLine(strokeColor, Offset(0f, 0f), Offset(length, 0f), strokeWidth)
                    drawLine(strokeColor, Offset(0f, 0f), Offset(0f, length), strokeWidth)
                    drawLine(strokeColor, Offset(w, 0f), Offset(w - length, 0f), strokeWidth)
                    drawLine(strokeColor, Offset(w, 0f), Offset(w, length), strokeWidth)
                    drawLine(strokeColor, Offset(0f, h), Offset(length, h), strokeWidth)
                    drawLine(strokeColor, Offset(0f, h), Offset(0f, h - length), strokeWidth)
                    drawLine(strokeColor, Offset(w, h), Offset(w - length, h), strokeWidth)
                    drawLine(strokeColor, Offset(w, h), Offset(w, h - length), strokeWidth)
                }

                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF102A38))
                        .border(2.dp, Color(0xFF00E5FF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    val showCamera = hasCameraPermission && imageCapture != null &&
                        state.step != FaceStep.Unavailable && state.step != FaceStep.Verified
                    if (showCamera && imageCapture != null) {
                        SelfieCameraPreview(
                            imageCapture = imageCapture,
                            modifier = Modifier.fillMaxSize(),
                            onCameraError = { cameraError = it }
                        )
                    } else {
                        // Stylized avatar silhouette (approved design) when the camera is not live
                        Canvas(modifier = Modifier.size(100.dp)) {
                            val cx = size.width / 2f
                            val cy = size.height / 2f
                            drawCircle(Color(0xFF26A69A), radius = 26.dp.toPx(), center = Offset(cx, cy - 8.dp.toPx()))
                            drawArc(
                                color = Color(0xFF26A69A),
                                startAngle = 0f,
                                sweepAngle = 180f,
                                useCenter = true,
                                topLeft = Offset(cx - 36.dp.toPx(), cy + 12.dp.toPx()),
                                size = Size(72.dp.toPx(), 60.dp.toPx())
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            val busy = state.step == FaceStep.Preparing || state.step == FaceStep.Capturing || state.step == FaceStep.Verifying
            Text(
                text = state.prompt ?: when (state.step) {
                    FaceStep.Preparing -> "Preparing verification…"
                    FaceStep.Ready -> if (state.actions.isNotEmpty()) {
                        "You will be asked to: " + state.actions.joinToString(", ") { it.lowercase().replace('_', ' ') }
                    } else "Position your face inside the circle"
                    FaceStep.Verified -> "Verification complete"
                    else -> ""
                },
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.heightIn(min = 24.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Verification checklist, ticked only by real server results
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (showLivenessItems) {
                    VerificationCheckItem(text = "Liveness Check", done = state.livenessPassed)
                    VerificationCheckItem(text = "Face Match", done = state.facePassed)
                }
                VerificationCheckItem(text = "Selfie Captured", done = state.selfieCaptured)
            }

            val errorText = cameraError ?: state.error
            if (errorText != null) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(text = errorText, color = Color(0xFFFF8A80), fontSize = 14.sp, textAlign = TextAlign.Center)
            }
            if (!hasCameraPermission && state.step != FaceStep.Unavailable) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "Camera access is needed to take your selfie for verification.",
                    color = Color(0xFF80DEEA),
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            when {
                !hasCameraPermission && state.step != FaceStep.Unavailable ->
                    GradientButton(text = "Allow Camera", onClick = onGrantCameraPermission)
                state.step == FaceStep.Ready ->
                    GradientButton(text = startLabel, onClick = onStartClicked, enabled = imageCapture != null)
                state.step == FaceStep.Verified ->
                    GradientButton(text = "Continue", onClick = onContinueClicked)
                state.step == FaceStep.NotEnrolled ->
                    GradientButton(text = "Enroll Face", onClick = onEnrollClicked)
                state.step == FaceStep.Failed && state.canRetry ->
                    GradientButton(text = "Try Again", onClick = onRetryClicked)
                state.step == FaceStep.Failed || state.step == FaceStep.Unavailable ->
                    GradientButton(text = "Back", onClick = onBackClicked)
                busy -> GradientButton(text = "", onClick = {}, loading = true)
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun VerificationCheckItem(text: String, done: Boolean = true) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(if (done) Color(0xFF00E5FF) else Color(0x3300E5FF), CircleShape)
                .border(1.dp, Color(0xFF00E5FF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (done) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color(0xFF030D16),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = text,
            color = if (done) Color.White else Color(0xFF80DEEA),
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

