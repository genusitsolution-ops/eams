package com.mark2day.eams.feature.auth.presentation

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.tooling.preview.Preview
import com.mark2day.eams.core.theme.EAMSTheme
import com.mark2day.eams.core.ui.BaseActivity
import com.mark2day.eams.core.ui.clearTask
import com.mark2day.eams.feature.dashboard.presentation.MainActivity
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LoginActivity : BaseActivity() {
    private val viewModel: LoginViewModel by viewModels()
    override val routesSessionExpired: Boolean = false
    override val routesDeviceNotApproved: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            EAMSTheme {
                val state by viewModel.uiState.collectAsState()
                var showContactAdmin by remember { mutableStateOf(false) }

                LaunchedEffect(state.destination) {
                    if (state.destination == LoginDestination.ChangePassword) {
                        // Temporary password from HR: the employee must choose their own first.
                        startActivity(ChangePasswordActivity.intent(this@LoginActivity, forced = true).clearTask())
                        finish()
                        return@LaunchedEffect
                    }
                    val target = when (state.destination) {
                        LoginDestination.Dashboard -> MainActivity::class.java
                        LoginDestination.DeviceVerification -> DeviceVerificationActivity::class.java
                        LoginDestination.ChangePassword -> null
                        null -> null
                    }
                    if (target != null) {
                        startActivity(Intent(this@LoginActivity, target).clearTask())
                        finish()
                    }
                }

                LoginScreen(
                    state = state,
                    onGetOtpClicked = viewModel::requestOtp,
                    onResendClicked = viewModel::resendOtp,
                    onVerifyOtpClicked = viewModel::verifyOtp,
                    onChangeMobileClicked = viewModel::changeMobile,
                    onContactAdminClicked = { showContactAdmin = true },
                    onBackClicked = { finish() },
                    onModeChanged = viewModel::setMode,
                    onPasswordLoginClicked = viewModel::loginWithPassword
                )

                if (showContactAdmin) {
                    ContactAdminDialog(onDismiss = { showContactAdmin = false })
                }
            }
        }
    }
}

@Composable
private fun ContactAdminDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Need an account?") },
        text = {
            Text(
                "Accounts are created by your company's HR or administrator. Ask them to add your " +
                    "mobile number and approve your account, then log in here with that number — by OTP, " +
                    "or with a password if HR has given you one."
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("OK") } }
    )
}

@Preview(showBackground = true, widthDp = 392, heightDp = 800)
@Composable
fun LoginPreview() {
    EAMSTheme {
        LoginScreen(
            state = LoginUiState(),
            onGetOtpClicked = {},
            onResendClicked = {},
            onVerifyOtpClicked = {},
            onChangeMobileClicked = {},
            onContactAdminClicked = {},
            onBackClicked = {}
        )
    }
}
