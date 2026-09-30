package com.mark2day.eams

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.content.ContextCompat
import com.google.android.gms.maps.model.LatLng
import com.mark2day.eams.data.OfficeLocation
import com.mark2day.eams.data.OfficeLocationRepository
import com.mark2day.eams.ui.CheckInScreen
import com.mark2day.eams.ui.theme.EAMSTheme
import kotlinx.coroutines.launch

class CheckInActivity : ComponentActivity() {
    private val repository = OfficeLocationRepository()

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        // Handle permission result if needed
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureDarkStatusBarIcons()

        // Check location permission
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }

        setContent {
            EAMSTheme {
                var officeLocation by remember { mutableStateOf<OfficeLocation?>(null) }
                var isLoading by remember { mutableStateOf(true) }
                val scope = rememberCoroutineScope()

                LaunchedEffect(Unit) {
                    scope.launch {
                        officeLocation = repository.fetchOfficeLocation()
                        isLoading = false
                    }
                }

                CheckInScreen(
                    officeLocation = officeLocation,
                    isLoading = isLoading,
                    onCheckInClicked = {
                        scope.launch {
                            officeLocation?.let {
                                repository.submitCheckIn(it.latitude, it.longitude)
                            }
                            startActivity(Intent(this@CheckInActivity, MainActivity::class.java))
                            finish()
                        }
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
fun CheckInPreview() {
    EAMSTheme {
        CheckInScreen(
            officeLocation = OfficeLocation(
                name = "Bandra, Mumbai",
                latitude = 19.0596,
                longitude = 72.8295,
                geofenceRadiusMeters = 50.0
            ),
            isLoading = false,
            onCheckInClicked = {},
            onBackClicked = {}
        )
    }
}
