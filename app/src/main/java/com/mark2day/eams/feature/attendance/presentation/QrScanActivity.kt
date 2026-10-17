package com.mark2day.eams.feature.attendance.presentation

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.mark2day.eams.core.camera.QrScannerPreview
import com.mark2day.eams.core.theme.EAMSTheme
import com.mark2day.eams.core.theme.TealCyan
import com.mark2day.eams.core.ui.BannerKind
import com.mark2day.eams.core.ui.BaseActivity
import com.mark2day.eams.core.ui.AnimatedBanner
import com.mark2day.eams.core.ui.GradientButton
import com.mark2day.eams.core.ui.MessageBanner
import com.mark2day.eams.core.ui.TealScreen
import dagger.hilt.android.AndroidEntryPoint

/** QR Scan (A-24): scan the rotating station code; the server decides check-in or check-out. */
@AndroidEntryPoint
class QrScanActivity : BaseActivity() {
    private val viewModel: QrScanViewModel by viewModels()
    private var hasCamera by mutableStateOf(false)

    private val permissions = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        hasCamera = isGranted(Manifest.permission.CAMERA)
        viewModel.onPermissionResult(result[Manifest.permission.ACCESS_FINE_LOCATION] == true || isGranted(Manifest.permission.ACCESS_FINE_LOCATION))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val faceId = intent.getLongExtra(EXTRA_FACE_ID, -1).takeIf { it > 0 }
        val livenessId = intent.getLongExtra(EXTRA_LIVENESS_ID, -1).takeIf { it > 0 }
        viewModel.init(faceId, livenessId)

        hasCamera = isGranted(Manifest.permission.CAMERA)
        if (savedInstanceState == null) {
            if (hasCamera && isGranted(Manifest.permission.ACCESS_FINE_LOCATION)) viewModel.locate() else requestPermissions()
        }

        setContent {
            EAMSTheme {
                val state by viewModel.state.collectAsState()
                QrScanScreen(
                    state = state,
                    hasCamera = hasCamera,
                    onCode = viewModel::onCodeScanned,
                    onRequestPermissions = ::requestPermissions,
                    onRetryLocation = {
                        if (isGranted(Manifest.permission.ACCESS_FINE_LOCATION)) viewModel.locate() else requestPermissions()
                    },
                    onOpenLocationSettings = { startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
                    onScanAgain = viewModel::scanAgain,
                    onDone = { finish() },
                    onBack = { finish() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hasCamera = isGranted(Manifest.permission.CAMERA)
    }

    private fun requestPermissions() {
        permissions.launch(
            arrayOf(Manifest.permission.CAMERA, Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    private fun isGranted(permission: String) =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    companion object {
        private const val EXTRA_FACE_ID = "face_event_id"
        private const val EXTRA_LIVENESS_ID = "liveness_event_id"
        private const val EXTRA_VERIFIED_AT = "verified_at_elapsed"

        fun intent(
            context: Context,
            faceEventId: Long? = null,
            livenessEventId: Long? = null,
            verifiedAtElapsed: Long? = null
        ): Intent = Intent(context, QrScanActivity::class.java).apply {
            faceEventId?.let { putExtra(EXTRA_FACE_ID, it) }
            livenessEventId?.let { putExtra(EXTRA_LIVENESS_ID, it) }
            verifiedAtElapsed?.let { putExtra(EXTRA_VERIFIED_AT, it) }
        }
    }
}

@Composable
fun QrScanScreen(
    state: QrUiState,
    hasCamera: Boolean,
    onCode: (String) -> Unit,
    onRequestPermissions: () -> Unit,
    onRetryLocation: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit,
    onScanAgain: () -> Unit = {}
) {
    var cameraError by remember { mutableStateOf<String?>(null) }
    TealScreen(title = "Scan QR", onBack = if (state.result == null) onBack else null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val result = state.result
            if (result != null) {
                AttendanceResultContent(result = result, onDone = onDone)
                return@Column
            }

            Text(
                text = "Scan the QR code shown on the attendance display at your office.",
                color = Color(0xFF555555),
                fontSize = 14.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF102A38))
                    .border(2.dp, TealCyan, RoundedCornerShape(20.dp)),
                contentAlignment = Alignment.Center
            ) {
                when {
                    !hasCamera -> Text(
                        "Camera access is needed to scan the code.",
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp)
                    )
                    state.readyToScan && state.scanning -> {
                        QrScannerPreview(
                            scanKey = state.scanKey,
                            onCode = onCode,
                            modifier = Modifier.fillMaxSize(),
                            onCameraError = { cameraError = it }
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize(0.65f)
                                .border(3.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(16.dp))
                        )
                    }
                    state.rejectedFinal -> Text(
                        "Attendance was not recorded.",
                        color = Color.White,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(24.dp)
                    )
                    state.submitting -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = TealCyan)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Recording attendance…", color = Color.White)
                    }
                    else -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null, tint = TealCyan, modifier = Modifier.size(64.dp))
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = when {
                                state.awaitingRetry -> "Scanning paused. Read the message below, then tap Scan Again."
                                state.locationStage == LocationStage.Locating || state.locationStage == LocationStage.Verifying ->
                                    "Checking your location before scanning…"
                                else -> "Your location is needed before scanning."
                            },
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            GeofenceStatusCard(
                verdict = state.verdict,
                message = state.locationMessage,
                locating = state.locationStage == LocationStage.Locating || state.locationStage == LocationStage.Verifying
            )
            if (state.faceRequired) {
                Spacer(modifier = Modifier.height(8.dp))
                Text("Face verified for this scan", color = Color(0xFF2E7D32), fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }

            val errorText = cameraError ?: state.error
            if (errorText != null) Spacer(modifier = Modifier.height(12.dp))
            AnimatedBanner(text = errorText, kind = BannerKind.Error)
            state.locationMessage?.let {
                Spacer(modifier = Modifier.height(12.dp))
                MessageBanner(text = it, kind = if (state.locationStage == LocationStage.Blocked) BannerKind.Error else BannerKind.Warning)
            }

            Spacer(modifier = Modifier.height(20.dp))
            when {
                state.rejectedFinal -> GradientButton(text = "Back to Home", onClick = onBack)
                state.awaitingRetry -> GradientButton(text = "Scan Again", onClick = onScanAgain)
                !hasCamera || state.needsLocationPermission -> GradientButton(text = "Allow Camera & Location", onClick = onRequestPermissions)
                state.servicesDisabled -> GradientButton(text = "Turn On Location", onClick = onOpenLocationSettings)
                state.locationStage == LocationStage.Failed || state.locationStage == LocationStage.Idle ->
                    GradientButton(text = "Get My Location", onClick = onRetryLocation)
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "The server decides whether this scan is a check-in or a check-out." +
                    if (state.faceRequired) "" else " QR attendance does not perform a face check.",
                color = Color.Gray,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Preview(showBackground = true, widthDp = 392, heightDp = 800)
@Composable
fun QrScanPreview() {
    EAMSTheme {
        QrScanScreen(
            state = QrUiState(),
            hasCamera = true,
            onCode = {},
            onRequestPermissions = {},
            onRetryLocation = {},
            onOpenLocationSettings = {},
            onDone = {},
            onBack = {}
        )
    }
}
