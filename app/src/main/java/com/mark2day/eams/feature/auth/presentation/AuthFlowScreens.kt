package com.mark2day.eams.feature.auth.presentation

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mark2day.eams.core.theme.CyanGradientButton
import com.mark2day.eams.core.theme.DarkBgGradient
import com.mark2day.eams.core.ui.prettyStatus
import com.mark2day.eams.core.util.TimeUtils

@Composable
fun AuthBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBgGradient),
        contentAlignment = Alignment.Center
    ) {
        // Background abstract glowing waves
        Canvas(modifier = Modifier.fillMaxSize()) {
            val width = size.width
            val height = size.height

            val path1 = Path().apply {
                moveTo(0f, height * 0.78f)
                cubicTo(
                    width * 0.3f, height * 0.72f,
                    width * 0.7f, height * 0.88f,
                    width, height * 0.75f
                )
                lineTo(width, height)
                lineTo(0f, height)
                close()
            }
            drawPath(
                path = path1,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0x2200E5FF), Color(0x5500838F))
                )
            )
        }
        content()
    }
}

@Composable
private fun authFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Color(0xFF00E5FF),
    unfocusedBorderColor = Color.Transparent,
    disabledBorderColor = Color.Transparent,
    focusedContainerColor = Color.White,
    unfocusedContainerColor = Color.White,
    disabledContainerColor = Color(0xFFE0F7FA),
    focusedTextColor = Color.Black,
    unfocusedTextColor = Color.Black,
    disabledTextColor = Color(0xFF37474F)
)

@Composable
private fun AuthGradientButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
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
                .background(if (enabled) CyanGradientButton else Brush.horizontalGradient(listOf(Color(0xFF4E7A86), Color(0xFF5C8995)))),
            contentAlignment = Alignment.Center
        ) {
            Text(text = text, color = Color(0xFF030D16), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun LoginScreen(
    state: LoginUiState = LoginUiState(),
    onGetOtpClicked: (String) -> Unit,
    onResendClicked: () -> Unit,
    onVerifyOtpClicked: (String) -> Unit,
    onChangeMobileClicked: () -> Unit,
    onContactAdminClicked: () -> Unit,
    onBackClicked: () -> Unit,
    onModeChanged: (LoginMode) -> Unit = {},
    onPasswordLoginClicked: (mobile: String, password: String) -> Unit = { _, _ -> }
) {
    var mobileNumber by rememberSaveable { mutableStateOf("") }
    var otp by rememberSaveable { mutableStateOf("") }
    // The password lives only in this composition (not saved state) and is cleared on mode change.
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    val passwordMode = state.mode == LoginMode.Password
    LaunchedEffect(state.mode) { password = ""; showPassword = false }
    val focusManager = LocalFocusManager.current

    // A new OTP reference means any previously typed code is stale.
    LaunchedEffect(state.otpRef) { otp = "" }

    AuthBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            IconButton(onClick = onBackClicked) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Welcome Back",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Login to your account",
                color = Color(0xFF80DEEA),
                fontSize = 14.sp,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(28.dp))

            // v1.2.0 — sign-in method: OTP (default) or password set by HR / the administrator
            LoginModeSwitch(selected = state.mode, enabled = !state.isLoading, onSelected = onModeChanged)

            Spacer(modifier = Modifier.height(24.dp))

            // Mobile Number Field
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(text = "Mobile Number", color = Color(0xFF80DEEA), fontSize = 13.sp)
                if (state.otpRequested && !passwordMode) {
                    Text(
                        text = "Change",
                        color = Color(0xFF00E5FF),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline,
                        modifier = Modifier.clickable(enabled = !state.isLoading, onClick = onChangeMobileClicked)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = mobileNumber,
                onValueChange = { value -> mobileNumber = value.filter(Char::isDigit).take(15) },
                modifier = Modifier.fillMaxWidth(),
                enabled = (passwordMode || !state.otpRequested) && !state.isLoading,
                placeholder = { Text("Registered mobile number", color = Color.Gray) },
                leadingIcon = {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Phone, contentDescription = null, tint = Color(0xFF00B0FF), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("+91", color = Color.Black, fontWeight = FontWeight.SemiBold)
                    }
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Phone,
                    imeAction = if (passwordMode) ImeAction.Next else ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down) },
                    onDone = {
                        focusManager.clearFocus()
                        if (!state.otpRequested) onGetOtpClicked(mobileNumber)
                    }
                ),
                shape = RoundedCornerShape(12.dp),
                colors = authFieldColors(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (passwordMode) {
                Text(text = "Password", color = Color(0xFF80DEEA), fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { value -> password = value.take(64) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.isLoading,
                    placeholder = { Text("Password from HR or your own", color = Color.Gray) },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFF00B0FF), modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password",
                                tint = Color(0xFF546E7A)
                            )
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done, autoCorrectEnabled = false),
                    keyboardActions = KeyboardActions(onDone = {
                        focusManager.clearFocus()
                        onPasswordLoginClicked(mobileNumber, password)
                    }),
                    shape = RoundedCornerShape(12.dp),
                    colors = authFieldColors(),
                    singleLine = true
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Forgot your password? Sign in with OTP, or ask HR to reset it.",
                    color = Color(0xFF80DEEA),
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(32.dp))
                AuthGradientButton(
                    text = when {
                        state.isLoading -> "Signing in…"
                        state.passwordLockedFor > 0 -> "Locked — try again in ${TimeUtils.formatCountdown(state.passwordLockedFor)}"
                        else -> "Sign in"
                    },
                    enabled = !state.isLoading && state.passwordLockedFor == 0 && mobileNumber.length >= 10 && password.isNotBlank(),
                    onClick = {
                        focusManager.clearFocus()
                        onPasswordLoginClicked(mobileNumber, password)
                    }
                )
            } else {
            // OTP Field
            Text(text = "OTP", color = Color(0xFF80DEEA), fontSize = 13.sp)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = otp,
                onValueChange = { value -> otp = value.filter(Char::isDigit).take(8) },
                modifier = Modifier.fillMaxWidth(),
                enabled = state.otpRequested && !state.isLoading,
                placeholder = { Text(if (state.otpRequested) "Enter OTP" else "Tap Get OTP first", color = Color.Gray) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    focusManager.clearFocus()
                    onVerifyOtpClicked(otp)
                }),
                shape = RoundedCornerShape(12.dp),
                colors = authFieldColors(),
                singleLine = true
            )

            if (state.testMode) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Test mode is on for this number on the server. No SMS is sent.",
                    color = Color(0xFFFFCC80),
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            if (!state.otpRequested) {
                AuthGradientButton(
                    text = if (state.isLoading) "Sending…" else "Get OTP",
                    enabled = !state.isLoading && mobileNumber.length >= 10,
                    onClick = {
                        focusManager.clearFocus()
                        onGetOtpClicked(mobileNumber)
                    }
                )
            } else {
                AuthGradientButton(
                    text = if (state.isLoading) "Verifying…" else "Verify OTP",
                    enabled = !state.isLoading && otp.length >= 4,
                    onClick = {
                        focusManager.clearFocus()
                        onVerifyOtpClicked(otp)
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = onResendClicked,
                    enabled = !state.isLoading && state.resendIn == 0,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (state.resendIn > 0) "Resend OTP in ${state.resendIn}s" else "Resend OTP",
                        color = if (state.resendIn > 0) Color(0xFF80DEEA) else Color(0xFF00E5FF),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            } // end OTP mode

            val feedback = state.error ?: state.message
            if (feedback != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = feedback,
                    color = if (state.error != null) Color(0xFFFF8A80) else Color(0xFF80DEEA),
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(top = 24.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Don't have an account? ",
                    color = Color(0xFF00E5FF),
                    fontSize = 13.sp
                )
                TextButton(
                    onClick = onContactAdminClicked,
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = "Contact Admin",
                        color = Color(0xFF00E5FF),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline
                    )
                }
            }
        }
    }
}

/** v1.2.0 — two-option switch between OTP and password sign-in, in the TEAL login style. */
@Composable
fun LoginModeSwitch(selected: LoginMode, enabled: Boolean, onSelected: (LoginMode) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .background(Color(0x3300E5FF), RoundedCornerShape(22.dp))
            .border(1.dp, Color(0x6600E5FF), RoundedCornerShape(22.dp))
            .padding(4.dp)
    ) {
        listOf(LoginMode.Otp to "OTP", LoginMode.Password to "Password").forEach { (mode, label) ->
            val isSelected = selected == mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(if (isSelected) Color(0xFF00E5FF) else Color.Transparent, RoundedCornerShape(18.dp))
                    .clickable(enabled = enabled, role = Role.Tab) { onSelected(mode) }
                    .semantics {
                        this.selected = isSelected
                        contentDescription = "Sign in with $label"
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    color = if (isSelected) Color(0xFF030D16) else Color.White,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 14.sp
                )
            }
        }
    }
}

/** State shown on the Device Verification screen (A-04). */
data class DeviceVerificationUiState(
    val deviceUuid: String = "",
    val isLoading: Boolean = false,
    /** Raw server status: APPROVED, PENDING, PENDING_SECOND, REJECTED, BLOCKED, DEACTIVATED. */
    val status: String? = null,
    val rejectionReason: String? = null,
    val requestStatus: String? = null,
    val requestedAt: String? = null,
    val requestRemarks: String? = null,
    val message: String? = null,
    val error: String? = null,
    val requestSubmitted: Boolean = false
) {
    val isApproved: Boolean get() = status == "APPROVED"
    val isRefused: Boolean get() = status == "REJECTED" || status == "BLOCKED"
}

@Composable
fun DeviceVerificationScreen(
    state: DeviceVerificationUiState = DeviceVerificationUiState(),
    onRequestAccessClicked: (String) -> Unit,
    onRefreshClicked: () -> Unit,
    onContinueClicked: () -> Unit,
    onLogoutClicked: () -> Unit
) {
    var showReasonDialog by remember { mutableStateOf(false) }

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
            Box(modifier = Modifier.fillMaxWidth().height(48.dp)) {
                Text(
                    text = "Device Verification",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Glowing phone icon in circle
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .background(Color(0x2200E5FF), CircleShape)
                    .border(2.dp, Color(0xFF00E5FF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(80.dp)
                        .border(2.dp, Color(0xFF00E5FF), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .padding(top = 8.dp)
                            .width(24.dp)
                            .height(40.dp)
                            .background(Color(0x5500E5FF), RoundedCornerShape(2.dp))
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            val headline = when {
                state.isApproved -> "This device has been approved.\nPlease log in again to continue."
                state.isRefused -> "This device was not approved." +
                    (state.rejectionReason?.let { "\nReason: $it" } ?: "") + "\nPlease contact HR."
                state.status == null && state.isLoading -> "Checking device status…"
                else -> "This device is not approved.\nPlease wait for admin approval or contact HR."
            }
            Text(
                text = headline,
                color = Color(0xFF80DEEA),
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )

            if (state.status != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Status: ${prettyStatus(state.status)}" +
                        (state.requestStatus?.let { "  •  Request: ${prettyStatus(it)}" } ?: ""),
                    color = Color.White,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
                state.requestedAt?.let {
                    Text(
                        text = "Requested ${TimeUtils.formatIsoDateTime(it)}",
                        color = Color(0xFF80DEEA),
                        fontSize = 12.sp
                    )
                }
                state.requestRemarks?.takeIf { it.isNotBlank() }?.let {
                    Text(text = "Remarks: $it", color = Color(0xFF80DEEA), fontSize = 12.sp, textAlign = TextAlign.Center)
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Device ID Box
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Text(text = "Device ID", color = Color(0xFF80DEEA), fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = state.deviceUuid,
                    onValueChange = {},
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = authFieldColors(),
                    singleLine = true
                )
            }

            val feedback = state.error ?: state.message
            if (feedback != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = feedback,
                    color = if (state.error != null) Color(0xFFFF8A80) else Color(0xFF80DEEA),
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(32.dp))

            when {
                state.isApproved -> AuthGradientButton(text = "Log In Again", enabled = true, onClick = onContinueClicked)
                state.isRefused -> Unit
                else -> AuthGradientButton(
                    text = if (state.requestSubmitted) "Request Sent" else "Request Access",
                    enabled = !state.isLoading && !state.requestSubmitted,
                    onClick = { showReasonDialog = true }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (!state.isApproved) {
                TextButton(onClick = onRefreshClicked, enabled = !state.isLoading) {
                    Text(if (state.isLoading) "Checking…" else "Check Status", color = Color(0xFF00E5FF), fontWeight = FontWeight.SemiBold)
                }
            }
            TextButton(onClick = onLogoutClicked) {
                Text("Log Out", color = Color(0xFFFF8A80), fontWeight = FontWeight.SemiBold)
            }
        }
    }

    if (showReasonDialog) {
        RequestAccessDialog(
            onDismiss = { showReasonDialog = false },
            onSubmit = { reason ->
                showReasonDialog = false
                onRequestAccessClicked(reason)
            }
        )
    }
}

@Composable
private fun RequestAccessDialog(onDismiss: () -> Unit, onSubmit: (String) -> Unit) {
    var reason by rememberSaveable { mutableStateOf("") }
    val valid = reason.trim().length >= 5
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Request device access") },
        text = {
            Column {
                Text("Tell your administrator why you need this device (for example, a new phone).", fontSize = 13.sp)
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(500) },
                    label = { Text("Reason") },
                    supportingText = { Text("At least 5 characters") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSubmit(reason.trim()) }, enabled = valid) { Text("Submit") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
