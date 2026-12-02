package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Animation
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.room.SavedAvatarEntity
import com.example.model.AvatarAccessory
import com.example.model.AvatarAnimation
import com.example.model.AvatarArchetype
import com.example.model.AvatarConfig
import com.example.model.AvatarExpression
import com.example.model.AvatarHairStyle
import com.example.model.AvatarOutfitStyle
import com.example.model.FaceTrackingPose
import com.example.model.Maya3DModelPreset
import com.example.model.RoomEnvironment
import com.example.model.VoiceChangerPreset
import com.example.ui.theme.LocalMayaTheme
import com.example.ui.theme.MayaThemeRegistry

private data class AvatarPaletteOption(
    val label: String,
    val primaryHex: String,
    val secondaryHex: String,
    val skinHex: String,
    val hairHex: String,
    val roomGlowHex: String
)

private val avatarPaletteOptions = listOf(
    AvatarPaletteOption("Cyber Cyan", "#00E5FF", "#D946EF", "#F5C6A5", "#4A2518", "#7C3AED"),
    AvatarPaletteOption("Solar Gold", "#F59E0B", "#38BDF8", "#E8B18B", "#1F140E", "#0EA5E9"),
    AvatarPaletteOption("Sakura Rose", "#FB7185", "#A855F7", "#FDE0CE", "#EC4899", "#9333EA"),
    AvatarPaletteOption("Emerald Matrix", "#22C55E", "#06B6D4", "#C68B64", "#0F172A", "#10B981"),
    AvatarPaletteOption("Royal Violet", "#A855F7", "#EC4899", "#8D5524", "#1E1B4B", "#6366F1")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Avatar3DCreatorTab(
    config: AvatarConfig,
    savedAvatars: List<SavedAvatarEntity>,
    isSpeaking: Boolean,
    isListening: Boolean,
    audioLevel: Float,
    faceTrackingActive: Boolean,
    facePose: FaceTrackingPose,
    autoRotate360: Boolean,
    realtimeVoiceChatEnabled: Boolean,
    isGeneratingFromPhoto: Boolean,
    onUpdateName: (String) -> Unit,
    onUpdateArchetype: (AvatarArchetype) -> Unit,
    onUpdateHair: (AvatarHairStyle) -> Unit,
    onUpdateOutfit: (AvatarOutfitStyle) -> Unit,
    onUpdateAccessory: (AvatarAccessory) -> Unit,
    onUpdateAnimation: (AvatarAnimation) -> Unit,
    onUpdateExpression: (AvatarExpression) -> Unit,
    onUpdateRoom: (RoomEnvironment) -> Unit,
    onUpdatePalette: (String, String, String, String, String) -> Unit,
    onSelectVoiceChanger: (VoiceChangerPreset) -> Unit,
    onToggleFaceTracking: () -> Unit,
    onToggleAutoRotate360: () -> Unit,
    onSelectModelPreset: (Maya3DModelPreset) -> Unit,
    onToggleVoiceChat: () -> Unit,
    onStartVideoCall: () -> Unit,
    onActivateDance: () -> Unit,
    onCreateNow: () -> Unit,
    onGenerateFromPhoto: (Bitmap) -> Unit,
    onTestLipSyncVoice: (String) -> Unit,
    onSaveAvatar: () -> Unit,
    onLoadAvatar: (SavedAvatarEntity) -> Unit,
    onDeleteAvatar: (String) -> Unit,
    onShareAvatar: () -> Unit
) {
    val mayaTheme = LocalMayaTheme.current
    val context = LocalContext.current
    var nameInput by remember(config.id, config.avatarName) { mutableStateOf(config.avatarName) }
    var showCustomCreator by remember { mutableStateOf(true) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, uri)
                    ImageDecoder.decodeBitmap(source)
                } else {
                    @Suppress("DEPRECATION")
                    MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
                }
            }.onSuccess { bmp ->
                onGenerateFromPhoto(bmp)
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // 1. Live 360° 3D Avatar Viewport + Photo-to-3D + Face Tracking + Lip Sync
        HudGlassCard(accentColor = mayaTheme.primary) {
            Maya3DAvatarViewport(
                config = config,
                isSpeaking = isSpeaking,
                isListening = isListening,
                audioLevel = audioLevel,
                faceTrackingActive = faceTrackingActive,
                facePose = facePose,
                autoRotate360 = autoRotate360,
                height = 290.dp,
                onAvatarTap = {
                    onTestLipSyncVoice(
                        "Hello! I am ${config.avatarName}, your 3D Maya AI companion inside ${config.roomEnvironment.label}."
                    )
                }
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !isGeneratingFromPhoto,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("photo_to_3d_avatar_button")
                ) {
                    if (isGeneratingFromPhoto) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Photo → 3D")
                    }
                }

                OutlinedButton(
                    onClick = {
                        onTestLipSyncVoice(
                            "Live lip sync and ${config.voiceChanger.label} voice engine active! How do I look in 3D?"
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("test_avatar_lip_sync_button")
                ) {
                    Icon(Icons.Default.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Test Lip Sync")
                }
            }

            Surface(
                shape = MaterialTheme.shapes.medium,
                color = mayaTheme.surface.copy(alpha = 0.78f),
                border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.24f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Face, contentDescription = null, tint = mayaTheme.primary)
                        Column {
                            Text(
                                text = "ML Kit 3D Face Tracking",
                                style = MaterialTheme.typography.labelLarge,
                                color = mayaTheme.onBackground
                            )
                            Text(
                                text = if (faceTrackingActive) {
                                    if (facePose.faceDetected) {
                                        "Yaw ${facePose.yawDegrees.toInt()}° • Pitch ${facePose.pitchDegrees.toInt()}° • Roll ${facePose.rollDegrees.toInt()}° • ${facePose.landmarkCount} landmarks"
                                    } else {
                                        "Scanning front camera for facial landmarks..."
                                    }
                                } else {
                                    "Mirror live head rotation, blinks & smile onto 3D avatar"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = mayaTheme.onSurfaceVariant
                            )
                        }
                    }
                    Switch(
                        checked = faceTrackingActive,
                        onCheckedChange = { onToggleFaceTracking() },
                        modifier = Modifier.testTag("avatar_face_tracking_switch")
                    )
                }
            }
        }

        // 1B. 10 Maya 3D Model Creator Showcase + Quick Action Dock + Create Now CTA
        Maya10ModelCreatorGallery(
            activeConfig = config,
            autoRotate360 = autoRotate360,
            faceTrackingActive = faceTrackingActive,
            realtimeVoiceChatEnabled = realtimeVoiceChatEnabled,
            onSelectPreset = onSelectModelPreset,
            onFocusCustomAvatar = { showCustomCreator = !showCustomCreator },
            onToggleVoiceChat = onToggleVoiceChat,
            onStartVideoCall = onStartVideoCall,
            onToggleDance = onActivateDance,
            onToggle360Rotation = onToggleAutoRotate360,
            onCreateNow = onCreateNow
        )

        // 2. Custom Character Creator
        if (showCustomCreator) {
        HudGlassCard(accentColor = mayaTheme.secondary) {
            HudSectionHeader(
                title = "Custom Character Creator",
                subtitle = "Sculpt identity, hair, outfit, accessories & palette",
                icon = Icons.Default.Palette
            )

            OutlinedTextField(
                value = nameInput,
                onValueChange = {
                    nameInput = it
                    onUpdateName(it)
                },
                label = { Text("3D Avatar Name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("avatar_name_input")
            )

            Text("COLOR PALETTE", style = MaterialTheme.typography.labelSmall, color = mayaTheme.primary)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                avatarPaletteOptions.forEach { pal ->
                    val pColor = MayaThemeRegistry.parseHexColor(pal.primaryHex, mayaTheme.primary)
                    val sColor = MayaThemeRegistry.parseHexColor(pal.secondaryHex, mayaTheme.secondary)
                    val isSelected = config.primaryHex.equals(pal.primaryHex, ignoreCase = true)
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) pColor.copy(alpha = 0.22f) else mayaTheme.surface.copy(alpha = 0.7f),
                        border = BorderStroke(if (isSelected) 2.dp else 1.dp, pColor.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .clickable {
                                onUpdatePalette(
                                    pal.primaryHex,
                                    pal.secondaryHex,
                                    pal.skinHex,
                                    pal.hairHex,
                                    pal.roomGlowHex
                                )
                            }
                            .testTag("avatar_palette_${pal.label}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(pColor).border(1.dp, sColor, CircleShape))
                            Text(pal.label, style = MaterialTheme.typography.labelSmall, color = mayaTheme.onBackground)
                        }
                    }
                }
            }

            Text("ARCHETYPE", style = MaterialTheme.typography.labelSmall, color = mayaTheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AvatarArchetype.entries.forEach { arch ->
                    FilterChip(
                        selected = config.archetype == arch,
                        onClick = { onUpdateArchetype(arch) },
                        label = { Text(arch.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("archetype_${arch.name}")
                    )
                }
            }

            Text("HAIR STYLE", style = MaterialTheme.typography.labelSmall, color = mayaTheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AvatarHairStyle.entries.forEach { hair ->
                    FilterChip(
                        selected = config.hairStyle == hair,
                        onClick = { onUpdateHair(hair) },
                        label = { Text(hair.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Text("OUTFIT", style = MaterialTheme.typography.labelSmall, color = mayaTheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AvatarOutfitStyle.entries.forEach { outfit ->
                    FilterChip(
                        selected = config.outfitStyle == outfit,
                        onClick = { onUpdateOutfit(outfit) },
                        label = { Text(outfit.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Text("ACCESSORY", style = MaterialTheme.typography.labelSmall, color = mayaTheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AvatarAccessory.entries.forEach { acc ->
                    FilterChip(
                        selected = config.accessory == acc,
                        onClick = { onUpdateAccessory(acc) },
                        label = { Text(acc.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }
        }

        // 3. Animation Library & Facial Expression
        HudGlassCard(accentColor = mayaTheme.tertiary) {
            HudSectionHeader(
                title = "3D Animation & Expression Engine",
                subtitle = "Switch live body poses & reactive emotions",
                icon = Icons.Default.Animation
            )

            Text("ANIMATION LIBRARY", style = MaterialTheme.typography.labelSmall, color = mayaTheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AvatarAnimation.entries.forEach { anim ->
                    FilterChip(
                        selected = config.animation == anim,
                        onClick = { onUpdateAnimation(anim) },
                        label = { Text(anim.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("anim_${anim.name}")
                    )
                }
            }

            Text("ADVANCED 12-EMOTION CREATOR", style = MaterialTheme.typography.labelSmall, color = mayaTheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AvatarExpression.entries.forEach { exp ->
                    val emoji = when (exp) {
                        AvatarExpression.HAPPY -> "😊"
                        AvatarExpression.LAUGHING -> "😆"
                        AvatarExpression.CRYING -> "😢"
                        AvatarExpression.ANGRY -> "😠"
                        AvatarExpression.LOVE -> "🥰"
                        AvatarExpression.SURPRISE -> "😲"
                        AvatarExpression.SHY -> "🫣"
                        AvatarExpression.THINKING -> "🤔"
                        AvatarExpression.WINK -> "😉"
                        AvatarExpression.SLEEPY -> "😴"
                        AvatarExpression.EXCITED -> "🤩"
                        AvatarExpression.SAD -> "😭"
                        AvatarExpression.CARING -> "💜"
                        AvatarExpression.STORYTELLER -> "📖"
                        else -> "✨"
                    }
                    FilterChip(
                        selected = config.expression == exp,
                        onClick = { onUpdateExpression(exp) },
                        label = { Text("$emoji ${exp.label}", style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("emotion_${exp.name}")
                    )
                }
            }
        }

        // 4. 3D Room Creator + Voice Changer
        HudGlassCard(accentColor = mayaTheme.primary) {
            HudSectionHeader(
                title = "3D Room Creator & AI Voice Changer",
                subtitle = "Set 3D holographic background room & AI voice timbre",
                icon = Icons.Default.Home
            )

            Text("3D ROOM BACKGROUND", style = MaterialTheme.typography.labelSmall, color = mayaTheme.primary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                RoomEnvironment.entries.forEach { room ->
                    FilterChip(
                        selected = config.roomEnvironment == room,
                        onClick = { onUpdateRoom(room) },
                        label = { Text(room.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("room_${room.name}")
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.RecordVoiceOver, contentDescription = null, tint = mayaTheme.secondary, modifier = Modifier.size(16.dp))
                Text("AI VOICE CHANGER", style = MaterialTheme.typography.labelSmall, color = mayaTheme.secondary)
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                VoiceChangerPreset.entries.forEach { preset ->
                    FilterChip(
                        selected = config.voiceChanger == preset,
                        onClick = { onSelectVoiceChanger(preset) },
                        label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("voice_changer_${preset.name}")
                    )
                }
            }
        }

        // 5. Save & Share 3D Avatar Models
        HudGlassCard(accentColor = mayaTheme.secondary) {
            HudSectionHeader(
                title = "Avatar Save & Share Vault (${savedAvatars.size})",
                subtitle = "Persist 3D models locally & share specs",
                icon = Icons.Default.AutoAwesome
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSaveAvatar,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_3d_avatar_button")
                ) {
                    Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Model")
                }
                OutlinedButton(
                    onClick = onShareAvatar,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_3d_avatar_button")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Model")
                }
            }

            if (savedAvatars.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    savedAvatars.forEach { saved ->
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = mayaTheme.surface.copy(alpha = 0.82f),
                            border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLoadAvatar(saved) }
                                .semantics { contentDescription = "Load saved 3D avatar ${saved.avatarName}" }
                                .testTag("saved_avatar_${saved.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = saved.avatarName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = mayaTheme.onBackground
                                    )
                                    Text(
                                        text = "${saved.archetype} • ${saved.roomEnvironment} • ${saved.voiceChanger}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = mayaTheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteAvatar(saved.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Delete Saved Avatar ${saved.avatarName}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
