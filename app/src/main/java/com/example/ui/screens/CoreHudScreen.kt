package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryAlert
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AvatarConfig
import com.example.model.BatteryTelemetry
import com.example.model.DetectedUserMood
import com.example.model.DevicePermissionStatus
import com.example.model.FaceTrackingPose
import com.example.model.LiveLocationState
import com.example.model.NetworkTelemetry
import com.example.model.UserProfile
import com.example.model.VoiceChangerPreset
import com.example.service.WhatsAppIncomingMessage
import com.example.system.GestureScrollDirection
import com.example.ui.components.HudGlassCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.Maya3DAvatarViewport
import com.example.ui.components.Maya3DHologramCore
import com.example.ui.components.MayaScreenBackdrop
import com.example.ui.components.ObserveGestureScroll
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.LocalMayaTheme
import kotlinx.coroutines.flow.SharedFlow

@Composable
fun CoreHudScreen(
    profile: UserProfile?,
    network: NetworkTelemetry,
    location: LiveLocationState,
    permissions: DevicePermissionStatus,
    whatsappMessages: List<WhatsAppIncomingMessage>,
    isCorePulseActive: Boolean,
    isVoiceListening: Boolean,
    isSpeaking: Boolean,
    isGenerating: Boolean,
    streamingReply: String,
    lastMayaReply: String?,
    onToggleVoiceInput: () -> Unit,
    onStopSpeaking: () -> Unit,
    onSendCommand: (String) -> Unit,
    onPlayFavouriteSong: () -> Unit,
    onToggleTorch: () -> Unit,
    onOpenYouTube: (String) -> Unit,
    onOpenInstagram: () -> Unit,
    onRequestScreenShare: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onNavigateTab: (String) -> Unit,
    onSelectEmotionMode: (com.example.model.MayaEmotionMode) -> Unit,
    onToggleAppAccess: (Boolean) -> Unit,
    onToggleFaceLock: (Boolean) -> Unit,
    onScrollUp: () -> Unit,
    onScrollDown: () -> Unit,
    onRequestOrRefreshLocation: () -> Unit,
    cameraGestureActive: Boolean,
    onToggleCameraGesture: () -> Unit,
    battery: BatteryTelemetry,
    lowBatteryAlert: String?,
    onApplyPowerSaver: () -> Unit,
    onDismissLowBatteryAlert: () -> Unit,
    onOpenBatterySaverSettings: () -> Unit,
    audioLevel: Float = 0f,
    resolvedVoiceTone: com.example.model.VoiceToneMode = com.example.model.VoiceToneMode.AUTO,
    onSelectVoiceTone: (com.example.model.VoiceToneMode) -> Unit = {},
    selectedVoiceLanguage: com.example.model.VoiceLanguage = com.example.model.VoiceLanguage.AUTO,
    onSelectVoiceLanguage: (com.example.model.VoiceLanguage) -> Unit = {},
    onShareAppLink: () -> Unit = {},
    onInstallShortcut: () -> Unit = {},
    offlineVoiceMode: Boolean = false,
    onDeviceSpeechSupported: Boolean = false,
    lastOfflineMatch: com.example.voice.OfflineKeywordMatch? = null,
    onToggleOfflineVoiceMode: (Boolean) -> Unit = {},
    avatarConfig: AvatarConfig = AvatarConfig(),
    show3DAvatarOnHud: Boolean = true,
    onToggleShow3DAvatarOnHud: (Boolean) -> Unit = {},
    detectedUserMood: DetectedUserMood = DetectedUserMood.NEUTRAL,
    realtimeVoiceChatEnabled: Boolean = false,
    onToggleRealtimeVoiceChat: (Boolean) -> Unit = {},
    faceTrackingActive: Boolean = false,
    facePose: FaceTrackingPose = FaceTrackingPose(),
    onToggleFaceTracking: () -> Unit = {},
    autoRotate360: Boolean = false,
    onToggleAutoRotate360: () -> Unit = {},
    onActivateDance: () -> Unit = {},
    onCycleVoiceChanger: () -> Unit = {},
    scrollSignal: SharedFlow<GestureScrollDirection>? = null,
    modifier: Modifier = Modifier
) {
    val mayaTheme = LocalMayaTheme.current
    var commandText by remember { mutableStateOf("") }
    var showOfflineCommandsSheet by remember { mutableStateOf(false) }
    val activeEmotion = com.example.model.MayaEmotionMode.fromRaw(profile?.emotionMode)
    val appAccessOn = profile?.appAccessEnabled ?: true
    val faceLockOn = profile?.faceLockEnabled ?: false
    val isOfflineEngineActive = offlineVoiceMode || !network.isConnected
    val listState = rememberLazyListState()

    ObserveGestureScroll(listState = listState, scrollSignal = scrollSignal)

    MayaScreenBackdrop(modifier = modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top HUD Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, mayaTheme.primary),
                            modifier = Modifier
                                .size(46.dp)
                                .clickable { onNavigateTab("profile") }
                        ) {
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(id = R.drawable.maya_icon_master),
                                contentDescription = "Maya AI Logo",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(16.dp))
                            )
                        }
                        Column {
                            Text(
                                text = "MAYA NEURAL HUD",
                                style = MaterialTheme.typography.labelMedium,
                                color = mayaTheme.primary
                            )
                            Text(
                                text = "Welcome, ${profile?.displayName ?: "Commander"}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = mayaTheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSpeaking) {
                            FilledIconButton(
                                onClick = onStopSpeaking,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = mayaTheme.secondary
                                ),
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("stop_tts_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VolumeOff,
                                    contentDescription = "Stop Maya Voice"
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = mayaTheme.primary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier.clickable { onNavigateTab("profile") }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Palette,
                                    contentDescription = "Switch Theme",
                                    tint = mayaTheme.primary,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = mayaTheme.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mayaTheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // Low Battery Power-Saving Suggestion Banner
            if (!lowBatteryAlert.isNullOrBlank()) {
                item {
                    HudGlassCard(accentColor = MaterialTheme.colorScheme.error) {
                        HudSectionHeader(
                            title = "Low Battery Alert • ${battery.levelPercent}%",
                            subtitle = "Power-saving mode recommended",
                            icon = Icons.Default.BatteryAlert
                        )
                        Text(
                            text = lowBatteryAlert,
                            style = MaterialTheme.typography.bodyMedium,
                            color = mayaTheme.onBackground
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onApplyPowerSaver,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("apply_power_saver_button")
                            ) {
                                Text("Enable Maya Saver")
                            }
                            androidx.compose.material3.OutlinedButton(
                                onClick = onOpenBatterySaverSettings,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("OS Saver")
                            }
                            androidx.compose.material3.TextButton(onClick = onDismissLowBatteryAlert) {
                                Text("Dismiss")
                            }
                        }
                    }
                }
            }

            // 3D Jarvis Holographic Maya Core
            item {
                HudGlassCard(accentColor = mayaTheme.primary) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPillBadge(
                                label = when {
                                    isVoiceListening && isOfflineEngineActive -> "LISTENING • OFFLINE"
                                    isVoiceListening -> "LISTENING"
                                    isGenerating -> "THINKING"
                                    isSpeaking -> "LIP SYNC SPEAKING"
                                    realtimeVoiceChatEnabled -> "LIVE VOICE CHAT"
                                    isOfflineEngineActive -> "OFFLINE KEYWORD"
                                    else -> "ONLINE • 3D STUDIO"
                                },
                                active = isCorePulseActive || network.isConnected || offlineVoiceMode
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = mayaTheme.primary.copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.35f)),
                                    modifier = Modifier
                                        .clickable { onToggleShow3DAvatarOnHud(!show3DAvatarOnHud) }
                                        .testTag("toggle_hud_3d_view")
                                ) {
                                    Text(
                                        text = if (show3DAvatarOnHud) "3D Holo Core" else "3D Avatar",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mayaTheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (isOfflineEngineActive) {
                                        mayaTheme.secondary.copy(alpha = 0.2f)
                                    } else {
                                        mayaTheme.surface.copy(alpha = 0.7f)
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isOfflineEngineActive) mayaTheme.secondary else mayaTheme.primary.copy(alpha = 0.28f)
                                    ),
                                    modifier = Modifier
                                        .clickable { showOfflineCommandsSheet = true }
                                        .testTag("core_offline_commands_badge")
                                ) {
                                    Text(
                                        text = if (isOfflineEngineActive) "Offline (${com.example.voice.OfflineKeywordDetector.commandCatalog.size})"
                                        else "Offline Cmds",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isOfflineEngineActive) mayaTheme.secondary else mayaTheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        if (show3DAvatarOnHud) {
                            Maya3DAvatarViewport(
                                config = avatarConfig,
                                isSpeaking = isSpeaking,
                                isListening = isVoiceListening,
                                audioLevel = audioLevel,
                                faceTrackingActive = faceTrackingActive,
                                facePose = facePose,
                                autoRotate360 = autoRotate360,
                                height = 248.dp,
                                onAvatarTap = onToggleVoiceInput
                            )
                        } else {
                            Maya3DHologramCore(
                                size = 224.dp,
                                voiceActive = isCorePulseActive,
                                thinkingActive = isGenerating,
                                audioLevel = audioLevel,
                                onCoreTap = onToggleVoiceInput
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AssistChip(
                                onClick = { onToggleRealtimeVoiceChat(!realtimeVoiceChatEnabled) },
                                label = {
                                    Text(
                                        if (realtimeVoiceChatEnabled) "Live Voice: ON" else "Live Voice: OFF",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = if (realtimeVoiceChatEnabled) mayaTheme.primary.copy(alpha = 0.22f) else mayaTheme.surface.copy(alpha = 0.7f),
                                    labelColor = if (realtimeVoiceChatEnabled) mayaTheme.primary else mayaTheme.onBackground
                                ),
                                modifier = Modifier.testTag("core_realtime_voice_toggle")
                            )
                            AssistChip(
                                onClick = onToggleFaceTracking,
                                label = {
                                    Text(
                                        if (faceTrackingActive) "Face Track: ON" else "3D Face Track",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = if (faceTrackingActive) mayaTheme.secondary.copy(alpha = 0.22f) else mayaTheme.surface.copy(alpha = 0.7f),
                                    labelColor = if (faceTrackingActive) mayaTheme.secondary else mayaTheme.onBackground
                                ),
                                modifier = Modifier.testTag("core_face_track_toggle")
                            )
                            AssistChip(
                                onClick = onToggleAutoRotate360,
                                label = {
                                    Text(
                                        if (autoRotate360) "360° ON" else "360° Spin",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = if (autoRotate360) mayaTheme.primary.copy(alpha = 0.22f) else mayaTheme.surface.copy(alpha = 0.7f),
                                    labelColor = if (autoRotate360) mayaTheme.primary else mayaTheme.onBackground
                                ),
                                modifier = Modifier.testTag("core_360_spin_toggle")
                            )
                            AssistChip(
                                onClick = onActivateDance,
                                label = {
                                    Text(
                                        if (avatarConfig.animation == com.example.model.AvatarAnimation.DANCE_GROOVE) "Dancing" else "Dance",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = if (avatarConfig.animation == com.example.model.AvatarAnimation.DANCE_GROOVE) mayaTheme.secondary.copy(alpha = 0.22f) else mayaTheme.surface.copy(alpha = 0.7f),
                                    labelColor = if (avatarConfig.animation == com.example.model.AvatarAnimation.DANCE_GROOVE) mayaTheme.secondary else mayaTheme.onBackground
                                ),
                                modifier = Modifier.testTag("core_dance_toggle")
                            )
                            AssistChip(
                                onClick = onCycleVoiceChanger,
                                label = {
                                    Text(
                                        "Voice: ${avatarConfig.voiceChanger.label}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("core_voice_changer_chip")
                            )
                            AssistChip(
                                onClick = { onNavigateTab("studio") },
                                label = {
                                    Text(
                                        "10 3D Creator →",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("core_open_3d_creator")
                            )
                        }

                        Text(
                            text = if (isVoiceListening) stringResource(R.string.listening_hint)
                            else "Mood ${detectedUserMood.emoji} ${detectedUserMood.label} • ${stringResource(R.string.tap_to_speak)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isVoiceListening) mayaTheme.tertiary else mayaTheme.onSurfaceVariant
                        )

                        // Live streaming or latest Maya voice/AI readout
                        val readout = streamingReply.ifBlank { lastMayaReply.orEmpty() }
                        if (readout.isNotBlank()) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = mayaTheme.surface.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.2f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = readout,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mayaTheme.onBackground,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }

                        // Quick Voice / Text Command Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledIconButton(
                                onClick = onToggleVoiceInput,
                                shape = CircleShape,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = if (isVoiceListening) mayaTheme.secondary else mayaTheme.primary,
                                    contentColor = if (mayaTheme.isLight) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color(0xFF040A14)
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("core_voice_mic_button")
                            ) {
                                Icon(
                                    imageVector = if (isVoiceListening) Icons.Default.GraphicEq else Icons.Default.Mic,
                                    contentDescription = "Activate Maya Voice"
                                )
                            }

                            OutlinedTextField(
                                value = commandText,
                                onValueChange = { commandText = it },
                                placeholder = {
                                    Text(
                                        text = "Ask Maya or give a voice command…",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(24.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = mayaTheme.primary,
                                    unfocusedBorderColor = mayaTheme.primary.copy(alpha = 0.3f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("core_command_input")
                            )

                            FilledIconButton(
                                onClick = {
                                    if (commandText.isNotBlank()) {
                                        onSendCommand(commandText)
                                        commandText = ""
                                    }
                                },
                                enabled = commandText.isNotBlank() && !isGenerating,
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("core_send_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send to Maya"
                                )
                            }
                        }

                        if (lastOfflineMatch != null) {
                            val pct = (lastOfflineMatch.confidence * 100).toInt().coerceIn(0, 100)
                            Text(
                                text = "Local Match: ${lastOfflineMatch.title} ($pct% • ${lastOfflineMatch.matchType})",
                                style = MaterialTheme.typography.labelSmall,
                                color = mayaTheme.secondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Quick Voice / Action Prompts
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AssistChip(
                                onClick = { onToggleOfflineVoiceMode(!offlineVoiceMode) },
                                label = {
                                    Text(
                                        if (offlineVoiceMode) "Offline Mode: ON" else "Offline Mode: AUTO",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = if (offlineVoiceMode) {
                                        mayaTheme.secondary.copy(alpha = 0.24f)
                                    } else {
                                        mayaTheme.surface.copy(alpha = 0.7f)
                                    },
                                    labelColor = if (offlineVoiceMode) mayaTheme.secondary else mayaTheme.onBackground
                                ),
                                modifier = Modifier.testTag("offline_keyword_mode_toggle")
                            )
                            listOf(
                                if (permissions.torchEnabled) "Torch off" else "Torch on",
                                "Battery status",
                                "Live location",
                                "Show my IP",
                                "Set timer 5 minutes",
                                "Play my favourite song",
                                "Share screen"
                            ).forEach { chip ->
                                AssistChip(
                                    onClick = { onSendCommand(chip) },
                                    label = { Text(chip, style = MaterialTheme.typography.labelSmall) },
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = mayaTheme.surface.copy(alpha = 0.7f),
                                        labelColor = mayaTheme.onBackground
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Companion Emotion, App Access ON/OFF, Face Lock & Scroll Controls
            item {
                HudGlassCard(
                    accentColor = if (activeEmotion == com.example.model.MayaEmotionMode.COMPANION_ANGRY) {
                        androidx.compose.ui.graphics.Color(0xFFFF3D57)
                    } else mayaTheme.secondary
                ) {
                    HudSectionHeader(
                        title = "Companion Mood & Access Gate",
                        subtitle = "Mood: ${activeEmotion.label} • App Access: ${if (appAccessOn) "ON" else "OFF"}",
                        icon = Icons.Default.AutoAwesome
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.example.model.MayaEmotionMode.entries.forEach { mood ->
                            val selected = activeEmotion == mood
                            androidx.compose.material3.FilterChip(
                                selected = selected,
                                onClick = { onSelectEmotionMode(mood) },
                                label = { Text(mood.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    Text(
                        text = "VOICE TONE (${resolvedVoiceTone.label.uppercase()})",
                        style = MaterialTheme.typography.labelSmall,
                        color = mayaTheme.primary
                    )
                    val selectedVoiceTone = com.example.model.VoiceToneMode.fromRaw(profile?.voiceTone)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.example.model.VoiceToneMode.entries.forEach { tone ->
                            androidx.compose.material3.FilterChip(
                                selected = selectedVoiceTone == tone,
                                onClick = { onSelectVoiceTone(tone) },
                                label = { Text(tone.label, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }

                    com.example.ui.components.VoiceLanguageSelectorBar(
                        selectedLanguage = selectedVoiceLanguage,
                        onSelectLanguage = onSelectVoiceLanguage
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = mayaTheme.surface.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.22f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("App Access", style = MaterialTheme.typography.labelMedium, color = mayaTheme.onBackground)
                                androidx.compose.material3.Switch(
                                    checked = appAccessOn,
                                    onCheckedChange = onToggleAppAccess
                                )
                            }
                        }

                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = mayaTheme.surface.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.22f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Face Lock", style = MaterialTheme.typography.labelMedium, color = mayaTheme.onBackground)
                                androidx.compose.material3.Switch(
                                    checked = faceLockOn,
                                    onCheckedChange = onToggleFaceLock
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = onScrollUp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Scroll Up ↑")
                        }
                        androidx.compose.material3.OutlinedButton(
                            onClick = onScrollDown,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Scroll Down ↓")
                        }
                    }
                }
            }

            // Favourite Song Quick Player
            item {
                val favSong = profile?.favouriteSong.orEmpty()
                val favArtist = profile?.favouriteArtist.orEmpty()
                HudGlassCard(accentColor = mayaTheme.secondary) {
                    HudSectionHeader(
                        title = if (favSong.isNotBlank()) favSong else "Favourite Song",
                        subtitle = if (favSong.isNotBlank()) {
                            favArtist.ifBlank { "Tap Play to launch on YouTube" }
                        } else {
                            "Set your signature track in Themes & ID"
                        },
                        icon = Icons.Default.MusicNote,
                        trailing = {
                            Button(
                                onClick = {
                                    if (favSong.isNotBlank()) onPlayFavouriteSong()
                                    else onNavigateTab("profile")
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = mayaTheme.secondary),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("play_favourite_song_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (favSong.isNotBlank()) "Play" else "Set",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    )
                }
            }

            // Live Telemetry & Quick Device Controls
            item {
                HudGlassCard {
                    HudSectionHeader(
                        title = "Live Device Telemetry",
                        subtitle = "${network.transportType} • ${whatsappMessages.count { !it.seenInMaya }} unread WhatsApp",
                        icon = Icons.Default.Public,
                        trailing = {
                            Text(
                                text = "Open Systems →",
                                style = MaterialTheme.typography.labelMedium,
                                color = mayaTheme.primary,
                                modifier = Modifier
                                    .clickable { onNavigateTab("systems") }
                                    .padding(6.dp)
                            )
                        }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryTile(
                            label = "LOCAL IP",
                            value = network.localIpv4,
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryTile(
                            label = "PUBLIC IP",
                            value = network.publicIp,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val lat = location.latitude
                        val lng = location.longitude
                        val gpsVal = if (lat != null && lng != null) {
                            "${String.format(java.util.Locale.US, "%.5f", lat)}, ${String.format(java.util.Locale.US, "%.5f", lng)}"
                        } else location.statusMessage
                        TelemetryTile(
                            label = if (lat != null) "LIVE GPS (±${location.accuracyMeters?.toInt() ?: 0}m)" else "LIVE GPS",
                            value = gpsVal,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onRequestOrRefreshLocation() }
                        )
                        TelemetryTile(
                            label = "SCREEN SHARE",
                            value = if (permissions.screenShareActive) "ACTIVE" else "STANDBY",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TelemetryTile(
                            label = if (battery.isCharging) "BATTERY (CHARGING)" else "BATTERY POWER",
                            value = "${battery.levelPercent}%${if (battery.isPowerSaveMode) " • SAVER" else ""}",
                            modifier = Modifier.weight(1f)
                        )
                        TelemetryTile(
                            label = "THERMAL",
                            value = if (battery.temperatureCelsius > 0f) "${String.format(java.util.Locale.US, "%.1f", battery.temperatureCelsius)}°C" else "NOMINAL",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        QuickHudPill(
                            label = if (permissions.locationGranted) "Refresh GPS" else "Locate Me",
                            icon = Icons.Default.LocationOn,
                            onClick = onRequestOrRefreshLocation
                        )
                        QuickHudPill(
                            label = if (cameraGestureActive) "Gesture ON" else "Gesture Scroll",
                            icon = Icons.Default.CameraAlt,
                            onClick = onToggleCameraGesture
                        )
                        QuickHudPill(
                            label = if (permissions.torchEnabled) "Torch ON" else "Torch",
                            icon = if (permissions.torchEnabled) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                            onClick = onToggleTorch
                        )
                        QuickHudPill(
                            label = "Screen Share",
                            icon = Icons.Default.ScreenShare,
                            onClick = onRequestScreenShare
                        )
                        QuickHudPill(
                            label = "YouTube",
                            icon = Icons.Default.PlayArrow,
                            onClick = { onOpenYouTube(profile?.favouriteSong?.ifBlank { "Trending" } ?: "Trending") }
                        )
                        QuickHudPill(
                            label = "Instagram",
                            icon = Icons.Default.AutoAwesome,
                            onClick = onOpenInstagram
                        )
                        QuickHudPill(
                            label = "Coding Lab",
                            icon = Icons.Default.Code,
                            onClick = { onNavigateTab("assistant") }
                        )
                        QuickHudPill(
                            label = "Share Link",
                            icon = Icons.Default.Share,
                            onClick = onShareAppLink
                        )
                        QuickHudPill(
                            label = "Pin Shortcut",
                            icon = Icons.Default.AddToHomeScreen,
                            onClick = onInstallShortcut
                        )
                    }
                }
            }

            // Social Media Links Strip (if set)
            val socialLinks = listOfNotNull(
                profile?.instagramUrl?.takeIf { it.isNotBlank() }?.let { "Instagram" to it },
                profile?.youtubeUrl?.takeIf { it.isNotBlank() }?.let { "YouTube" to it },
                profile?.githubUrl?.takeIf { it.isNotBlank() }?.let { "GitHub" to it },
                profile?.linkedinUrl?.takeIf { it.isNotBlank() }?.let { "LinkedIn" to it },
                profile?.twitterUrl?.takeIf { it.isNotBlank() }?.let { "X" to it },
                profile?.websiteUrl?.takeIf { it.isNotBlank() }?.let { "Website" to it }
            )
            if (socialLinks.isNotEmpty()) {
                item {
                    HudGlassCard {
                        Text(
                            text = "MY SOCIAL LINKS",
                            style = MaterialTheme.typography.labelMedium,
                            color = mayaTheme.primary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            socialLinks.forEach { (label, url) ->
                                AssistChip(
                                    onClick = { onOpenUrl(url) },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showOfflineCommandsSheet) {
        com.example.ui.components.OfflineCommandsSheet(
            isOnline = network.isConnected,
            offlineVoiceMode = offlineVoiceMode,
            onDeviceSpeechSupported = onDeviceSpeechSupported,
            onToggleOfflineVoiceMode = onToggleOfflineVoiceMode,
            onRunOfflineCommand = onSendCommand,
            onDismiss = { showOfflineCommandsSheet = false }
        )
    }
}

@Composable
private fun TelemetryTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val mayaTheme = LocalMayaTheme.current
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = mayaTheme.surface.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.16f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = mayaTheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = mayaTheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickHudPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val mayaTheme = LocalMayaTheme.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = mayaTheme.primary.copy(alpha = 0.13f),
        border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.30f)),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = mayaTheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = mayaTheme.onBackground
            )
        }
    }
}
