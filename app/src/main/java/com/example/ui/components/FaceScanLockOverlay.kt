package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalMayaTheme

@Composable
fun FaceScanLockOverlay(
    errorMessage: String?,
    onScanFaceClick: () -> Unit
) {
    val mayaTheme = LocalMayaTheme.current
    val infinite = rememberInfiniteTransition(label = "face_scan")
    val scanLineProgress by infinite.animateFloat(
        initialValue = 0.15f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scan_line"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(mayaTheme.background, mayaTheme.surface, mayaTheme.background)
                )
            )
            .systemBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            StatusPillBadge(label = "BIOMETRIC FACE SCAN LOCK", active = true)

            Box(
                modifier = Modifier.size(210.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height
                    val corner = w * 0.2f
                    val stroke = 4f
                    val col = mayaTheme.primary

                    // 4 HUD Face-Scan Corner Brackets
                    drawLine(col, Offset(0f, 0f), Offset(corner, 0f), stroke)
                    drawLine(col, Offset(0f, 0f), Offset(0f, corner), stroke)

                    drawLine(col, Offset(w, 0f), Offset(w - corner, 0f), stroke)
                    drawLine(col, Offset(w, 0f), Offset(w, corner), stroke)

                    drawLine(col, Offset(0f, h), Offset(corner, h), stroke)
                    drawLine(col, Offset(0f, h), Offset(0f, h - corner), stroke)

                    drawLine(col, Offset(w, h), Offset(w - corner, h), stroke)
                    drawLine(col, Offset(w, h), Offset(w, h - corner), stroke)

                    // Inner reticle circle
                    drawCircle(
                        color = mayaTheme.secondary.copy(alpha = 0.45f),
                        radius = w * 0.34f,
                        style = Stroke(width = 2f)
                    )

                    // Animated laser scan line
                    val scanY = h * scanLineProgress
                    drawLine(
                        color = mayaTheme.tertiary,
                        start = Offset(w * 0.12f, scanY),
                        end = Offset(w * 0.88f, scanY),
                        strokeWidth = 3.5f
                    )
                }

                Icon(
                    imageVector = Icons.Default.Face,
                    contentDescription = "Face Scan Reticle",
                    tint = mayaTheme.primary,
                    modifier = Modifier.size(72.dp)
                )
            }

            Text(
                text = "Maya Neural Vault Locked",
                style = MaterialTheme.typography.headlineMedium,
                color = mayaTheme.onBackground,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Verify your Face Scan or device biometric credential to unlock Maya Assistant.",
                style = MaterialTheme.typography.bodyMedium,
                color = mayaTheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (!errorMessage.isNullOrBlank()) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(12.dp),
                        textAlign = TextAlign.Center
                    )
                }
            }

            Button(
                onClick = onScanFaceClick,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = mayaTheme.primary,
                    contentColor = if (mayaTheme.isLight) Color.White else Color(0xFF040A14)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("face_scan_unlock_button")
            ) {
                Icon(Icons.Default.Face, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Scan Face & Unlock",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
