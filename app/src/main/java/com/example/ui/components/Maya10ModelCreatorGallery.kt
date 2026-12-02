package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.AvatarAnimation
import com.example.model.AvatarConfig
import com.example.model.Maya3DModelPreset

@DrawableRes
fun mayaPresetDrawableRes(preset: Maya3DModelPreset): Int = when (preset) {
    Maya3DModelPreset.COLLEGE_CHIC -> R.drawable.img_maya_preset_1
    Maya3DModelPreset.EVENING_GLAM -> R.drawable.img_maya_preset_2
    Maya3DModelPreset.TRADITIONAL_ROYAL -> R.drawable.img_maya_preset_3
    Maya3DModelPreset.COASTAL_BREEZE -> R.drawable.img_maya_preset_4
    Maya3DModelPreset.OFFICE_PRO -> R.drawable.img_maya_preset_5
    Maya3DModelPreset.YOGA_WELLNESS -> R.drawable.img_maya_preset_6
    Maya3DModelPreset.PARTY_STAR -> R.drawable.img_maya_preset_7
    Maya3DModelPreset.URBAN_CASUAL -> R.drawable.img_maya_preset_8
    Maya3DModelPreset.FAIRY_FANTASY -> R.drawable.img_maya_preset_9
    Maya3DModelPreset.GAMING_PRO -> R.drawable.img_maya_preset_10
}

@DrawableRes
fun resolvePresetDrawableForConfig(config: AvatarConfig): Int? {
    val byId = Maya3DModelPreset.entries.firstOrNull {
        config.id == "preset_${it.name.lowercase()}"
    }
    if (byId != null) return mayaPresetDrawableRes(byId)
    val byOutfit = Maya3DModelPreset.entries.firstOrNull {
        config.outfitStyle == it.outfitStyle
    }
    return byOutfit?.let { mayaPresetDrawableRes(it) }
}

private val NeonPurpleSurface = Color(0xFF14072C)
private val NeonDeepPanel = Color(0xFF0B041B)
private val NeonMagenta = Color(0xFFEC4899)
private val NeonPinkHot = Color(0xFFF43F9E)
private val NeonViolet = Color(0xFFA855F7)
private val NeonGold = Color(0xFFFACC15)

@Composable
fun Maya10ModelCreatorGallery(
    activeConfig: AvatarConfig,
    autoRotate360: Boolean,
    faceTrackingActive: Boolean,
    realtimeVoiceChatEnabled: Boolean,
    onSelectPreset: (Maya3DModelPreset) -> Unit,
    onFocusCustomAvatar: () -> Unit,
    onToggleVoiceChat: () -> Unit,
    onStartVideoCall: () -> Unit,
    onToggleDance: () -> Unit,
    onToggle360Rotation: () -> Unit,
    onCreateNow: () -> Unit,
    modifier: Modifier = Modifier
) {
    val presets = remember { Maya3DModelPreset.entries }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = NeonDeepPanel,
        border = BorderStroke(
            width = 1.6.dp,
            brush = Brush.linearGradient(listOf(NeonMagenta, NeonViolet, NeonMagenta))
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("maya_10_model_creator_card")
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF210A47), NeonDeepPanel, Color(0xFF170636))
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Neon Header matching poster style: Maya AI | 10 Maya 3D Model Creator | Realistic 3D AI Girl
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF280B52),
                    border = BorderStroke(1.2.dp, NeonMagenta),
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = "Maya AI Crown",
                            tint = NeonGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Maya AI",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "10 Maya 3D Model Creator",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.2.sp
                        ),
                        color = Color(0xFFF5D0FE),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Create Your Own 3D Girl - Talk, Chat, Dance & More...",
                        style = MaterialTheme.typography.labelSmall.copy(fontStyle = FontStyle.Italic),
                        color = Color(0xFFE9D5FF),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF240948),
                    border = BorderStroke(1.dp, NeonViolet),
                    modifier = Modifier.padding(start = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Realistic\n3D Girl",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                lineHeight = 12.sp
                            ),
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Icon(
                            imageVector = Icons.Default.Favorite,
                            contentDescription = null,
                            tint = NeonPinkHot,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            // Full-Body 10 Preset Poster Grid (5 columns on tablets/wide, 2 columns on compact phones)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 560.dp) 5 else 2
                val rows = remember(presets, columns) { presets.chunked(columns) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowPresets.forEach { preset ->
                                val isSelected = activeConfig.id == "preset_${preset.name.lowercase()}" ||
                                    activeConfig.outfitStyle == preset.outfitStyle
                                Maya10FullBodyPosterCard(
                                    preset = preset,
                                    selected = isSelected,
                                    onClick = { onSelectPreset(preset) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowPresets.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Bottom Neon Dock: 5 Action Squares + Glowing "Create Now >" Crown Button
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = NeonPurpleSurface.copy(alpha = 0.94f),
                border = BorderStroke(
                    width = 1.2.dp,
                    brush = Brush.horizontalGradient(listOf(NeonViolet, NeonMagenta, NeonViolet))
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        DockActionTile(
                            label = "Custom\nAvatar",
                            icon = Icons.Default.Checkroom,
                            active = false,
                            onClick = onFocusCustomAvatar,
                            modifier = Modifier.testTag("creator_action_custom")
                        )
                        DockActionTile(
                            label = if (realtimeVoiceChatEnabled) "Voice\nON" else "Voice\nChat",
                            icon = Icons.Default.Mic,
                            active = realtimeVoiceChatEnabled,
                            onClick = onToggleVoiceChat,
                            modifier = Modifier.testTag("creator_action_voice")
                        )
                        DockActionTile(
                            label = if (faceTrackingActive) "Video\nON" else "Video\nCall",
                            icon = Icons.Default.Videocam,
                            active = faceTrackingActive,
                            onClick = onStartVideoCall,
                            modifier = Modifier.testTag("creator_action_video")
                        )
                        DockActionTile(
                            label = if (activeConfig.animation == AvatarAnimation.DANCE_GROOVE) "Dance\nON" else "Dance\nAnim",
                            icon = Icons.Default.MusicNote,
                            active = activeConfig.animation == AvatarAnimation.DANCE_GROOVE,
                            onClick = onToggleDance,
                            modifier = Modifier.testTag("creator_action_dance")
                        )
                        DockActionTile(
                            label = if (autoRotate360) "360°\nON" else "360°\nRotate",
                            icon = Icons.Default.Autorenew,
                            active = autoRotate360,
                            onClick = onToggle360Rotation,
                            modifier = Modifier.testTag("creator_action_360")
                        )
                    }

                    // Glowing "Create Now >" CTA with Crown
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Transparent,
                            border = BorderStroke(1.5.dp, Color(0xFFF9A8D4)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(NeonPinkHot, NeonMagenta, NeonViolet)
                                    )
                                )
                                .clickable(onClick = onCreateNow)
                                .testTag("creator_create_now_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(PaddingValues(horizontal = 20.dp, vertical = 13.dp)),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Create Now",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.ExtraBold,
                                        fontStyle = FontStyle.Italic
                                    ),
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Create Now",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.WorkspacePremium,
                            contentDescription = null,
                            tint = NeonGold,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = (-14).dp, y = (-8).dp)
                                .size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Maya10FullBodyPosterCard(
    preset: Maya3DModelPreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val drawableId = remember(preset) { mayaPresetDrawableRes(preset) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NeonDeepPanel,
        border = BorderStroke(
            width = if (selected) 2.5.dp else 1.3.dp,
            brush = if (selected) {
                Brush.linearGradient(listOf(Color(0xFF00E5FF), NeonPinkHot, NeonGold))
            } else {
                Brush.linearGradient(listOf(NeonMagenta.copy(alpha = 0.85f), NeonViolet.copy(alpha = 0.85f)))
            }
        ),
        modifier = modifier
            .aspectRatio(0.56f)
            .clickable(onClick = onClick)
            .semantics { contentDescription = "Preset ${preset.number}: ${preset.title}, ${preset.subtitle}" }
            .testTag("maya_preset_card_${preset.number}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Realistic Full-Body 3D Girl Render
            Image(
                painter = painterResource(id = drawableId),
                contentDescription = "${preset.title} full body 3D model",
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
            )

            // Soft top & bottom scrim for pill legibility without obscuring face or shoes
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color(0xAA0A0418), Color.Transparent))
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color(0xBB0A0418)))
                    )
            )

            // Top Number Badge (1..10) + Dark Pill Title matching poster layout
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(6.dp)
                    .align(Alignment.TopStart),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = NeonPinkHot,
                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.7f)),
                    modifier = Modifier.size(24.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = preset.number.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xD6120728),
                    border = BorderStroke(0.8.dp, NeonViolet.copy(alpha = 0.65f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = preset.title,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }

            // Bottom subtle status / active indicator
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
                    .align(Alignment.BottomCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = Color(0xFFE9D5FF),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF00E5FF)
                    ) {
                        Text(
                            text = "3D ON",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 9.sp
                            ),
                            color = Color(0xFF040A14),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DockActionTile(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (active) NeonPinkHot.copy(alpha = 0.30f) else Color(0xFF1D0B3C),
        border = BorderStroke(
            width = if (active) 1.5.dp else 1.dp,
            color = if (active) Color(0xFF00E5FF) else NeonViolet.copy(alpha = 0.7f)
        ),
        modifier = modifier
            .defaultMinSize(minWidth = 68.dp, minHeight = 56.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label.replace('\n', ' '),
                tint = if (active) Color(0xFF00E5FF) else NeonPinkHot,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    lineHeight = 12.sp
                ),
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}
