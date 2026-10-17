package com.mark2day.eams.feature.auth.presentation

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import com.mark2day.eams.core.theme.EAMSTheme
import com.mark2day.eams.core.ui.BaseActivity
import com.mark2day.eams.core.ui.clearTask
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class DeviceVerificationActivity : BaseActivity() {
    private val viewModel: DeviceVerificationViewModel by viewModels()
    override val routesDeviceNotApproved: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            EAMSTheme {
                val state by viewModel.state.collectAsState()
                DeviceVerificationScreen(
                    state = state,
                    onRequestAccessClicked = viewModel::requestAccess,
                    onRefreshClicked = viewModel::refresh,
                    // The pending-scope token cannot be upgraded; a fresh login issues a full one.
                    onContinueClicked = { viewModel.logout(::openLogin) },
                    onLogoutClicked = { viewModel.logout(::openLogin) }
                )
            }
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.startPolling()
    }

    override fun onStop() {
        viewModel.stopPolling()
        super.onStop()
    }

    private fun openLogin() {
        startActivity(Intent(this, LoginActivity::class.java).clearTask())
        finish()
    }
}

@Preview(showBackground = true, widthDp = 392, heightDp = 800)
@Composable
fun DeviceVerificationPreview() {
    EAMSTheme {
        DeviceVerificationScreen(
            state = DeviceVerificationUiState(deviceUuid = "3f2b8c1e-7a4d-4e6b-9c2a-1d5e8f0a7b3c", status = "PENDING"),
            onRequestAccessClicked = {},
            onRefreshClicked = {},
            onContinueClicked = {},
            onLogoutClicked = {}
        )
    }
}
