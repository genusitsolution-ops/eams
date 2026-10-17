package com.mark2day.eams.core.ui

import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.composed
import com.mark2day.eams.core.theme.CyanGradientButton
import com.mark2day.eams.core.theme.DashboardBgGradient
import com.mark2day.eams.core.theme.DisabledButtonBrush
import com.mark2day.eams.core.theme.ErrorContainer
import com.mark2day.eams.core.theme.ErrorRed
import com.mark2day.eams.core.theme.SuccessContainer
import com.mark2day.eams.core.theme.SuccessDark
import com.mark2day.eams.core.theme.TealBlue
import com.mark2day.eams.core.theme.TealCyan
import com.mark2day.eams.core.theme.TealInk
import com.mark2day.eams.core.theme.TextMuted
import com.mark2day.eams.core.theme.WarningAmber
import com.mark2day.eams.core.theme.WarningContainer

/**
 * The approved signed-in layout: dark-teal header with centred title (and optional back
 * button) above a white rounded sheet that holds the content.
 */
@Composable
fun TealScreen(
    title: String,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    applyStatusBarPadding: Boolean = true,
    sheetPadding: Dp = 20.dp,
    headerContent: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DashboardBgGradient)
            .then(if (applyStatusBarPadding) Modifier.statusBarsPadding() else Modifier)
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 12.dp)
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
            }
            Text(
                text = title,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )
            Row(modifier = Modifier.align(Alignment.CenterEnd), content = actions)
        }
        if (headerContent != null) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = headerContent
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = Color.White,
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(sheetPadding),
                content = content
            )
        }
    }
}

/**
 * The approved cyan gradient pill button, with a subtle press scale and a cross-fade between
 * its label and the progress indicator. The indicator only means "request in flight"; success
 * is shown by the screen after the server answers, never by the button.
 */
@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        interactionSource = interaction,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .pressScale(interaction),
        shape = RoundedCornerShape(26.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent
        ),
        contentPadding = PaddingValues(0.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (enabled || loading) CyanGradientButton else DisabledButtonBrush),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = if (loading) null else text,
                transitionSpec = { fadeIn(tween(MotionTokens.SHORT)) togetherWith fadeOut(tween(MotionTokens.SHORT)) },
                label = "buttonContent"
            ) { label ->
                if (label == null) {
                    CircularProgressIndicator(color = TealInk, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                } else {
                    Text(text = label, color = TealInk, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Shared motion durations (ms). Short on purpose: nothing waits for an animation to finish. */
object MotionTokens {
    const val SHORT = 150
    const val MEDIUM = 250
}

/**
 * True when the user has turned animations off (Settings → Accessibility → Remove animations,
 * or Developer options → Animator duration scale = 0). Compose already scales finite animations
 * by that setting; this flag is used to switch off looping effects (skeleton shimmer) entirely.
 */
@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
}

/** Subtle 3 % shrink while pressed — tactile feedback without delaying the click. */
fun Modifier.pressScale(interaction: MutableInteractionSource): Modifier = composed {
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 100, easing = FastOutSlowInEasing),
        label = "pressScale"
    )
    graphicsLayer { scaleX = scale; scaleY = scale }
}

/**
 * A [MessageBanner] that expands/fades in and out instead of popping, and is announced by
 * screen readers (polite live region) when it appears.
 */
@Composable
fun AnimatedBanner(text: String?, kind: BannerKind, modifier: Modifier = Modifier) {
    // Keep the last text while the exit animation runs.
    val last = remember { arrayOfNulls<String>(1) }
    if (text != null) last[0] = text
    AnimatedVisibility(
        visible = text != null,
        enter = fadeIn(tween(MotionTokens.MEDIUM)) + expandVertically(tween(MotionTokens.MEDIUM)),
        exit = fadeOut(tween(MotionTokens.SHORT)) + shrinkVertically(tween(MotionTokens.SHORT)),
        modifier = modifier
    ) {
        MessageBanner(
            text = last[0].orEmpty(),
            kind = kind,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
        )
    }
}

/** Grey placeholder block for first load; shimmers gently unless animations are off. */
@Composable
fun SkeletonBlock(modifier: Modifier = Modifier, height: Dp = 16.dp) {
    val reduced = rememberReducedMotion()
    val shimmerAlpha = if (reduced) {
        0.6f
    } else {
        val t = rememberInfiniteTransition(label = "skeleton")
        val a by t.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.85f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Reverse),
            label = "skeletonAlpha"
        )
        a
    }
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .graphicsLayer { alpha = shimmerAlpha }
            .background(Color(0xFFE3E8EA))
    )
}

@Composable
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = TealBlue
) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp),
        shape = RoundedCornerShape(24.dp)
    ) {
        Text(text = text, color = if (enabled) color else Color.Gray, fontWeight = FontWeight.SemiBold)
    }
}

enum class BannerKind { Error, Success, Info, Warning }

@Composable
fun MessageBanner(text: String, kind: BannerKind, modifier: Modifier = Modifier) {
    val (bg, fg, icon) = when (kind) {
        BannerKind.Error -> Triple(ErrorContainer, ErrorRed, Icons.Default.ErrorOutline)
        BannerKind.Success -> Triple(SuccessContainer, SuccessDark, Icons.Default.CheckCircle)
        BannerKind.Warning -> Triple(WarningContainer, WarningAmber, Icons.Default.WarningAmber)
        BannerKind.Info -> Triple(Color(0xFFE1F5FE), Color(0xFF01579B), Icons.Default.Info)
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(bg, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = text, color = fg, fontSize = 13.sp, lineHeight = 18.sp)
    }
}

@Composable
fun LoadingState(modifier: Modifier = Modifier, label: String? = null) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = TealCyan)
        if (label != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(text = label, color = TextMuted, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun EmptyState(icon: ImageVector, title: String, subtitle: String? = null, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 40.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = null, tint = Color(0xFFB0BEC5), modifier = Modifier.size(48.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = title, color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = TextAlign.Center)
        if (subtitle != null) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = subtitle, color = TextMuted, fontSize = 13.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
fun ErrorState(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(44.dp))
        Spacer(modifier = Modifier.height(12.dp))
        Text(text = message, color = Color.Black, fontSize = 14.sp, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(16.dp))
        SecondaryButton(text = "Retry", onClick = onRetry, modifier = Modifier.width(160.dp))
    }
}

@Composable
fun InfoRow(label: String, value: String?, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(text = label, color = TextMuted, fontSize = 13.sp, modifier = Modifier.weight(0.45f))
        Text(
            text = value?.takeIf { it.isNotBlank() } ?: "--",
            color = Color.Black,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.55f)
        )
    }
}

@Composable
fun StatusChip(text: String, color: Color, container: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(12.dp), color = container, modifier = modifier) {
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

/** Colour pair for attendance / leave / device status values sent by the server. */
fun statusColors(status: String?): Pair<Color, Color> = when (status?.uppercase()) {
    "PRESENT", "APPROVED", "VERIFIED", "ACTIVE", "INSIDE", "PASS" -> SuccessDark to SuccessContainer
    "PENDING", "PENDING_SECOND", "SECOND_DEVICE_PENDING", "HALF_DAY", "FLAGGED", "MISSING_CHECKOUT",
    "VERIFIED_REMOTE" -> WarningAmber to WarningContainer
    "ABSENT", "REJECTED", "BLOCKED", "CANCELLED", "OUTSIDE" -> ErrorRed to ErrorContainer
    else -> Color(0xFF01579B) to Color(0xFFE1F5FE)
}

/** `MISSING_CHECKOUT` → `Missing Checkout`. */
fun prettyStatus(status: String?): String =
    status?.lowercase()?.split('_')?.joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } } ?: "--"
