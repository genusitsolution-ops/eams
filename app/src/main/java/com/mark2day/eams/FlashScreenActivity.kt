package com.mark2day.eams

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mark2day.eams.core.theme.EAMSTheme
import com.mark2day.eams.core.ui.BaseActivity
import com.mark2day.eams.core.ui.BrandingLogo
import com.mark2day.eams.core.ui.clearTask
import com.mark2day.eams.feature.auth.presentation.AuthBackground
import com.mark2day.eams.feature.auth.presentation.ChangePasswordActivity
import com.mark2day.eams.feature.auth.presentation.DeviceVerificationActivity
import com.mark2day.eams.feature.auth.presentation.LoginActivity
import com.mark2day.eams.feature.auth.presentation.SplashState
import com.mark2day.eams.feature.auth.presentation.SplashViewModel
import com.mark2day.eams.feature.dashboard.presentation.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay

/**
 * Launch screen. Location and camera permissions are no longer requested here: they are asked
 * for at the moment attendance needs them, with an explanation.
 */
@AndroidEntryPoint
class FlashScreenActivity : BaseActivity() {
    private val viewModel: SplashViewModel by viewModels()
    override val routesSessionExpired: Boolean = false
    override val routesDeviceNotApproved: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            EAMSTheme {
                val state by viewModel.state.collectAsState()
                var animationDone by remember { mutableStateOf(false) }

                LaunchedEffect(state, animationDone) {
                    if (!animationDone) return@LaunchedEffect
                    when (val s = state) {
                        SplashState.GoLogin -> navigateTo(LoginActivity::class.java)
                        SplashState.GoDeviceVerification -> navigateTo(DeviceVerificationActivity::class.java)
                        SplashState.GoDashboard -> navigateTo(MainActivity::class.java)
                        SplashState.GoChangePassword -> {
                            startActivity(ChangePasswordActivity.intent(this@FlashScreenActivity, forced = true).clearTask())
                            finish()
                        }
                        is SplashState.ForceUpdate -> showForceUpdate(s.minVersion)
                        else -> Unit
                    }
                }

                FlashScreenContent(
                    onTimeout = { animationDone = true },
                    errorMessage = (state as? SplashState.Error)?.message,
                    checking = animationDone && state == SplashState.Checking,
                    onRetry = viewModel::start
                )
            }
        }
    }

    private fun navigateTo(destination: Class<*>) {
        startActivity(Intent(this, destination).clearTask())
        finish()
    }
}

@Composable
fun FlashScreenContent(
    onTimeout: () -> Unit = {},
    errorMessage: String? = null,
    checking: Boolean = false,
    onRetry: () -> Unit = {}
) {
    val alphaAnim = remember { Animatable(0f) }

    LaunchedEffect(key1 = true) {
        alphaAnim.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1000)
        )
        delay(1500L)
        onTimeout()
    }

    AuthBackground {
        // Center Content
        Column(
            modifier = Modifier
                .alpha(alphaAnim.value)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Leaping Person Icon / Art representation
            Box(
                modifier = Modifier.size(120.dp),
                contentAlignment = Alignment.Center
            ) {
                // Super-Admin-managed logo when one is set; the drawn mark otherwise.
                BrandingLogo(
                    modifier = Modifier.size(104.dp),
                    contentDescription = "Logo",
                    fallback = { DefaultSplashMark() }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "TEAL",
                color = Color(0xFF00E5FF),
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 8.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Employee Attendance",
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 1.sp
            )

            Spacer(modifier = Modifier.height(48.dp))

            Text(
                text = "Secure  •  Smart  •  Reliable",
                color = Color(0xFF80DEEA),
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 1.5.sp
            )

            if (checking) {
                Spacer(modifier = Modifier.height(24.dp))
                CircularProgressIndicator(color = Color(0xFF00E5FF), modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = errorMessage,
                    color = Color.White,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center
                )
                TextButton(onClick = onRetry) {
                    Text("Retry", color = Color(0xFF00E5FF))
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 392, heightDp = 800)
@Composable
fun FlashScreenPreview() {
    EAMSTheme {
        FlashScreenContent()
    }
}

/**
 * The mark this screen has always drawn. Unchanged — it is now the fallback, shown
 * whenever no server logo is set, the device is offline, or the fetch fails.
 */
@Composable
private fun DefaultSplashMark() {
    Box(modifier = Modifier.size(120.dp), contentAlignment = Alignment.Center) {
                Canvas(modifier = Modifier.size(120.dp)) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    // Glowing background aura
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x6600E5FF), Color.Transparent),
                            radius = size.width * 0.6f
                        ),
                        radius = size.width * 0.6f,
                        center = center
                    )
                }

                // Stylized Leaping Figure drawn with Canvas arcs/paths for high fidelity
                Canvas(modifier = Modifier.size(80.dp)) {
                    val w = size.width
                    val h = size.height
                    val cyan = Color(0xFF00E5FF)

                    // Head
                    drawCircle(
                        color = cyan,
                        radius = 9.dp.toPx(),
                        center = Offset(w * 0.52f, h * 0.28f)
                    )

                    // Body / Torso & Limbs dynamic leap path
                    val leapPath = Path().apply {
                        moveTo(w * 0.52f, h * 0.38f)
                        cubicTo(w * 0.45f, h * 0.5f, w * 0.35f, h * 0.45f, w * 0.25f, h * 0.38f)
                        moveTo(w * 0.52f, h * 0.38f)
                        cubicTo(w * 0.58f, h * 0.48f, w * 0.65f, h * 0.4f, w * 0.78f, h * 0.32f)
                        moveTo(w * 0.5f, h * 0.37f)
                        quadraticTo(w * 0.48f, h * 0.6f, w * 0.42f, h * 0.72f)
                        moveTo(w * 0.48f, h * 0.55f)
                        quadraticTo(w * 0.58f, h * 0.65f, w * 0.65f, h * 0.78f)
                    }
                    drawPath(
                        path = leapPath,
                        color = cyan,
                        style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
    }
}
