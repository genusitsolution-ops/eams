package com.mark2day.eams.feature.verification.presentation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.camera.core.ImageCapture
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mark2day.eams.core.camera.ImageUtils
import com.mark2day.eams.core.camera.capture
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.ErrorCodes
import com.mark2day.eams.core.theme.EAMSTheme
import com.mark2day.eams.core.ui.BaseActivity
import com.mark2day.eams.core.ui.prettyStatus
import com.mark2day.eams.feature.attendance.data.AttendanceRepository
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject

/**
 * Face Enrollment (A-05): one reference selfie via `POST /face/enroll`. The server stores it as
 * PENDING for HR review (or REJECTED); the app never marks itself enrolled.
 */
@HiltViewModel
class FaceEnrollmentViewModel @Inject constructor(
    private val repository: AttendanceRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {
    private val _state = MutableStateFlow(FaceUiState(step = FaceStep.Preparing))
    val state = _state.asStateFlow()

    init { loadStatus() }

    private fun loadStatus() {
        viewModelScope.launch {
            when (val r = repository.enrollStatus()) {
                is ApiResult.Success -> {
                    val s = r.data
                    _state.update {
                        when {
                            s?.providerAvailable == false -> it.copy(
                                step = FaceStep.Unavailable,
                                error = ErrorCodes.friendly(ErrorCodes.FACE_PROVIDER_UNAVAILABLE)
                            )
                            s?.status == "ACTIVE" -> it.copy(
                                step = FaceStep.Verified, selfieCaptured = true,
                                prompt = "Your face is already enrolled and active."
                            )
                            s?.status == "PENDING" -> it.copy(
                                step = FaceStep.Ready,
                                prompt = "An enrollment is awaiting HR review. You can submit a new photo if needed."
                            )
                            s?.status == "REJECTED" -> it.copy(
                                step = FaceStep.Ready,
                                prompt = "Your last enrollment was rejected" +
                                    (s?.rejectionReason?.let { reason -> ": $reason" } ?: "") + ". Please take a new photo."
                            )
                            else -> it.copy(step = FaceStep.Ready, prompt = "Position your face inside the circle")
                        }
                    }
                }
                is ApiResult.Failure -> _state.update {
                    it.copy(step = FaceStep.Ready, prompt = "Position your face inside the circle", error = null)
                }
            }
        }
    }

    fun enroll(capture: suspend (String) -> File?) {
        if (_state.value.step != FaceStep.Ready && _state.value.step != FaceStep.Failed) return
        _state.update { it.copy(step = FaceStep.Capturing, prompt = "Look straight at the camera", error = null) }
        viewModelScope.launch {
            val dir = File(appContext.cacheDir, "verification").apply { mkdirs() }
            val created = mutableListOf<File>()
            try {
                delay(1_200)
                val raw = capture("enroll") ?: run {
                    _state.update { it.copy(step = FaceStep.Failed, prompt = null, error = "The camera could not take a photo. Please try again.") }
                    return@launch
                }
                created += raw
                val photo = withContext(Dispatchers.IO) { ImageUtils.prepareForUpload(raw, dir, "enroll") }
                created += photo
                _state.update { it.copy(step = FaceStep.Verifying, selfieCaptured = true, prompt = "Uploading…") }
                when (val r = repository.enrollFace(photo)) {
                    is ApiResult.Success -> {
                        val status = r.data?.status
                        _state.update {
                            it.copy(
                                step = if (status == "REJECTED") FaceStep.Failed else FaceStep.Verified,
                                prompt = r.data?.message ?: r.message ?: "Enrollment status: ${prettyStatus(status)}",
                                error = if (status == "REJECTED") "Enrollment rejected. Retake the photo in good light." else null
                            )
                        }
                    }
                    is ApiResult.Failure -> _state.update {
                        it.copy(
                            step = if (r.error.code == ErrorCodes.FACE_PROVIDER_UNAVAILABLE) FaceStep.Unavailable else FaceStep.Failed,
                            prompt = null,
                            error = r.error.userMessage(),
                            selfieCaptured = false
                        )
                    }
                }
            } finally {
                withContext(Dispatchers.IO) { created.forEach { runCatching { it.delete() } } }
            }
        }
    }

    fun reset() {
        _state.update { it.copy(step = FaceStep.Ready, error = null, selfieCaptured = false, prompt = "Position your face inside the circle") }
    }
}

@AndroidEntryPoint
class FaceEnrollmentActivity : BaseActivity() {
    private val viewModel: FaceEnrollmentViewModel by viewModels()
    private var hasCameraPermission by mutableStateOf(false)
    private val imageCapture: ImageCapture by lazy { ImageCapture.Builder().build() }
    private val cameraPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        hasCameraPermission = isCameraGranted()
        if (!hasCameraPermission && savedInstanceState == null) cameraPermission.launch(Manifest.permission.CAMERA)

        setContent {
            EAMSTheme {
                val state by viewModel.state.collectAsState()
                val doneLabelState = if (state.step == FaceStep.Verified) state.copy(error = null) else state
                FaceVerificationScreen(
                    title = "Face Enrollment",
                    state = doneLabelState,
                    imageCapture = imageCapture,
                    hasCameraPermission = hasCameraPermission,
                    onGrantCameraPermission = { cameraPermission.launch(Manifest.permission.CAMERA) },
                    onStartClicked = {
                        val dir = File(cacheDir, "verification").apply { mkdirs() }
                        viewModel.enroll { name -> imageCapture.capture(this, dir, name) }
                    },
                    onRetryClicked = viewModel::reset,
                    onContinueClicked = { finish() },
                    onEnrollClicked = viewModel::reset,
                    onBackClicked = { finish() },
                    showLivenessItems = false,
                    startLabel = "Take Photo"
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hasCameraPermission = isCameraGranted()
    }

    private fun isCameraGranted() =
        ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
}
