package com.mark2day.eams.feature.verification.presentation

import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mark2day.eams.core.camera.ImageUtils
import com.mark2day.eams.core.network.ApiResult
import com.mark2day.eams.core.network.ErrorCodes
import com.mark2day.eams.feature.attendance.data.AttendanceRepository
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

enum class FaceStep {
    /** Requesting a liveness challenge from the server. */
    Preparing,
    /** Challenge received; waiting for the user to start. */
    Ready,
    /** Prompting the challenge actions and capturing. */
    Capturing,
    /** Uploading to liveness / face verification. */
    Verifying,
    /** Both checks passed; event ids are ready for check-in. */
    Verified,
    /** A recoverable failure; the user can try again with a new challenge. */
    Failed,
    /** Provider not configured, or face attendance disabled: stop, never fall back. */
    Unavailable,
    /** No active face enrollment for this employee. */
    NotEnrolled
}

data class FaceUiState(
    val step: FaceStep = FaceStep.Preparing,
    val actions: List<String> = emptyList(),
    val prompt: String? = null,
    val livenessPassed: Boolean = false,
    val facePassed: Boolean = false,
    val selfieCaptured: Boolean = false,
    val error: String? = null,
    val attempts: Int = 0,
    val livenessEventId: Long? = null,
    val faceEventId: Long? = null,
    /** Elapsed-realtime when face verification passed; evidence expires 120 s after it. */
    val verifiedAtElapsed: Long? = null
) {
    val canRetry: Boolean get() = attempts < MAX_ATTEMPTS

    companion object {
        const val MAX_ATTEMPTS = 3
    }
}

/**
 * Liveness → face verification chain (`face/liveness/challenge` → `face/liveness` →
 * `face/verify`). The app prompts the server's challenge actions and uploads the captured
 * frames; the server's provider decides liveness and match. Nothing is faked on the device:
 * if the provider is unavailable the flow stops.
 */
@HiltViewModel
class FaceVerificationViewModel @Inject constructor(
    private val repository: AttendanceRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {
    private val _state = MutableStateFlow(FaceUiState())
    val state = _state.asStateFlow()

    private var purpose: String? = null
    private var challengeId: String? = null

    fun init(purpose: String) {
        if (this.purpose != null) return
        this.purpose = purpose
        newChallenge()
    }

    fun retry() {
        if (!_state.value.canRetry) return
        _state.update {
            it.copy(livenessPassed = false, facePassed = false, selfieCaptured = false, error = null, prompt = null)
        }
        newChallenge()
    }

    private fun newChallenge() {
        val p = purpose ?: return
        _state.update { it.copy(step = FaceStep.Preparing, error = null) }
        viewModelScope.launch {
            when (val result = repository.livenessChallenge(p)) {
                is ApiResult.Success -> {
                    val c = result.data
                    challengeId = c?.challengeId
                    when {
                        c?.providerAvailable == false -> _state.update {
                            it.copy(
                                step = FaceStep.Unavailable,
                                error = ErrorCodes.friendly(ErrorCodes.FACE_PROVIDER_UNAVAILABLE)
                            )
                        }
                        c?.challengeId.isNullOrBlank() -> _state.update {
                            it.copy(step = FaceStep.Failed, error = "Could not start verification. Please try again.")
                        }
                        else -> _state.update { it.copy(step = FaceStep.Ready, actions = c?.actions.orEmpty()) }
                    }
                }
                is ApiResult.Failure -> handleFailure(result.error.code, result.error.userMessage())
            }
        }
    }

    /**
     * Runs the capture sequence. [capture] takes one photo with the in-app camera and returns
     * the raw file (or null if the camera failed).
     */
    fun start(capture: suspend (name: String) -> File?) {
        val p = purpose ?: return
        val challenge = challengeId ?: return
        if (_state.value.step != FaceStep.Ready) return
        _state.update { it.copy(step = FaceStep.Capturing, error = null, attempts = it.attempts + 1) }

        viewModelScope.launch {
            val dir = File(appContext.cacheDir, "verification").apply { mkdirs() }
            val created = mutableListOf<File>()
            try {
                // 1. Liveness: prompt each server-chosen action, capturing a frame after the last.
                for (action in _state.value.actions) {
                    _state.update { it.copy(prompt = actionPrompt(action)) }
                    delay(ACTION_PROMPT_MS)
                }
                _state.update { it.copy(prompt = "Hold still…") }
                val rawFrame = capture("frame") ?: return@launch cameraFailed()
                created += rawFrame
                val frame = prepare(rawFrame, dir, "frame").also { created += it }

                _state.update { it.copy(step = FaceStep.Verifying, prompt = "Checking liveness…") }
                val liveness = when (val r = repository.livenessVerify(challenge, frame)) {
                    is ApiResult.Success -> r.data
                    is ApiResult.Failure -> return@launch handleFailure(r.error.code, r.error.userMessage())
                }
                val livenessId = liveness?.livenessEventId
                    ?: return@launch handleFailure(ErrorCodes.BAD_RESPONSE, "Liveness result was incomplete. Please try again.")
                _state.update { it.copy(livenessPassed = true, livenessEventId = livenessId) }

                // 2. Face match on a fresh selfie bound to the passed liveness event.
                _state.update { it.copy(step = FaceStep.Capturing, prompt = "Look straight at the camera") }
                delay(SELFIE_PROMPT_MS)
                val rawSelfie = capture("selfie") ?: return@launch cameraFailed()
                created += rawSelfie
                val selfie = prepare(rawSelfie, dir, "selfie").also { created += it }
                _state.update { it.copy(selfieCaptured = true, step = FaceStep.Verifying, prompt = "Matching your face…") }

                when (val r = repository.faceVerify(p, livenessId, selfie)) {
                    is ApiResult.Success -> {
                        val faceId = r.data?.faceEventId
                        if (faceId == null) {
                            handleFailure(ErrorCodes.BAD_RESPONSE, "Face result was incomplete. Please try again.")
                        } else {
                            _state.update {
                                it.copy(
                                    step = FaceStep.Verified,
                                    facePassed = true,
                                    faceEventId = faceId,
                                    prompt = null,
                                    verifiedAtElapsed = SystemClock.elapsedRealtime()
                                )
                            }
                        }
                    }
                    is ApiResult.Failure -> handleFailure(r.error.code, r.error.userMessage())
                }
            } finally {
                // Selfies are personal data: never keep them on the device after upload.
                withContext(Dispatchers.IO) { created.forEach { runCatching { it.delete() } } }
            }
        }
    }

    private suspend fun prepare(raw: File, dir: File, name: String): File =
        withContext(Dispatchers.IO) { ImageUtils.prepareForUpload(raw, dir, name) }

    private fun cameraFailed() {
        _state.update { it.copy(step = FaceStep.Failed, prompt = null, error = "The camera could not take a photo. Please try again.") }
    }

    private fun handleFailure(code: String, message: String) {
        val step = when (code) {
            ErrorCodes.FACE_PROVIDER_UNAVAILABLE, ErrorCodes.FACE_MODE_DISABLED -> FaceStep.Unavailable
            ErrorCodes.FACE_NOT_ENROLLED -> FaceStep.NotEnrolled
            else -> FaceStep.Failed
        }
        val text = when (code) {
            ErrorCodes.LIVENESS_FAILED -> "Liveness check failed. Follow the on-screen actions in good light and try again."
            ErrorCodes.FACE_MISMATCH -> "Your face did not match the enrolled photo. Try again facing the camera in good light."
            ErrorCodes.FACE_NOT_ENROLLED -> "Your face is not enrolled yet. Enroll your face first, then mark attendance."
            else -> message
        }
        _state.update { it.copy(step = step, prompt = null, error = text) }
    }

    private fun actionPrompt(action: String): String = when (action.uppercase()) {
        "BLINK" -> "Blink your eyes"
        "TURN_LEFT" -> "Turn your head to the left"
        "TURN_RIGHT" -> "Turn your head to the right"
        "SMILE" -> "Smile"
        "NOD" -> "Nod your head"
        else -> action.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
    }

    private companion object {
        const val ACTION_PROMPT_MS = 2_500L
        const val SELFIE_PROMPT_MS = 1_500L
    }
}
