package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LocalMayaTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private data class SphereNode(val x: Float, val y: Float, val z: Float)

private data class ProjectedNode(val px: Float, val py: Float, val depth: Float)

@Composable
fun Maya3DHologramCore(
    modifier: Modifier = Modifier,
    size: Dp = 256.dp,
    voiceActive: Boolean = false,
    thinkingActive: Boolean = false,
    audioLevel: Float = 0f,
    onCoreTap: (() -> Unit)? = null
) {
    val mayaTheme = LocalMayaTheme.current
    val infinite = rememberInfiniteTransition(label = "maya_core_anim")

    val autoYaw by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "yaw"
    )

    val ringPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring"
    )

    val pulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (voiceActive || thinkingActive) 550 else 1800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    var userYawOffset by remember { mutableFloatStateOf(0f) }
    var userPitchOffset by remember { mutableFloatStateOf(0.28f) }

    val sphereNodes = remember {
        val count = 78
        val goldenAngle = (PI * (3.0 - sqrt(5.0))).toFloat()
        List(count) { i ->
            val y = 1f - (i / (count - 1).toFloat()) * 2f
            val r = sqrt((1f - y * y).coerceAtLeast(0f))
            val theta = goldenAngle * i
            SphereNode(
                x = cos(theta) * r,
                y = y,
                z = sin(theta) * r
            )
        }
    }

    val coreScale = if (voiceActive) 0.56f else 0.50f

    Box(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "Maya 3D Holographic AI Core. Drag to rotate or tap to activate voice."
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    userYawOffset += dragAmount.x * 0.008f
                    userPitchOffset = (userPitchOffset + dragAmount.y * 0.006f).coerceIn(-1.2f, 1.2f)
                }
            }
            .pointerInput(onCoreTap) {
                if (onCoreTap != null) {
                    detectTapGestures(onTap = { onCoreTap() })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        // Ambient radial aura behind 3D lattice
        Box(
            modifier = Modifier
                .fillMaxSize(0.84f)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            mayaTheme.glow.copy(alpha = if (voiceActive) 0.36f else 0.22f),
                            mayaTheme.secondary.copy(alpha = 0.10f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Central 3D holographic portrait orb
        Image(
            painter = painterResource(id = R.drawable.img_maya_core),
            contentDescription = "Maya AI 3D Hologram Avatar",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size * coreScale * (if (voiceActive) pulse else 1f))
                .clip(CircleShape)
                .alpha(if (voiceActive) 0.96f else 0.86f)
                .border(
                    width = 1.5.dp,
                    brush = Brush.sweepGradient(
                        listOf(
                            mayaTheme.primary,
                            mayaTheme.secondary,
                            mayaTheme.tertiary,
                            mayaTheme.primary
                        )
                    ),
                    shape = CircleShape
                )
        )

        // OpenGL ES 2.0 3D Rotating Holographic Sphere reacting to audio frequency
        MayaGlHologramSphere(
            audioLevel = if (voiceActive) audioLevel.coerceAtLeast(0.28f) else audioLevel,
            voiceActive = voiceActive || thinkingActive,
            yawOffset = userYawOffset,
            pitchOffset = userPitchOffset,
            primaryColor = mayaTheme.primary,
            secondaryColor = mayaTheme.secondary,
            modifier = Modifier
                .fillMaxSize(0.82f)
                .clip(CircleShape)
        )

        // 3D Projected Fibonacci Neural Sphere & Tilted Gyroscope Rings
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = this.size.width / 2f
            val cy = this.size.height / 2f
            val freqBoost = 1f + (audioLevel.coerceIn(0f, 1f) * 0.14f)
            val baseRadius = this.size.minDimension * 0.39f * freqBoost
            val yaw = autoYaw + userYawOffset
            val pitch = userPitchOffset
            val cosY = cos(yaw)
            val sinY = sin(yaw)
            val cosP = cos(pitch)
            val sinP = sin(pitch)

            val projected = ArrayList<ProjectedNode>(sphereNodes.size)
            for (node in sphereNodes) {
                // Rotate around Y (yaw)
                val x1 = node.x * cosY - node.z * sinY
                val z1 = node.x * sinY + node.z * cosY
                // Rotate around X (pitch)
                val y2 = node.y * cosP - z1 * sinP
                val z2 = node.y * sinP + z1 * cosP

                val perspective = 2.6f / (2.6f - z2)
                val px = cx + x1 * baseRadius * perspective * (if (voiceActive) 1.04f else 1f)
                val py = cy + y2 * baseRadius * perspective * (if (voiceActive) 1.04f else 1f)
                projected.add(ProjectedNode(px, py, z2))
            }

            // Draw nearest-neighbor wireframe filaments on the 3D sphere
            val maxDistSq = (baseRadius * 0.56f) * (baseRadius * 0.56f)
            for (i in projected.indices) {
                val a = projected[i]
                if (a.depth < -0.55f) continue
                for (j in i + 1 until projected.size) {
                    val b = projected[j]
                    if (b.depth < -0.55f) continue
                    val dx = a.px - b.px
                    val dy = a.py - b.py
                    val distSq = dx * dx + dy * dy
                    if (distSq < maxDistSq) {
                        val avgDepth = ((a.depth + b.depth) * 0.5f + 1f) * 0.5f
                        val alpha = (avgDepth * 0.36f).coerceIn(0.05f, 0.42f)
                        drawLine(
                            color = mayaTheme.primary.copy(alpha = alpha),
                            start = Offset(a.px, a.py),
                            end = Offset(b.px, b.py),
                            strokeWidth = 1.1f
                        )
                    }
                }
            }

            // Draw depth-sorted 3D neural nodes
            projected.sortedBy { it.depth }.forEach { p ->
                val normZ = ((p.depth + 1f) * 0.5f).coerceIn(0f, 1f)
                val dotRadius = 2.0f + normZ * 3.8f
                val dotColor = if (normZ > 0.6f) mayaTheme.primary else mayaTheme.secondary
                drawCircle(
                    color = dotColor.copy(alpha = 0.25f + normZ * 0.7f),
                    radius = dotRadius,
                    center = Offset(p.px, p.py)
                )
            }

            // Draw 3 tilted 3D orbital gyroscope rings
            val ringConfigs = listOf(
                Triple(baseRadius * 1.12f, 0.48f, ringPhase),
                Triple(baseRadius * 1.22f, -0.62f, -ringPhase * 0.8f),
                Triple(baseRadius * 0.96f, 0.82f, ringPhase * 1.3f)
            )
            ringConfigs.forEachIndexed { idx, (r, tiltX, phaseOffset) ->
                val ringColor = when (idx) {
                    0 -> mayaTheme.primary
                    1 -> mayaTheme.secondary
                    else -> mayaTheme.tertiary
                }
                val steps = 64
                var prev: Offset? = null
                for (s in 0..steps) {
                    val angle = (s.toFloat() / steps) * (2f * PI).toFloat() + phaseOffset
                    val rx = cos(angle) * r
                    val ry = sin(angle) * r * cos(tiltX)
                    val rz = sin(angle) * sin(tiltX)
                    val rotX = rx * cos(idx * 0.7f) - ry * sin(idx * 0.7f)
                    val rotY = rx * sin(idx * 0.7f) + ry * cos(idx * 0.7f)
                    val cur = Offset(cx + rotX, cy + rotY)
                    if (prev != null) {
                        val depthAlpha = (0.28f + ((rz + 1f) * 0.32f)).coerceIn(0.15f, 0.82f)
                        drawLine(
                            color = ringColor.copy(alpha = depthAlpha),
                            start = prev,
                            end = cur,
                            strokeWidth = if (idx == 0) 2.2f else 1.5f
                        )
                    }
                    prev = cur
                }
            }

            // Outer Jarvis HUD segmented arc ticks
            val hudRadius = baseRadius * 1.27f
            val sweepBase = (ringPhase * 180f / PI.toFloat())
            for (seg in 0 until 8) {
                drawArc(
                    color = mayaTheme.primary.copy(alpha = if (voiceActive) 0.75f else 0.35f),
                    startAngle = sweepBase + seg * 45f,
                    sweepAngle = 20f,
                    useCenter = false,
                    topLeft = Offset(cx - hudRadius, cy - hudRadius),
                    size = androidx.compose.ui.geometry.Size(hudRadius * 2, hudRadius * 2),
                    style = Stroke(width = if (voiceActive) 3.5f else 2f)
                )
            }
        }
    }
}
