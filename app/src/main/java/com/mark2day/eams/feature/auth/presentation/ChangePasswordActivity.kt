package com.mark2day.eams.feature.auth.presentation

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.mark2day.eams.core.theme.EAMSTheme
import com.mark2day.eams.core.ui.BannerKind
import com.mark2day.eams.core.ui.BaseActivity
import com.mark2day.eams.core.ui.GradientButton
import com.mark2day.eams.core.ui.MessageBanner
import com.mark2day.eams.core.ui.TealScreen
import com.mark2day.eams.core.ui.clearTask
import com.mark2day.eams.feature.auth.model.PasswordPolicy
import com.mark2day.eams.feature.dashboard.presentation.MainActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

/**
 * v1.2.0 — Change / set password (A-20).
 *  forced = true : opened after signing in with a temporary password (or when the server answers
 *                  E_PASSWORD_CHANGE_REQUIRED). Back is disabled; the only other way out is Log out.
 *  hasPassword   : false when an employee who signed in with OTP sets a first password.
 */
@AndroidEntryPoint
class ChangePasswordActivity : BaseActivity() {
    private val viewModel: ChangePasswordViewModel by viewModels()
    override val routesPasswordChange: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val forced = intent.getBooleanExtra(EXTRA_FORCED, false)
        val hasPassword = intent.getBooleanExtra(EXTRA_HAS_PASSWORD, true)
        val mobile = intent.getStringExtra(EXTRA_MOBILE)
        if (forced) {
            onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    Toast.makeText(this@ChangePasswordActivity, "Set a new password, or log out.", Toast.LENGTH_SHORT).show()
                }
            })
        }
        setContent {
            EAMSTheme {
                val state by viewModel.state.collectAsState()
                LaunchedEffect(state.done) {
                    if (!state.done) return@LaunchedEffect
                    Toast.makeText(this@ChangePasswordActivity, "Password saved", Toast.LENGTH_SHORT).show()
                    if (forced) {
                        val next = if (viewModel.nextIsDashboard()) MainActivity::class.java else DeviceVerificationActivity::class.java
                        startActivity(Intent(this@ChangePasswordActivity, next).clearTask())
                    }
                    finish()
                }
                ChangePasswordScreen(
                    state = state,
                    forced = forced,
                    requireCurrent = forced || hasPassword,
                    onBack = if (forced) null else ({ finish() }),
                    onSubmit = { cur, new, confirm -> viewModel.submit(cur, new, confirm, forced || hasPassword, mobile) },
                    onLogout = {
                        lifecycleScope.launch {
                            viewModel.logout()
                            startActivity(Intent(this@ChangePasswordActivity, LoginActivity::class.java).clearTask())
                            finish()
                        }
                    }
                )
            }
        }
    }

    companion object {
        private const val EXTRA_FORCED = "forced"
        private const val EXTRA_HAS_PASSWORD = "has_password"
        private const val EXTRA_MOBILE = "mobile"

        fun intent(context: Context, forced: Boolean, hasPassword: Boolean = true, mobile: String? = null): Intent =
            Intent(context, ChangePasswordActivity::class.java)
                .putExtra(EXTRA_FORCED, forced)
                .putExtra(EXTRA_HAS_PASSWORD, hasPassword)
                .putExtra(EXTRA_MOBILE, mobile)
    }
}

@Composable
fun ChangePasswordScreen(
    state: ChangePasswordUiState,
    forced: Boolean,
    requireCurrent: Boolean,
    onBack: (() -> Unit)?,
    onSubmit: (current: String?, new: String, confirm: String) -> Unit,
    onLogout: () -> Unit
) {
    var current by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var show by remember { mutableStateOf(false) }

    TealScreen(title = if (requireCurrent) "Change Password" else "Set Password", onBack = onBack) {
        Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (forced) {
                MessageBanner(
                    text = "You signed in with a temporary password from HR. Choose your own password to continue.",
                    kind = BannerKind.Info
                )
            }
            if (requireCurrent) {
                PasswordField(label = if (forced) "Temporary password" else "Current password", value = current, onChange = { current = it },
                    show = show, onToggle = { show = !show }, isError = state.errorField == "current_password", enabled = !state.isLoading)
            }
            PasswordField(label = "New password", value = new, onChange = { new = it }, show = show, onToggle = { show = !show },
                isError = state.errorField == "new_password", enabled = !state.isLoading)
            PasswordField(label = "Repeat new password", value = confirm, onChange = { confirm = it }, show = show, onToggle = { show = !show },
                isError = state.errorField == "new_password", enabled = !state.isLoading)
            Text(
                text = "At least ${PasswordPolicy.MIN_LENGTH} characters with a letter and a digit. Do not use your mobile number. " +
                    "Your other signed-in phones will be signed out.",
                color = Color.Gray, fontSize = 12.sp
            )
            state.error?.let { MessageBanner(text = it, kind = BannerKind.Error) }
            GradientButton(
                text = "Save password",
                loading = state.isLoading,
                enabled = new.isNotBlank() && confirm.isNotBlank() && (!requireCurrent || current.isNotBlank()),
                onClick = { onSubmit(if (requireCurrent) current else null, new, confirm) }
            )
            if (forced) {
                TextButton(onClick = onLogout, enabled = !state.isLoading, modifier = Modifier.fillMaxWidth()) {
                    Text("Log out", color = Color(0xFFD32F2F), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun PasswordField(
    label: String, value: String, onChange: (String) -> Unit, show: Boolean, onToggle: () -> Unit,
    isError: Boolean, enabled: Boolean
) {
    OutlinedTextField(
        value = value,
        onValueChange = { onChange(it.take(PasswordPolicy.MAX_LENGTH)) },
        label = { Text(label) },
        modifier = Modifier.fillMaxWidth(),
        singleLine = true,
        enabled = enabled,
        isError = isError,
        visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next, autoCorrectEnabled = false),
        trailingIcon = {
            IconButton(onClick = onToggle) {
                Icon(if (show) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                    contentDescription = if (show) "Hide passwords" else "Show passwords")
            }
        }
    )
}
