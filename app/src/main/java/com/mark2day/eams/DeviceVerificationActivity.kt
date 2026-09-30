package com.mark2day.eams

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.mark2day.eams.ui.DeviceVerificationScreen
import com.mark2day.eams.ui.theme.EAMSTheme

class DeviceVerificationActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureDarkStatusBarIcons()
        setContent {
            EAMSTheme {
                DeviceVerificationScreen(
                    onRequestAccessClicked = {
                        startActivity(Intent(this, FaceVerificationActivity::class.java))
                        finish()
                    },
                    onBackClicked = {
                        finish()
                    }
                )
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 392, heightDp = 800)
@Composable
fun DeviceVerificationPreview() {
    EAMSTheme {
        DeviceVerificationScreen(
            onRequestAccessClicked = {},
            onBackClicked = {}
        )
    }
}
