package com.mark2day.eams.feature.verification.presentation

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.camera.core.ImageCapture
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import com.mark2day.eams.core.camera.capture
import com.mark2day.eams.core.theme.EAMSTheme
import com.mark2day.eams.core.ui.BaseActivity
import com.mark2day.eams.feature.attendance.model.VerificationPurpose
import com.mark2day.eams.feature.attendance.presentation.CheckInActivity
import com.mark2day.eams.feature.attendance.presentation.QrScanActivity
import dagger.hilt.android.AndroidEntryPoint
import java.io.File

/**
 * Face path of attendance: liveness + face match, then hands the single-use event ids to the
 * Check-In screen (or to QR scan when the company requires face with QR).
 */
@AndroidEntryPoint
class FaceVerificationActivity : BaseActivity() {
    private val viewModel: FaceVerificationViewModel by viewModels()

    private var hasCameraPermission by mutableStateOf(false)
    private val imageCapture: ImageCapture by lazy {
        ImageCapture.Builder()
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()
    }

    private val cameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val purpose = intent.getStringExtra(EXTRA_PURPOSE) ?: VerificationPurpose.CHECK_IN
        val next = intent.getStringExtra(EXTRA_NEXT) ?: NEXT_CHECK_IN
        viewModel.init(purpose)

        hasCameraPermission = isCameraGranted()
        if (!hasCameraPermission && savedInstanceState == null) {
            cameraPermission.launch(Manifest.permission.CAMERA)
        }

        setContent {
            EAMSTheme {
                val state by viewModel.state.collectAsState()
                FaceVerificationScreen(
                    title = if (purpose == VerificationPurpose.CHECK_OUT) "Verify to Check-Out" else "Face Verification",
                    state = state,
                    imageCapture = imageCapture,
                    hasCameraPermission = hasCameraPermission,
                    onGrantCameraPermission = { cameraPermission.launch(Manifest.permission.CAMERA) },
                    onStartClicked = {
                        val dir = File(cacheDir, "verification").apply { mkdirs() }
                        viewModel.start { name -> imageCapture.capture(this, dir, name) }
                    },
                    onRetryClicked = viewModel::retry,
                    onContinueClicked = { continueWith(state, purpose, next) },
                    onEnrollClicked = {
                        startActivity(Intent(this, FaceEnrollmentActivity::class.java))
                        finish()
                    },
                    onBackClicked = { finish() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Permission may have been granted from system settings.
        hasCameraPermission = isCameraGranted()
    }

    private fun isCameraGranted() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED

    private fun continueWith(state: FaceUiState, purpose: String, next: String) {
        val livenessId = state.livenessEventId ?: return
        val faceId = state.faceEventId ?: return
        val verifiedAt = state.verifiedAtElapsed ?: return
        val target = if (next == NEXT_QR) {
            QrScanActivity.intent(this, faceEventId = faceId, livenessEventId = livenessId, verifiedAtElapsed = verifiedAt)
        } else {
            CheckInActivity.intent(this, purpose, faceId, livenessId, verifiedAt)
        }
        startActivity(target)
        finish()
    }

    companion object {
        private const val EXTRA_PURPOSE = "purpose"
        private const val EXTRA_NEXT = "next"
        const val NEXT_CHECK_IN = "check_in_screen"
        const val NEXT_QR = "qr_scan"

        fun intent(context: Context, purpose: String, next: String = NEXT_CHECK_IN): Intent =
            Intent(context, FaceVerificationActivity::class.java)
                .putExtra(EXTRA_PURPOSE, purpose)
                .putExtra(EXTRA_NEXT, next)
    }
}

@Preview(showBackground = true, widthDp = 392, heightDp = 800)
@Composable
fun FaceVerificationPreview() {
    EAMSTheme {
        FaceVerificationScreen(
            state = FaceUiState(step = FaceStep.Ready, actions = listOf("BLINK", "TURN_LEFT")),
            imageCapture = null,
            hasCameraPermission = true,
            onGrantCameraPermission = {},
            onStartClicked = {},
            onRetryClicked = {},
            onContinueClicked = {},
            onEnrollClicked = {},
            onBackClicked = {}
        )
    }
}
