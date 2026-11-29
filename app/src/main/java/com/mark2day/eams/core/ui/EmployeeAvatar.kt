package com.mark2day.eams.core.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * v1.2.0 — employee photo (from `GET profile/photo`) in a circle, or the default avatar: the
 * name's initial, or a person icon when the name is not known yet. Never shows a broken image.
 */
@Composable
fun EmployeeAvatar(photo: Bitmap?, name: String?, size: Dp, modifier: Modifier = Modifier) {
    val ring = Modifier
        .size(size)
        .clip(CircleShape)
        .border(2.dp, Color(0xFF00E5FF), CircleShape)
    if (photo != null) {
        val image = remember(photo) { photo.asImageBitmap() }
        Image(
            bitmap = image,
            contentDescription = "Profile photo" + (name?.let { " of $it" } ?: ""),
            contentScale = ContentScale.Crop,
            modifier = modifier.then(ring)
        )
        return
    }
    Box(
        modifier = modifier.then(ring).background(Color(0xFF00E5FF)),
        contentAlignment = Alignment.Center
    ) {
        val initial = name?.trim()?.firstOrNull()?.uppercaseChar()
        if (initial != null) {
            Text(
                text = initial.toString(),
                color = Color(0xFF030D16),
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.42f).sp
            )
        } else {
            Icon(Icons.Default.Person, contentDescription = "No profile photo", tint = Color(0xFF030D16), modifier = Modifier.size(size * 0.55f))
        }
    }
}
