package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.AvatarAccessory
import com.example.model.AvatarAnimation
import com.example.model.AvatarArchetype
import com.example.model.AvatarConfig
import com.example.model.AvatarExpression
import com.example.model.AvatarHairStyle
import com.example.model.AvatarOutfitStyle
import com.example.model.FaceTrackingPose
import com.example.model.RoomEnvironment
import com.example.ui.theme.LocalMayaTheme
import com.example.ui.theme.MayaThemeRegistry
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun Maya3DAvatarViewport(
    config: AvatarConfig,
    isSpeaking: Boolean = false,
    isListening: Boolean = false,
    audioLevel: Float = 0f,
    faceTrackingActive: Boolean = false,
    facePose: FaceTrackingPose = FaceTrackingPose(),
    autoRotate360: Boolean = false,
    height: Dp = 360.dp,
    onAvatarTap: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val mayaTheme = LocalMayaTheme.current
    val infinite = rememberInfiniteTransition(label = "avatar_stage")

    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "anim_phase"
    )

    val blinkCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "blink"
    )

    val lipSyncPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lip_sync"
    )

    var dragYaw by remember { mutableFloatStateOf(0f) }
    var dragPitch by remember { mutableFloatStateOf(0f) }
    var preferRigView by remember { mutableStateOf(false) }

    LaunchedEffect(autoRotate360) {
        if (autoRotate360) {
            var lastNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (lastNanos != 0L) {
                        val dtSec = (frameNanos - lastNanos) / 1_000_000_000f
                        dragYaw += dtSec * 48f
                    }
                    lastNanos = frameNanos
                }
            }
        }
    }

    val primaryColor = remember(config.primaryHex) { MayaThemeRegistry.parseHexColor(config.primaryHex, mayaTheme.primary) }
    val secondaryColor = remember(config.secondaryHex) { MayaThemeRegistry.parseHexColor(config.secondaryHex, mayaTheme.secondary) }
    val skinColor = remember(config.skinToneHex) { MayaThemeRegistry.parseHexColor(config.skinToneHex, Color(0xFFF5C6A5)) }
    val hairColor = remember(config.hairColorHex) { MayaThemeRegistry.parseHexColor(config.hairColorHex, Color(0xFF3E1F16)) }
    val roomGlowColor = remember(config.roomGlowHex) { MayaThemeRegistry.parseHexColor(config.roomGlowHex, mayaTheme.secondary) }

    val mouthOpenness = if (isSpeaking) {
        val syllableWave = 0.45f + 0.55f * abs(sin(lipSyncPhase) * cos(lipSyncPhase * 0.65f))
        (0.25f + audioLevel.coerceIn(0f, 1f) * 0.55f + syllableWave * 0.35f).coerceIn(0.18f, 1f)
    } else if (isListening) {
        0.12f
    } else {
        0f
    }

    val blinkScale = if (blinkCycle > 0.94f) {
        val t = (blinkCycle - 0.94f) / 0.06f
        abs(1f - 2f * t).coerceIn(0.08f, 1f)
    } else 1f

    val isMlKitLocked = faceTrackingActive && facePose.faceDetected

    val targetYawDeg = dragYaw + if (isMlKitLocked) facePose.yawDegrees else 0f
    val targetPitchDeg = (dragPitch + if (isMlKitLocked) facePose.pitchDegrees else 0f).coerceIn(-25f, 25f)
    val targetRollDeg = (if (isMlKitLocked) facePose.rollDegrees else 0f).coerceIn(-28f, 28f)

    val effectiveYawDeg = if (autoRotate360) {
        targetYawDeg
    } else {
        val animated by animateFloatAsState(
            targetValue = targetYawDeg,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
            label = "yaw_spring"
        )
        animated
    }
    val effectivePitchDeg by animateFloatAsState(
        targetValue = targetPitchDeg,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "pitch_spring"
    )
    val effectiveRollDeg by animateFloatAsState(
        targetValue = targetRollDeg,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "roll_spring"
    )

    val targetLeftEyeScale = if (isMlKitLocked) facePose.leftEyeOpen.coerceIn(0.10f, 1f) else blinkScale
    val targetRightEyeScale = if (isMlKitLocked) facePose.rightEyeOpen.coerceIn(0.10f, 1f) else blinkScale

    val animLeftEyeScale by animateFloatAsState(
        targetValue = targetLeftEyeScale,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "left_eye_spring"
    )
    val animRightEyeScale by animateFloatAsState(
        targetValue = targetRightEyeScale,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "right_eye_spring"
    )
    val animSmileBoost by animateFloatAsState(
        targetValue = if (isMlKitLocked) facePose.smileProbability else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "smile_spring"
    )

    val displayYawDegrees = (((effectiveYawDeg % 360f) + 360f) % 360f).toInt()
    val cosYaw = cos(displayYawDegrees * (PI / 180.0).toFloat())
    val presetDrawable = remember(config.id, config.outfitStyle) {
        resolvePresetDrawableForConfig(config)
    }
    // Show realistic full-body 3D render front-on; transition seamlessly to 3D rig when rotated past 75 deg or during ML Kit face tracking
    val showRealisticFrontModel = presetDrawable != null && !preferRigView && !faceTrackingActive && cosYaw > 0.22f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(24.dp))
            .background(mayaTheme.background)
            .semantics {
                contentDescription = "Maya Full Body 3D Avatar Viewport for ${config.avatarName} inside ${config.roomEnvironment.label}. Drag horizontally for 360 degree rotation."
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    dragYaw += dragAmount.x * 0.45f
                    dragPitch = (dragPitch + dragAmount.y * 0.12f).coerceIn(-20f, 20f)
                }
            }
            .pointerInput(onAvatarTap) {
                if (onAvatarTap != null) {
                    detectTapGestures(onTap = { onAvatarTap() })
                }
            }
            .testTag("maya_3d_avatar_viewport")
    ) {
        // 1. 3D Room Stage + Full-Body Articulated 3D Character (always draws pedestal/room; draws full-body rig when active or back-turned)
        Canvas(modifier = Modifier.fillMaxSize()) {
            draw3DRoomStage(
                env = config.roomEnvironment,
                phase = phase,
                primary = primaryColor,
                secondary = secondaryColor,
                roomGlow = roomGlowColor
            )

            if (!showRealisticFrontModel) {
                drawFullBody3DAvatarCharacter(
                    config = config,
                    phase = phase,
                    yawDeg = effectiveYawDeg,
                    pitchDeg = effectivePitchDeg,
                    rollDeg = effectiveRollDeg,
                    mouthOpenness = mouthOpenness,
                    leftEyeBlinkScale = animLeftEyeScale,
                    rightEyeBlinkScale = animRightEyeScale,
                    trackedSmileBoost = animSmileBoost,
                    isMlKitTracking = isMlKitLocked,
                    isSpeaking = isSpeaking,
                    isListening = isListening,
                    primary = primaryColor,
                    secondary = secondaryColor,
                    skin = skinColor,
                    hair = hairColor
                )
            } else {
                // Draw glowing hologram pedestal ring under Realistic Full-Body card
                val w = size.width
                val h = size.height
                drawOval(
                    brush = Brush.radialGradient(listOf(primaryColor.copy(alpha = 0.6f), Color.Transparent)),
                    topLeft = Offset(w * 0.2f, h * 0.85f),
                    size = Size(w * 0.6f, h * 0.12f)
                )
                drawOval(
                    color = primaryColor.copy(alpha = 0.85f),
                    topLeft = Offset(w * 0.25f, h * 0.88f),
                    size = Size(w * 0.5f, h * 0.08f),
                    style = Stroke(width = 2.6f)
                )
            }
        }

        // 2. Realistic Full-Body 3D Girl Hologram Plane (with genuine 3D perspective rotation, dance groove, & lip-sync aura)
        if (showRealisticFrontModel && presetDrawable != null) {
            val signedYaw = ((effectiveYawDeg + 180f) % 360f) - 180f
            val danceSwayX = if (config.animation == AvatarAnimation.DANCE_GROOVE) sin(phase * 2.5f) * 14f else 0f
            val danceBobY = when (config.animation) {
                AvatarAnimation.DANCE_GROOVE -> -abs(sin(phase * 2.5f)) * 12f
                AvatarAnimation.HERO_POWER -> -12f + sin(phase * 1.8f) * 8f
                else -> sin(phase) * 4f
            }
            val danceTiltZ = if (config.animation == AvatarAnimation.DANCE_GROOVE) sin(phase * 2.5f) * 3.5f else 0f

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 28.dp, bottom = 26.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        width = 2.dp,
                        brush = Brush.linearGradient(
                            listOf(primaryColor, secondaryColor, primaryColor)
                        )
                    ),
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(184.dp)
                        .graphicsLayer {
                            cameraDistance = 14f * density
                            rotationY = signedYaw.coerceIn(-78f, 78f)
                            rotationX = -effectivePitchDeg * 0.45f
                            rotationZ = danceTiltZ + effectiveRollDeg * 0.25f
                            translationX = danceSwayX
                            translationY = danceBobY
                        }
                        .alpha(cosYaw.coerceIn(0.4f, 1f))
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Image(
                            painter = painterResource(id = presetDrawable),
                            contentDescription = "${config.avatarName} realistic full body 3D render",
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isSpeaking) {
                            // Subtle speaking hologram rim shimmer at bottom
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(38.dp)
                                    .align(Alignment.BottomCenter)
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.Transparent,
                                                secondaryColor.copy(alpha = 0.45f + mouthOpenness * 0.3f)
                                            )
                                        )
                                    )
                            )
                        }
                    }
                }
            }
        }

        // Top HUD status pills over 3D viewport
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(50),
                color = mayaTheme.surface.copy(alpha = 0.80f),
                border = BorderStroke(1.dp, primaryColor.copy(alpha = 0.45f))
            ) {
                Text(
                    text = "${config.avatarName} • Full Body",
                    style = MaterialTheme.typography.labelSmall,
                    color = mayaTheme.onBackground,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (presetDrawable != null && !faceTrackingActive) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (!preferRigView) secondaryColor.copy(alpha = 0.85f) else primaryColor.copy(alpha = 0.85f),
                        modifier = Modifier
                            .clickable { preferRigView = !preferRigView }
                            .testTag("toggle_real_3d_vs_rig")
                    ) {
                        Text(
                            text = if (preferRigView) "Face Rig" else "Real 3D",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
                if (isSpeaking) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = secondaryColor.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = "LIP SYNC",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                if (faceTrackingActive) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (facePose.faceDetected) primaryColor.copy(alpha = 0.88f) else mayaTheme.surface.copy(alpha = 0.82f)
                    ) {
                        Text(
                            text = if (facePose.faceDetected) "ML KIT • ${facePose.landmarkCount} LM" else "SEEK FACE",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (facePose.faceDetected) Color(0xFF040A14) else mayaTheme.onBackground,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        // Bottom hint strip + 360 degree readout
        Surface(
            shape = RoundedCornerShape(50),
            color = mayaTheme.surface.copy(alpha = 0.78f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Text(
                text = "${config.animation.label} • ${config.outfitStyle.label}",
                style = MaterialTheme.typography.labelSmall,
                color = mayaTheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = if (autoRotate360) secondaryColor.copy(alpha = 0.85f) else mayaTheme.surface.copy(alpha = 0.78f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(10.dp)
        ) {
            Text(
                text = if (autoRotate360) "360° SPIN • ${displayYawDegrees}°" else "360° • ${displayYawDegrees}°",
                style = MaterialTheme.typography.labelSmall,
                color = if (autoRotate360) Color.White else primaryColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

private fun DrawScope.draw3DRoomStage(
    env: RoomEnvironment,
    phase: Float,
    primary: Color,
    secondary: Color,
    roomGlow: Color
) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.76f

    val bgTop = when (env) {
        RoomEnvironment.STARSHIP_BRIDGE -> Color(0xFF030714)
        RoomEnvironment.COZY_BEDROOM -> Color(0xFF1F0B38)
        RoomEnvironment.ZEN_TEMPLE -> Color(0xFF160E2E)
        RoomEnvironment.CODING_LAB -> Color(0xFF06131D)
        RoomEnvironment.CYBER_LOUNGE -> Color(0xFF0B0A24)
    }
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(bgTop, roomGlow.copy(alpha = 0.35f), Color(0xFF050814))
        )
    )

    val backRectLeft = w * 0.16f
    val backRectRight = w * 0.84f
    val backRectTop = h * 0.10f
    drawLine(roomGlow.copy(alpha = 0.25f), Offset(0f, 0f), Offset(backRectLeft, backRectTop), 2f)
    drawLine(roomGlow.copy(alpha = 0.25f), Offset(w, 0f), Offset(backRectRight, backRectTop), 2f)
    drawLine(roomGlow.copy(alpha = 0.25f), Offset(0f, h), Offset(backRectLeft, horizonY), 2f)
    drawLine(roomGlow.copy(alpha = 0.25f), Offset(w, h), Offset(backRectRight, horizonY), 2f)
    drawRect(
        color = roomGlow.copy(alpha = 0.22f),
        topLeft = Offset(backRectLeft, backRectTop),
        size = Size(backRectRight - backRectLeft, horizonY - backRectTop),
        style = Stroke(width = 2f)
    )

    when (env) {
        RoomEnvironment.COZY_BEDROOM -> {
            drawRoundRect(
                color = Color(0xFF2D1252),
                topLeft = Offset(w * 0.20f, h * 0.16f),
                size = Size(w * 0.18f, h * 0.30f),
                cornerRadius = CornerRadius(14f, 14f)
            )
            drawCircle(Color(0xFFFDE68A).copy(alpha = 0.82f), radius = w * 0.028f, center = Offset(w * 0.32f, h * 0.24f))
            drawCircle(
                brush = Brush.radialGradient(listOf(secondary.copy(alpha = 0.65f), Color.Transparent)),
                radius = w * 0.12f,
                center = Offset(w * 0.78f, h * 0.50f)
            )
            drawRoundRect(
                color = secondary.copy(alpha = 0.8f),
                topLeft = Offset(w * 0.75f, h * 0.46f),
                size = Size(w * 0.06f, h * 0.08f),
                cornerRadius = CornerRadius(10f, 10f)
            )
        }
        RoomEnvironment.STARSHIP_BRIDGE -> {
            for (s in 0 until 26) {
                val sx = ((s * 73 + 29) % 100) / 100f * (backRectRight - backRectLeft) + backRectLeft
                val sy = ((s * 41 + 17) % 100) / 100f * (horizonY - backRectTop) + backRectTop
                val twinkle = 0.35f + 0.65f * abs(sin(phase + s))
                drawCircle(primary.copy(alpha = twinkle), radius = 1.6f + (s % 3), center = Offset(sx, sy))
            }
        }
        RoomEnvironment.CODING_LAB -> {
            listOf(w * 0.18f, w * 0.68f).forEach { mx ->
                drawRoundRect(
                    color = primary.copy(alpha = 0.18f),
                    topLeft = Offset(mx, h * 0.22f),
                    size = Size(w * 0.14f, h * 0.24f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
                drawRoundRect(
                    color = primary.copy(alpha = 0.55f),
                    topLeft = Offset(mx, h * 0.22f),
                    size = Size(w * 0.14f, h * 0.24f),
                    cornerRadius = CornerRadius(8f, 8f),
                    style = Stroke(width = 2f)
                )
            }
        }
        RoomEnvironment.ZEN_TEMPLE -> {
            listOf(w * 0.22f, w * 0.78f).forEachIndexed { i, lx ->
                val bob = sin(phase + i * 2f) * 6f
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFFBBF24).copy(alpha = 0.55f), Color.Transparent)),
                    radius = w * 0.08f,
                    center = Offset(lx, h * 0.28f + bob)
                )
                drawRoundRect(
                    color = Color(0xFFF59E0B),
                    topLeft = Offset(lx - 10f, h * 0.24f + bob),
                    size = Size(20f, 30f),
                    cornerRadius = CornerRadius(8f, 8f)
                )
            }
        }
        RoomEnvironment.CYBER_LOUNGE -> {
            drawCircle(
                brush = Brush.radialGradient(listOf(primary.copy(alpha = 0.4f), Color.Transparent)),
                radius = w * 0.26f,
                center = Offset(w * 0.5f, horizonY * 0.68f)
            )
        }
    }

    drawRect(
        brush = Brush.verticalGradient(listOf(roomGlow.copy(alpha = 0.26f), Color(0xFF040712))),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY)
    )
    for (i in 0..8) {
        val ratio = i / 8f
        val topX = backRectLeft + (backRectRight - backRectLeft) * ratio
        val botX = -w * 0.25f + w * 1.5f * ratio
        drawLine(primary.copy(alpha = 0.24f), Offset(topX, horizonY), Offset(botX, h), 1.4f)
    }
    for (r in 1..4) {
        val y = horizonY + (h - horizonY) * (r * r / 16f)
        drawLine(primary.copy(alpha = 0.22f), Offset(0f, y), Offset(w, y), 1.4f)
    }
}

private fun DrawScope.drawFullBody3DAvatarCharacter(
    config: AvatarConfig,
    phase: Float,
    yawDeg: Float,
    pitchDeg: Float,
    rollDeg: Float,
    mouthOpenness: Float,
    leftEyeBlinkScale: Float,
    rightEyeBlinkScale: Float,
    trackedSmileBoost: Float,
    isMlKitTracking: Boolean,
    isSpeaking: Boolean,
    isListening: Boolean,
    primary: Color,
    secondary: Color,
    skin: Color,
    hair: Color
) {
    val w = size.width
    val h = size.height
    val yawRad = (((yawDeg % 360f) + 360f) % 360f) * (PI / 180.0).toFloat()
    val cosYaw = cos(yawRad)
    val sinYaw = sin(yawRad)
    val isBackFacing = cosYaw < -0.05f
    val facingScale = abs(cosYaw).coerceIn(0.18f, 1f)

    val cx = w * 0.5f + sinYaw * (w * 0.025f)
    val floatOffsetY = when (config.animation) {
        AvatarAnimation.HERO_POWER -> -14f + sin(phase * 1.8f) * 7f
        AvatarAnimation.DANCE_GROOVE -> -abs(sin(phase * 2.5f)) * 9f
        else -> sin(phase) * 3f
    }
    val bodySwayX = when (config.animation) {
        AvatarAnimation.DANCE_GROOVE -> sin(phase * 2.5f) * 12f
        else -> sin(phase * 0.7f) * 2.5f
    }

    // Full-body vertical proportions (Head -> Neck -> Torso/Waist -> Hips/Skirt -> Legs -> Feet on pedestal)
    val headRadius = minOf(w, h) * 0.112f
    val headCy = h * 0.22f + floatOffsetY + (pitchDeg / 25f) * (h * 0.015f)
    val headCx = cx + bodySwayX * 0.45f + sinYaw * (headRadius * 0.12f)
    val torsoCenter = cx + bodySwayX
    val neckBottomY = headCy + headRadius * 1.24f
    val waistY = h * 0.46f + floatOffsetY
    val hipY = h * 0.56f + floatOffsetY
    val kneeY = h * 0.72f + floatOffsetY * 0.45f
    val footY = h * 0.89f

    // Glowing Pedestal Base
    drawOval(
        brush = Brush.radialGradient(listOf(primary.copy(alpha = 0.55f), Color.Transparent)),
        topLeft = Offset(cx - headRadius * 2.6f, h * 0.85f),
        size = Size(headRadius * 5.2f, headRadius * 0.9f)
    )
    drawOval(
        color = primary.copy(alpha = 0.82f),
        topLeft = Offset(cx - headRadius * 2.0f, h * 0.875f),
        size = Size(headRadius * 4.0f, headRadius * 0.55f),
        style = Stroke(width = 2.6f)
    )

    if (config.animation == AvatarAnimation.HERO_POWER || config.outfitStyle == AvatarOutfitStyle.YOGA_WELLNESS || isSpeaking || isListening) {
        drawOval(
            color = secondary.copy(alpha = 0.45f),
            topLeft = Offset(cx - headRadius * 2.4f, hipY),
            size = Size(headRadius * 4.8f, headRadius * 0.9f),
            style = Stroke(width = 2.2f)
        )
    }

    // Iridescent Fairy Wings behind shoulders
    if (config.outfitStyle == AvatarOutfitStyle.FAIRY_WINGS) {
        val wingFlap = sin(phase * 2.2f) * 8f
        val wingSpread = headRadius * (2.5f + 0.45f * facingScale)
        listOf(-1f, 1f).forEach { dir ->
            val wingPath = Path().apply {
                moveTo(torsoCenter, neckBottomY + headRadius * 0.4f)
                quadraticTo(
                    torsoCenter + dir * wingSpread,
                    neckBottomY - headRadius * 1.25f + wingFlap,
                    torsoCenter + dir * wingSpread * 0.92f,
                    neckBottomY + headRadius * 0.9f + wingFlap * 0.5f
                )
                quadraticTo(
                    torsoCenter + dir * wingSpread * 0.75f,
                    neckBottomY + headRadius * 1.6f,
                    torsoCenter,
                    neckBottomY + headRadius * 1.0f
                )
                close()
            }
            drawPath(
                wingPath,
                brush = Brush.radialGradient(listOf(Color.White.copy(alpha = 0.65f), primary.copy(alpha = 0.42f), secondary.copy(alpha = 0.25f)))
            )
            drawPath(wingPath, color = primary.copy(alpha = 0.78f), style = Stroke(width = 2f))
        }
    }

    // Back flowing hair (drawn behind neck & shoulders when front-facing)
    if (!isBackFacing && (config.hairStyle == AvatarHairStyle.LONG_FLOWING || config.hairStyle == AvatarHairStyle.CROWN_UPDO)) {
        withTransform({
            rotate(degrees = rollDeg, pivot = Offset(headCx, headCy + headRadius * 0.45f))
        }) {
            drawOval(
                brush = Brush.verticalGradient(listOf(hair, hair.copy(alpha = 0.9f))),
                topLeft = Offset(headCx - headRadius * 1.32f, headCy - headRadius * 0.95f),
                size = Size(headRadius * 2.64f, headRadius * 3.4f)
            )
        }
    }

    val shoulderHalfW = (if (config.archetype == AvatarArchetype.MECHA_GUARDIAN) headRadius * 1.55f else headRadius * 1.22f) *
        (0.60f + 0.40f * facingScale)
    val waistHalfW = shoulderHalfW * 0.64f
    val hipHalfW = shoulderHalfW * 1.06f

    val outfitColor = when (config.outfitStyle) {
        AvatarOutfitStyle.HOLO_SUIT -> primary.copy(alpha = 0.85f)
        AvatarOutfitStyle.TECH_ARMOR -> Color(0xFF1E293B)
        AvatarOutfitStyle.ROYAL_CLOAK -> secondary.copy(alpha = 0.88f)
        AvatarOutfitStyle.CASUAL_STREET -> Color(0xFFF8FAFC)
        AvatarOutfitStyle.COLLEGE_PREPPY -> Color(0xFFF8FAFC)
        AvatarOutfitStyle.EVENING_GOWN -> Color(0xFF9F1239)
        AvatarOutfitStyle.TRADITIONAL_ROYAL -> Color(0xFFB91C1C)
        AvatarOutfitStyle.SUMMER_RESORT -> Color(0xFF2563EB)
        AvatarOutfitStyle.EXECUTIVE_SUIT -> Color(0xFFF8FAFC)
        AvatarOutfitStyle.YOGA_WELLNESS -> Color(0xFFF472B6)
        AvatarOutfitStyle.PARTY_SPARKLE -> Color(0xFF7E22CE)
        AvatarOutfitStyle.FAIRY_WINGS -> Color(0xFFA855F7)
        AvatarOutfitStyle.CYBER_GAMER -> Color(0xFF111827)
    }

    // === FULL BODY LEGS & FOOTWEAR (drawn before long skirts/gowns so skirts drape naturally over legs!) ===
    val isSeatedYoga = config.outfitStyle == AvatarOutfitStyle.YOGA_WELLNESS
    val legDanceShift = if (config.animation == AvatarAnimation.DANCE_GROOVE) sin(phase * 2.5f) * 9f else 0f
    val legOffset = hipHalfW * 0.48f * facingScale.coerceAtLeast(0.45f)
    val thighStroke = headRadius * 0.46f
    val calfStroke = headRadius * 0.33f

    if (isSeatedYoga) {
        // Seated lotus legs on yoga mat
        drawRoundRect(
            color = Color(0xFF6B7280),
            topLeft = Offset(cx - headRadius * 2.2f, footY - headRadius * 0.4f),
            size = Size(headRadius * 4.4f, headRadius * 0.42f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        listOf(-1f, 1f).forEach { dir ->
            val hipJoint = Offset(torsoCenter + dir * legOffset, hipY)
            val lotusKnee = Offset(torsoCenter + dir * headRadius * 1.45f, footY - headRadius * 0.55f)
            val lotusAnkle = Offset(torsoCenter - dir * headRadius * 0.35f, footY - headRadius * 0.25f)
            drawLine(outfitColor, hipJoint, lotusKnee, strokeWidth = thighStroke, cap = StrokeCap.Round)
            drawLine(outfitColor, lotusKnee, lotusAnkle, strokeWidth = calfStroke, cap = StrokeCap.Round)
            drawCircle(skin, radius = headRadius * 0.16f, center = lotusAnkle)
        }
    } else {
        val leftHip = Offset(torsoCenter - legOffset, hipY)
        val rightHip = Offset(torsoCenter + legOffset, hipY)
        val leftKnee = Offset(torsoCenter - legOffset * 0.95f + legDanceShift * 0.6f, kneeY)
        val rightKnee = Offset(torsoCenter + legOffset * 0.95f - legDanceShift * 0.4f, kneeY - abs(legDanceShift) * 0.3f)
        val leftAnkle = Offset(torsoCenter - legOffset * 0.90f, footY)
        val rightAnkle = Offset(torsoCenter + legOffset * 0.90f + legDanceShift * 0.35f, footY)

        val pantsColor = when (config.outfitStyle) {
            AvatarOutfitStyle.CASUAL_STREET -> Color(0xFF2563EB) // Blue jeans
            AvatarOutfitStyle.HOLO_SUIT -> primary.copy(alpha = 0.85f)
            AvatarOutfitStyle.TECH_ARMOR -> Color(0xFF0F172A)
            else -> skin // Bare legs below dress/skirt/shorts
        }
        drawLine(pantsColor, leftHip, leftKnee, strokeWidth = thighStroke, cap = StrokeCap.Round)
        drawLine(pantsColor, rightHip, rightKnee, strokeWidth = thighStroke, cap = StrokeCap.Round)
        drawLine(pantsColor, leftKnee, leftAnkle, strokeWidth = calfStroke, cap = StrokeCap.Round)
        drawLine(pantsColor, rightKnee, rightAnkle, strokeWidth = calfStroke, cap = StrokeCap.Round)

        // Socks / Knee-high boots / Shoes
        when (config.outfitStyle) {
            AvatarOutfitStyle.COLLEGE_PREPPY -> {
                // Dark knee-high socks + loafers
                val sockTopL = Offset((leftKnee.x + leftAnkle.x) * 0.5f, (leftKnee.y + leftAnkle.y) * 0.48f)
                val sockTopR = Offset((rightKnee.x + rightAnkle.x) * 0.5f, (rightKnee.y + rightAnkle.y) * 0.48f)
                drawLine(Color(0xFF0F172A), sockTopL, leftAnkle, strokeWidth = calfStroke * 1.02f, cap = StrokeCap.Round)
                drawLine(Color(0xFF0F172A), sockTopR, rightAnkle, strokeWidth = calfStroke * 1.02f, cap = StrokeCap.Round)
            }
            AvatarOutfitStyle.CYBER_GAMER -> {
                // Cyber magenta-trimmed boots
                drawLine(Color(0xFF090D16), leftKnee, leftAnkle, strokeWidth = calfStroke * 1.12f, cap = StrokeCap.Round)
                drawLine(Color(0xFF090D16), rightKnee, rightAnkle, strokeWidth = calfStroke * 1.12f, cap = StrokeCap.Round)
                drawLine(secondary, leftKnee, Offset(leftKnee.x, leftKnee.y + 6f), strokeWidth = calfStroke * 1.15f)
                drawLine(secondary, rightKnee, Offset(rightKnee.x, rightKnee.y + 6f), strokeWidth = calfStroke * 1.15f)
            }
            else -> Unit
        }
        val shoeColor = when (config.outfitStyle) {
            AvatarOutfitStyle.CASUAL_STREET -> Color.White
            AvatarOutfitStyle.SUMMER_RESORT -> skin
            AvatarOutfitStyle.PARTY_SPARKLE -> secondary
            else -> Color(0xFF111827)
        }
        drawOval(shoeColor, topLeft = Offset(leftAnkle.x - headRadius * 0.24f, footY - headRadius * 0.08f), size = Size(headRadius * 0.48f, headRadius * 0.24f))
        drawOval(shoeColor, topLeft = Offset(rightAnkle.x - headRadius * 0.24f, footY - headRadius * 0.08f), size = Size(headRadius * 0.48f, headRadius * 0.24f))
    }

    // === NECK ===
    drawRect(
        color = skin.copy(alpha = 0.95f),
        topLeft = Offset(headCx - headRadius * 0.22f, headCy + headRadius * 0.85f),
        size = Size(headRadius * 0.44f, headRadius * 0.45f)
    )

    // === SCULPTED UPPER TORSO ===
    val upperTorsoPath = Path().apply {
        moveTo(torsoCenter - shoulderHalfW, neckBottomY)
        lineTo(torsoCenter + shoulderHalfW, neckBottomY)
        lineTo(torsoCenter + waistHalfW, waistY)
        lineTo(torsoCenter - waistHalfW, waistY)
        close()
    }
    drawPath(upperTorsoPath, color = outfitColor)
    drawPath(upperTorsoPath, color = primary.copy(alpha = 0.65f), style = Stroke(width = 1.8f))

    // === LOWER GARMENT: Full Gown / Lehenga / Plaid Skirt / Pencil Skirt / Denim Waist ===
    val lowerTopY = waistY
    val lowerEndY: Float
    val lowerFlare: Float
    val lowerColor: Color
    when (config.outfitStyle) {
        AvatarOutfitStyle.EVENING_GOWN -> {
            lowerEndY = footY - headRadius * 0.1f; lowerFlare = 1.45f; lowerColor = Color(0xFF9F1239)
        }
        AvatarOutfitStyle.TRADITIONAL_ROYAL -> {
            lowerEndY = footY - headRadius * 0.06f; lowerFlare = 2.05f; lowerColor = Color(0xFFB91C1C)
        }
        AvatarOutfitStyle.FAIRY_WINGS -> {
            lowerEndY = footY - headRadius * 0.12f; lowerFlare = 1.75f; lowerColor = Color(0xFFC084FC)
        }
        AvatarOutfitStyle.SUMMER_RESORT -> {
            lowerEndY = kneeY + headRadius * 0.55f; lowerFlare = 1.65f; lowerColor = Color(0xFF2563EB)
        }
        AvatarOutfitStyle.COLLEGE_PREPPY -> {
            lowerEndY = kneeY - headRadius * 0.45f; lowerFlare = 1.55f; lowerColor = Color(0xFF991B1B)
        }
        AvatarOutfitStyle.EXECUTIVE_SUIT -> {
            lowerEndY = kneeY - headRadius * 0.15f; lowerFlare = 1.15f; lowerColor = Color(0xFF111827)
        }
        AvatarOutfitStyle.PARTY_SPARKLE -> {
            lowerEndY = kneeY - headRadius * 0.35f; lowerFlare = 1.25f; lowerColor = Color(0xFF7E22CE)
        }
        AvatarOutfitStyle.CYBER_GAMER -> {
            lowerEndY = kneeY - headRadius * 0.45f; lowerFlare = 1.38f; lowerColor = Color(0xFF111827)
        }
        AvatarOutfitStyle.CASUAL_STREET -> {
            lowerEndY = hipY + headRadius * 0.35f; lowerFlare = 1.2f; lowerColor = Color(0xFF2563EB)
        }
        else -> {
            lowerEndY = hipY + headRadius * 0.28f; lowerFlare = 1.18f; lowerColor = outfitColor
        }
    }

    val skirtPath = Path().apply {
        moveTo(torsoCenter - waistHalfW, lowerTopY)
        lineTo(torsoCenter + waistHalfW, lowerTopY)
        lineTo(torsoCenter + hipHalfW * lowerFlare, lowerEndY)
        lineTo(torsoCenter - hipHalfW * lowerFlare, lowerEndY)
        close()
    }
    drawPath(skirtPath, color = lowerColor)
    drawPath(skirtPath, color = primary.copy(alpha = 0.65f), style = Stroke(width = 1.8f))

    // Garment Accent Details
    when (config.outfitStyle) {
        AvatarOutfitStyle.TRADITIONAL_ROYAL -> {
            drawLine(Color(0xFFFACC15), Offset(torsoCenter - hipHalfW * lowerFlare * 0.92f, lowerEndY - 8f), Offset(torsoCenter + hipHalfW * lowerFlare * 0.92f, lowerEndY - 8f), strokeWidth = 4.5f)
            drawLine(Color(0xFFFACC15), Offset(torsoCenter - shoulderHalfW * 0.65f, neckBottomY), Offset(torsoCenter + hipHalfW * 0.9f, lowerEndY - 24f), strokeWidth = 5f)
        }
        AvatarOutfitStyle.COLLEGE_PREPPY -> {
            // Plaid stripes
            for (p in -2..2) {
                val xTop = torsoCenter + p * waistHalfW * 0.35f
                val xBot = torsoCenter + p * hipHalfW * 0.55f
                drawLine(Color(0xFF0F172A), Offset(xTop, lowerTopY), Offset(xBot, lowerEndY), strokeWidth = 2.2f)
            }
        }
        AvatarOutfitStyle.CYBER_GAMER -> {
            drawLine(secondary, Offset(torsoCenter - hipHalfW * lowerFlare * 0.95f, lowerEndY - 4f), Offset(torsoCenter + hipHalfW * lowerFlare * 0.95f, lowerEndY - 4f), strokeWidth = 3.2f)
        }
        AvatarOutfitStyle.PARTY_SPARKLE -> {
            for (s in 0..7) {
                val sx = torsoCenter + sin(phase * 2f + s * 1.1f) * hipHalfW * 0.8f
                val sy = neckBottomY + (lowerEndY - neckBottomY) * ((s + 1) / 9f)
                drawCircle(Color.White.copy(alpha = 0.85f), radius = 2.8f, center = Offset(sx, sy))
            }
        }
        else -> Unit
    }

    // === ARTICULATED ARMS & HANDS ===
    val armColor = skin.copy(alpha = 0.96f)
    val leftShoulder = Offset(torsoCenter - shoulderHalfW * 0.95f, neckBottomY + 8f)
    val rightShoulder = Offset(torsoCenter + shoulderHalfW * 0.95f, neckBottomY + 8f)
    val leftHand = when (config.animation) {
        AvatarAnimation.DANCE_GROOVE -> Offset(leftShoulder.x - headRadius * 0.85f, leftShoulder.y - headRadius * 0.45f + sin(phase * 2.5f) * 20f)
        AvatarAnimation.STORY_TELLER -> Offset(leftShoulder.x - headRadius * 0.65f, waistY + sin(phase * 1.8f) * 12f)
        else -> Offset(leftShoulder.x - headRadius * 0.42f, hipY + headRadius * 0.2f)
    }
    val rightHand = when (config.animation) {
        AvatarAnimation.WAVE_GREETING -> Offset(rightShoulder.x + headRadius * 0.95f + sin(phase * 4.5f) * 16f, headCy)
        AvatarAnimation.THINKING_POSE -> Offset(headCx + headRadius * 0.35f, headCy + headRadius * 0.88f)
        AvatarAnimation.DANCE_GROOVE -> Offset(rightShoulder.x + headRadius * 0.85f, rightShoulder.y - headRadius * 0.45f - sin(phase * 2.5f) * 20f)
        AvatarAnimation.STORY_TELLER -> Offset(rightShoulder.x + headRadius * 0.72f, waistY - sin(phase * 1.8f) * 14f)
        else -> Offset(rightShoulder.x + headRadius * 0.42f, hipY + headRadius * 0.2f)
    }
    val sleeveColor = when (config.outfitStyle) {
        AvatarOutfitStyle.EVENING_GOWN,
        AvatarOutfitStyle.SUMMER_RESORT,
        AvatarOutfitStyle.PARTY_SPARKLE,
        AvatarOutfitStyle.YOGA_WELLNESS,
        AvatarOutfitStyle.FAIRY_WINGS -> armColor
        else -> outfitColor
    }
    drawLine(sleeveColor, leftShoulder, leftHand, strokeWidth = headRadius * 0.30f, cap = StrokeCap.Round)
    drawLine(sleeveColor, rightShoulder, rightHand, strokeWidth = headRadius * 0.30f, cap = StrokeCap.Round)
    drawCircle(armColor, radius = headRadius * 0.16f, center = leftHand)
    drawCircle(armColor, radius = headRadius * 0.16f, center = rightHand)

    // === 3D HEAD & LANDMARK FACE ===
    withTransform({
        rotate(degrees = rollDeg, pivot = Offset(headCx, headCy + headRadius * 0.45f))
    }) {
        val hairTopY = headCy - headRadius * 1.06f

        if (isBackFacing) {
            drawOval(
                brush = Brush.verticalGradient(listOf(hair, hair.copy(alpha = 0.9f))),
                topLeft = Offset(headCx - headRadius * 1.05f, hairTopY),
                size = Size(headRadius * 2.1f, headRadius * 2.25f)
            )
            if (config.hairStyle == AvatarHairStyle.LONG_FLOWING) {
                drawOval(
                    brush = Brush.verticalGradient(listOf(hair, hair.copy(alpha = 0.92f))),
                    topLeft = Offset(headCx - headRadius * 1.25f, headCy - headRadius * 0.5f),
                    size = Size(headRadius * 2.5f, headRadius * 3.1f)
                )
            }
        } else {
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(skin, skin.copy(alpha = 0.88f)),
                    center = Offset(headCx - headRadius * 0.2f + sinYaw * 8f, headCy - headRadius * 0.2f),
                    radius = headRadius * 1.4f
                ),
                topLeft = Offset(headCx - headRadius * 0.86f, headCy - headRadius),
                size = Size(headRadius * 1.72f, headRadius * 1.98f)
            )

            val featureShiftX = sinYaw * headRadius * 0.44f
            val featureCenterX = headCx + featureShiftX

            val blushAlpha = (if (config.expression == AvatarExpression.CARING || config.expression == AvatarExpression.HAPPY) 0.28f else 0.14f) +
                trackedSmileBoost * 0.20f
            val blushColor = Color(0xFFFF6B9D).copy(alpha = blushAlpha.coerceAtMost(0.45f))
            drawCircle(blushColor, radius = headRadius * 0.18f * facingScale, center = Offset(featureCenterX - headRadius * 0.42f * facingScale, headCy + headRadius * 0.24f))
            drawCircle(blushColor, radius = headRadius * 0.18f * facingScale, center = Offset(featureCenterX + headRadius * 0.42f * facingScale, headCy + headRadius * 0.24f))

            val eyeOffsetX = headRadius * 0.33f * facingScale
            val eyeY = headCy - headRadius * 0.04f
            val pupilShiftX = sinYaw * headRadius * 0.08f
            val pupilShiftY = (pitchDeg / 25f) * headRadius * 0.08f
            val eyeW = headRadius * 0.25f * facingScale

            listOf(-eyeOffsetX to leftEyeBlinkScale, eyeOffsetX to rightEyeBlinkScale).forEach { (dx, eyeOpenScale) ->
                val ex = featureCenterX + dx
                val eyeH = headRadius * 0.22f * eyeOpenScale.coerceIn(0.08f, 1f)
                drawOval(Color.White, topLeft = Offset(ex - eyeW * 0.5f, eyeY - eyeH * 0.5f), size = Size(eyeW, eyeH))
                if (eyeOpenScale > 0.22f) {
                    drawCircle(
                        color = if (config.archetype == AvatarArchetype.MECHA_GUARDIAN) primary else Color(0xFF251A36),
                        radius = minOf(eyeW, eyeH) * 0.38f,
                        center = Offset(ex + pupilShiftX, eyeY + pupilShiftY)
                    )
                }
                if (eyeOpenScale > 0.42f) {
                    drawCircle(Color.White, radius = eyeW * 0.11f, center = Offset(ex + pupilShiftX - eyeW * 0.08f, eyeY + pupilShiftY - eyeH * 0.12f))
                }
            }

            // Mouth (Live Lip Sync + ML Kit Smile)
            val mouthY = headCy + headRadius * 0.48f
            val mouthW = headRadius * facingScale * (0.34f + if (isSpeaking) mouthOpenness * 0.12f else trackedSmileBoost * 0.10f)
            if (isSpeaking || mouthOpenness > 0.1f) {
                val openH = (headRadius * 0.34f * mouthOpenness).coerceAtLeast(3.5f)
                drawOval(Color(0xFF4C0519), topLeft = Offset(featureCenterX - mouthW * 0.5f, mouthY - openH * 0.4f), size = Size(mouthW, openH))
                drawOval(Color(0xFFFB7185), topLeft = Offset(featureCenterX - mouthW * 0.5f, mouthY - openH * 0.4f), size = Size(mouthW, openH), style = Stroke(width = 2.5f))
            } else {
                val baseSmile = when (config.expression) {
                    AvatarExpression.ANGRY -> -7f
                    AvatarExpression.HAPPY, AvatarExpression.EXCITED, AvatarExpression.CARING -> 10f
                    else -> 4f
                }
                val smileCurve = if (isMlKitTracking) (baseSmile * 0.4f + trackedSmileBoost * 14f) else baseSmile
                val smilePath = Path().apply {
                    moveTo(featureCenterX - mouthW * 0.5f, mouthY)
                    quadraticTo(featureCenterX, mouthY + smileCurve, featureCenterX + mouthW * 0.5f, mouthY)
                }
                drawPath(smilePath, color = Color(0xFFE11D48), style = Stroke(width = 3.5f, cap = StrokeCap.Round))
            }

            // Front Hair Bangs
            when (config.hairStyle) {
                AvatarHairStyle.LONG_FLOWING, AvatarHairStyle.CROWN_UPDO -> {
                    val bangs = Path().apply {
                        moveTo(headCx - headRadius * 0.92f, headCy - headRadius * 0.25f)
                        quadraticTo(headCx, hairTopY - headRadius * 0.15f, headCx + headRadius * 0.92f, headCy - headRadius * 0.25f)
                        quadraticTo(headCx + headRadius * 0.3f, headCy - headRadius * 0.55f, headCx, headCy - headRadius * 0.42f)
                        quadraticTo(headCx - headRadius * 0.3f, headCy - headRadius * 0.55f, headCx - headRadius * 0.92f, headCy - headRadius * 0.25f)
                        close()
                    }
                    drawPath(bangs, color = hair)
                }
                AvatarHairStyle.CYBER_BOB -> {
                    drawArc(hair, 175f, 190f, true, Offset(headCx - headRadius * 1.06f, hairTopY), Size(headRadius * 2.12f, headRadius * 1.45f))
                }
                AvatarHairStyle.SPIKY_NEON -> {
                    for (sp in -2..2) {
                        val sx = headCx + sp * headRadius * 0.32f
                        val spike = Path().apply {
                            moveTo(sx - headRadius * 0.22f, headCy - headRadius * 0.65f)
                            lineTo(sx, hairTopY - headRadius * 0.42f)
                            lineTo(sx + headRadius * 0.22f, headCy - headRadius * 0.65f)
                            close()
                        }
                        drawPath(spike, color = if (sp % 2 == 0) hair else primary)
                    }
                }
            }
        }

        // Accessories (visible in 360 deg!)
        val eyeYPos = headCy - headRadius * 0.04f
        val eyeHBase = headRadius * 0.22f
        when (config.accessory) {
            AvatarAccessory.CROWN -> {
                val crownY = hairTopY - headRadius * 0.02f
                val crownPath = Path().apply {
                    moveTo(headCx - headRadius * 0.48f, crownY + headRadius * 0.2f)
                    lineTo(headCx - headRadius * 0.38f, crownY - headRadius * 0.28f)
                    lineTo(headCx - headRadius * 0.15f, crownY + headRadius * 0.02f)
                    lineTo(headCx, crownY - headRadius * 0.36f)
                    lineTo(headCx + headRadius * 0.15f, crownY + headRadius * 0.02f)
                    lineTo(headCx + headRadius * 0.38f, crownY - headRadius * 0.28f)
                    lineTo(headCx + headRadius * 0.48f, crownY + headRadius * 0.2f)
                    close()
                }
                drawPath(crownPath, color = Color(0xFFFACC15))
            }
            AvatarAccessory.VISOR -> if (!isBackFacing) {
                val visorCx = headCx + sinYaw * headRadius * 0.44f
                val visorW = headRadius * 1.56f * facingScale
                drawRoundRect(primary.copy(alpha = 0.52f), Offset(visorCx - visorW * 0.5f, eyeYPos - eyeHBase * 0.8f), Size(visorW, headRadius * 0.38f), CornerRadius(12f, 12f))
            }
            AvatarAccessory.GLASSES -> if (!isBackFacing) {
                val gCx = headCx + sinYaw * headRadius * 0.44f
                val gOffset = headRadius * 0.33f * facingScale
                val gRadius = headRadius * 0.21f * facingScale
                drawCircle(Color(0xFF0F172A), radius = gRadius, center = Offset(gCx - gOffset, eyeYPos), style = Stroke(width = 2.6f))
                drawCircle(Color(0xFF0F172A), radius = gRadius, center = Offset(gCx + gOffset, eyeYPos), style = Stroke(width = 2.6f))
                drawLine(Color(0xFF0F172A), Offset(gCx - gOffset + gRadius, eyeYPos), Offset(gCx + gOffset - gRadius, eyeYPos), strokeWidth = 2f)
            }
            AvatarAccessory.HALO -> {
                drawOval(Color(0xFFFDE047), Offset(headCx - headRadius * 0.75f, hairTopY - headRadius * 0.42f), Size(headRadius * 1.5f, headRadius * 0.34f), style = Stroke(width = 4f))
            }
            AvatarAccessory.FLOWER_CROWN -> {
                val flowerColors = listOf(Color(0xFFF472B6), Color(0xFFC084FC), Color(0xFFFDE047), Color(0xFFFB7185), Color(0xFF38BDF8))
                flowerColors.forEachIndexed { idx, col ->
                    val fx = headCx + (idx - 2) * headRadius * 0.34f
                    val fy = hairTopY + headRadius * 0.08f
                    drawCircle(col, radius = headRadius * 0.14f, center = Offset(fx, fy))
                }
            }
            AvatarAccessory.HEADPHONES -> {
                drawArc(primary, 185f, 170f, false, Offset(headCx - headRadius * 1.04f, hairTopY - headRadius * 0.12f), Size(headRadius * 2.08f, headRadius * 1.5f), style = Stroke(width = 5f, cap = StrokeCap.Round))
                drawCircle(secondary, radius = headRadius * 0.24f, center = Offset(headCx - headRadius * 0.98f, eyeYPos))
                drawCircle(secondary, radius = headRadius * 0.24f, center = Offset(headCx + headRadius * 0.98f, eyeYPos))
            }
            AvatarAccessory.HEART_GEMS -> if (!isBackFacing) {
                drawCircle(secondary, radius = headRadius * 0.11f, center = Offset(headCx - headRadius * 0.9f, headCy + headRadius * 0.28f))
                drawCircle(secondary, radius = headRadius * 0.11f, center = Offset(headCx + headRadius * 0.9f, headCy + headRadius * 0.28f))
            }
            AvatarAccessory.NONE -> Unit
        }
    }
}
