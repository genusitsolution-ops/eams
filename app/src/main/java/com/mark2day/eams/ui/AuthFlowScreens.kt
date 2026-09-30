package com.mark2day.eams.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import com.mark2day.eams.data.OfficeLocation

val DarkBgGradient = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF030D16),
        Color(0xFF071E2D),
        Color(0xFF0A2B3D)
    )
)

val CyanGradientButton = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFF00B0FF),
        Color(0xFF00E5FF),
        Color(0xFF1DE9B6)
    )
)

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
fun LoginScreen(
    onGetOtpClicked: () -> Unit,
    onContactAdminClicked: () -> Unit,
    onBackClicked: () -> Unit
) {
    var mobileNumber by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }

    AuthBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Spacer(modifier = Modifier.height(32.dp))
            IconButton(onClick = onBackClicked) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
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
            Spacer(modifier = Modifier.height(40.dp))

            // Mobile Number Field
            Text(text = "Mobile Number", color = Color(0xFF80DEEA), fontSize = 13.sp)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = mobileNumber,
                onValueChange = { mobileNumber = it },
                modifier = Modifier.fillMaxWidth(),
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
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF00E5FF),
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(20.dp))

            // OTP Field
            Text(text = "OTP", color = Color(0xFF80DEEA), fontSize = 13.sp)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = otp,
                onValueChange = { otp = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Enter 6 digit OTP", color = Color.Gray) },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF00E5FF),
                    unfocusedBorderColor = Color.Transparent,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White,
                    focusedTextColor = Color.Black,
                    unfocusedTextColor = Color.Black
                ),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(36.dp))

            // Get OTP Button
            Button(
                onClick = onGetOtpClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CyanGradientButton),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Get OTP",
                        color = Color(0xFF030D16),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            // Footer
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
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

@Composable
fun DeviceVerificationScreen(
    onRequestAccessClicked: () -> Unit,
    onBackClicked: () -> Unit
) {
    AuthBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBackClicked, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = "Device Verification",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(48.dp))

            // Glowing phone icon in circle
            Box(
                modifier = Modifier
                    .size(140.dp)
                    .background(Color(0x2200E5FF), CircleShape)
                    .border(2.dp, Color(0xFF00E5FF), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // Phone shape representation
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

            Spacer(modifier = Modifier.height(36.dp))

            Text(
                text = "This device is not approved.\nPlease wait for admin approval or contact HR.",
                color = Color(0xFF80DEEA),
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(36.dp))

            // Device ID Box
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Text(text = "Device ID", color = Color(0xFF80DEEA), fontSize = 13.sp)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = "Android-123456789",
                    onValueChange = {},
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF00E5FF),
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White,
                        focusedTextColor = Color.Black,
                        unfocusedTextColor = Color.Black
                    ),
                    singleLine = true
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = onRequestAccessClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CyanGradientButton),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Request Access",
                        color = Color(0xFF030D16),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun FaceVerificationScreen(
    onContinueClicked: () -> Unit,
    onBackClicked: () -> Unit
) {
    AuthBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = onBackClicked, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = "Face Verification",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Face reticle circle
            Box(
                modifier = Modifier.size(180.dp),
                contentAlignment = Alignment.Center
            ) {
                // Outer targeting frame / brackets (drawn via canvas)
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val strokeColor = Color(0xFF00E5FF)
                    val strokeWidth = 3.dp.toPx()
                    val length = 30.dp.toPx()

                    // Top-Left corner
                    drawLine(strokeColor, Offset(0f, 0f), Offset(length, 0f), strokeWidth)
                    drawLine(strokeColor, Offset(0f, 0f), Offset(0f, length), strokeWidth)

                    // Top-Right corner
                    drawLine(strokeColor, Offset(w, 0f), Offset(w - length, 0f), strokeWidth)
                    drawLine(strokeColor, Offset(w, 0f), Offset(w, length), strokeWidth)

                    // Bottom-Left corner
                    drawLine(strokeColor, Offset(0f, h), Offset(length, h), strokeWidth)
                    drawLine(strokeColor, Offset(0f, h), Offset(0f, h - length), strokeWidth)

                    // Bottom-Right corner
                    drawLine(strokeColor, Offset(w, h), Offset(w - length, h), strokeWidth)
                    drawLine(strokeColor, Offset(w, h), Offset(w, h - length), strokeWidth)
                }

                // Inner circle face photo placeholder
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF102A38))
                        .border(2.dp, Color(0xFF00E5FF), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    // Stylized Avatar silhouette
                    Canvas(modifier = Modifier.size(100.dp)) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        drawCircle(Color(0xFF26A69A), radius = 26.dp.toPx(), center = Offset(cx, cy - 8.dp.toPx()))
                        drawArc(
                            color = Color(0xFF26A69A),
                            startAngle = 0f,
                            sweepAngle = 180f,
                            useCenter = true,
                            topLeft = Offset(cx - 36.dp.toPx(), cy + 12.dp.toPx()),
                            size = Size(72.dp.toPx(), 60.dp.toPx())
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Verification Checklists
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                VerificationCheckItem(text = "Face Match")
                VerificationCheckItem(text = "Liveness Check")
                VerificationCheckItem(text = "Selfie Captured")
            }

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = onContinueClicked,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(0.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(CyanGradientButton),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Continue",
                        color = Color(0xFF030D16),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun CheckInScreen(
    officeLocation: OfficeLocation?,
    isLoading: Boolean,
    onCheckInClicked: () -> Unit,
    onBackClicked: () -> Unit
) {
    val defaultLatLng = LatLng(19.0596, 72.8295) // Bandra, Mumbai
    val targetLatLng = officeLocation?.let { LatLng(it.latitude, it.longitude) } ?: defaultLatLng
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(targetLatLng, 15f)
    }

    LaunchedEffect(officeLocation) {
        officeLocation?.let {
            cameraPositionState.position = CameraPosition.fromLatLngZoom(LatLng(it.latitude, it.longitude), 15f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBgGradient)
    ) {
        // Background abstract glowing waves at top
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

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            Spacer(modifier = Modifier.height(32.dp))
            // Top Bar Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
            ) {
                IconButton(onClick = onBackClicked, modifier = Modifier.align(Alignment.CenterStart)) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Text(
                    text = "Check-In",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Center)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Large White Sheet / Card Container filling the rest of the screen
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
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Office Location Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = "Office Location", color = Color.Gray, fontSize = 12.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = officeLocation?.name ?: "Loading location...",
                                    color = Color.Black,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Real Google Map Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFEAEAEA)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(color = Color(0xFF00E5FF))
                        } else {
                            GoogleMap(
                                modifier = Modifier.fillMaxSize(),
                                cameraPositionState = cameraPositionState,
                                properties = MapProperties(isMyLocationEnabled = true),
                                uiSettings = MapUiSettings(zoomControlsEnabled = false, myLocationButtonEnabled = false)
                            ) {
                                Marker(
                                    state = MarkerState(position = targetLatLng),
                                    title = officeLocation?.name ?: "Office Location"
                                )
                                Circle(
                                    center = targetLatLng,
                                    radius = officeLocation?.geofenceRadiusMeters ?: 50.0,
                                    fillColor = Color(0x332196F3),
                                    strokeColor = Color(0xFF2196F3),
                                    strokeWidth = 3f
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Within Geofence Status Card (Light green container)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFC8E6C9))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(Color(0xFF2E7D32), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Column {
                                Text(text = "Within Geofence", color = Color(0xFF1B5E20), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Text(text = "(${officeLocation?.geofenceRadiusMeters?.toInt() ?: 50} m radius)", color = Color(0xFF2E7D32), fontSize = 12.sp)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Check-In Button
                    Button(
                        onClick = onCheckInClicked,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(CyanGradientButton),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Check-In",
                                color = Color(0xFF030D16),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Footer verified indicators
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Face Verified", color = Color(0xFF555555), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                        Text(text = "  •  ", color = Color(0xFF888888), fontSize = 12.sp)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF2E7D32), modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "GPS Verified", color = Color(0xFF555555), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}

@Composable
fun VerificationCheckItem(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(24.dp)
                .background(Color(0xFF00E5FF), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color(0xFF030D16),
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = text,
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
