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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import com.mark2day.eams.core.theme.EAMSTheme
import com.mark2day.eams.core.ui.BaseActivity
import com.mark2day.eams.feature.attendance.model.VerificationPurpose
import com.mark2day.eams.feature.verification.presentation.FaceVerificationActivity
import dagger.hilt.android.AndroidEntryPoint

/** Check-In / Check-Out after face verification (approved design A-07, A-08). */
@AndroidEntryPoint
class CheckInActivity : BaseActivity() {
    private val viewModel: CheckInViewModel by viewModels()
    private var hasLocationPermission by mutableStateOf(false)

    private val locationPermission = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true
        hasLocationPermission = granted
        viewModel.onPermissionResult(granted)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val purpose = intent.getStringExtra(EXTRA_PURPOSE) ?: VerificationPurpose.CHECK_IN
        val faceId = intent.getLongExtra(EXTRA_FACE_ID, -1)
        val livenessId = intent.getLongExtra(EXTRA_LIVENESS_ID, -1)
        val verifiedAt = intent.getLongExtra(EXTRA_VERIFIED_AT, 0)
        if (faceId <= 0 || livenessId <= 0) {
            // Never reachable without a completed face verification.
            finish()
            return
        }
        viewModel.init(purpose, faceId, livenessId, verifiedAt)

        hasLocationPermission = isLocationGranted()
        if (savedInstanceState == null) {
            if (hasLocationPermission) viewModel.locate() else requestLocation()
        }

        setContent {
            EAMSTheme {
                val state by viewModel.state.collectAsState()
                CheckInScreen(
                    state = state,
                    showMyLocation = hasLocationPermission,
                    onCheckInClicked = viewModel::submit,
                    onRetryLocation = {
                        if (isLocationGranted()) viewModel.locate() else requestLocation()
                    },
                    onGrantPermission = ::requestLocation,
                    onOpenLocationSettings = {
                        startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    },
                    onVerifyAgain = {
                        startActivity(FaceVerificationActivity.intent(this, purpose))
                        finish()
                    },
                    onDone = { finish() },
                    onBackClicked = { finish() }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hasLocationPermission = isLocationGranted()
    }

    private fun requestLocation() {
        locationPermission.launch(
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        )
    }

    private fun isLocationGranted() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    companion object {
        private const val EXTRA_PURPOSE = "purpose"
        private const val EXTRA_FACE_ID = "face_event_id"
        private const val EXTRA_LIVENESS_ID = "liveness_event_id"
        private const val EXTRA_VERIFIED_AT = "verified_at_elapsed"

        fun intent(context: Context, purpose: String, faceEventId: Long, livenessEventId: Long, verifiedAtElapsed: Long): Intent =
            Intent(context, CheckInActivity::class.java)
                .putExtra(EXTRA_PURPOSE, purpose)
                .putExtra(EXTRA_FACE_ID, faceEventId)
                .putExtra(EXTRA_LIVENESS_ID, livenessEventId)
                .putExtra(EXTRA_VERIFIED_AT, verifiedAtElapsed)
    }
}

@Preview(showBackground = true, widthDp = 392, heightDp = 800)
@Composable
fun CheckInPreview() {
    EAMSTheme {
        CheckInScreen(
            state = CheckInUiState(secondsLeft = 90),
            showMyLocation = false,
            onCheckInClicked = {},
            onRetryLocation = {},
            onGrantPermission = {},
            onOpenLocationSettings = {},
            onVerifyAgain = {},
            onDone = {},
            onBackClicked = {}
        )
    }
}
