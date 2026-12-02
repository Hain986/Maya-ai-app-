package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AddReaction
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.MayaReactions
import com.example.ui.theme.LocalMayaTheme

@Composable
fun QuickEmojiReactionBar(
    visible: Boolean,
    messageId: String,
    activeReactions: List<String>,
    onSelectEmoji: (String) -> Unit,
    onOpenMore: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mayaTheme = LocalMayaTheme.current
    val haptic = LocalHapticFeedback.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(spring(stiffness = Spring.StiffnessMedium)) +
            expandVertically(spring(dampingRatio = Spring.DampingRatioMediumBouncy)),
        exit = fadeOut(spring(stiffness = Spring.StiffnessHigh)) + shrinkVertically(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(50),
            color = mayaTheme.surfaceElevated,
            tonalElevation = 6.dp,
            border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.45f)),
            modifier = Modifier
                .padding(vertical = 4.dp)
                .testTag("quick_reaction_bar_$messageId")
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MayaReactions.QUICK_EMOJIS.forEach { emoji ->
                    val isSelected = emoji in activeReactions
                    val scale by animateFloatAsState(
                        targetValue = if (isSelected) 1.12f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "emoji_scale"
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (isSelected) {
                            mayaTheme.primary.copy(alpha = 0.24f)
                        } else {
                            mayaTheme.surface.copy(alpha = 0.55f)
                        },
                        border = if (isSelected) {
                            BorderStroke(1.dp, mayaTheme.primary)
                        } else {
                            null
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(36.dp)
                            .scale(scale)
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectEmoji(emoji)
                            }
                            .semantics { contentDescription = "React with $emoji" }
                            .testTag("quick_emoji_${messageId}_$emoji")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = emoji, fontSize = 18.sp)
                        }
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = mayaTheme.secondary.copy(alpha = 0.16f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .clickable { onOpenMore() }
                        .testTag("more_emojis_btn_$messageId")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "More emoji reactions",
                            tint = mayaTheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = mayaTheme.surface.copy(alpha = 0.5f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(30.dp)
                        .clip(CircleShape)
                        .clickable { onDismiss() }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close reaction bar",
                            tint = mayaTheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MessageReactionsRow(
    messageId: String,
    reactions: List<String>,
    onToggleReaction: (String) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mayaTheme = LocalMayaTheme.current
    val haptic = LocalHapticFeedback.current

    if (reactions.isEmpty()) return

    FlowRow(
        modifier = modifier.padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        reactions.forEach { emoji ->
            Surface(
                shape = RoundedCornerShape(50),
                color = mayaTheme.primary.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.55f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleReaction(emoji)
                    }
                    .semantics { contentDescription = "Remove $emoji reaction" }
                    .testTag("reaction_chip_${messageId}_$emoji")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(text = emoji, fontSize = 14.sp)
                    Text(
                        text = "1",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = mayaTheme.primary
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(50),
            color = mayaTheme.surface.copy(alpha = 0.72f),
            border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.25f)),
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .clickable { onAddClick() }
                .testTag("add_more_reaction_chip_$messageId")
        ) {
            Box(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.AddReaction,
                    contentDescription = "Add another reaction",
                    tint = mayaTheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmojiReactionPickerDialog(
    activeReactions: List<String>,
    onToggleEmoji: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val mayaTheme = LocalMayaTheme.current
    val haptic = LocalHapticFeedback.current

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = mayaTheme.surfaceElevated,
            border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("emoji_picker_dialog")
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "React to Message",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = mayaTheme.onBackground
                        )
                        Text(
                            text = "Tap any emoji to toggle (${activeReactions.size}/${MayaReactions.MAX_REACTIONS_PER_MESSAGE} active)",
                            style = MaterialTheme.typography.labelSmall,
                            color = mayaTheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Outlined.AddReaction,
                        contentDescription = null,
                        tint = mayaTheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    maxItemsInEachRow = 6
                ) {
                    MayaReactions.ALL_EMOJIS.forEach { emoji ->
                        val isSelected = emoji in activeReactions
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = if (isSelected) {
                                mayaTheme.primary.copy(alpha = 0.22f)
                            } else {
                                mayaTheme.surface.copy(alpha = 0.85f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) mayaTheme.primary else mayaTheme.primary.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(MaterialTheme.shapes.medium)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleEmoji(emoji)
                                }
                                .semantics { contentDescription = "Toggle $emoji reaction" }
                                .testTag("dialog_emoji_$emoji")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(text = emoji, fontSize = 20.sp)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = mayaTheme.primary),
                        modifier = Modifier.testTag("emoji_picker_done_btn")
                    ) {
                        Text("Done")
                    }
                }
            }
        }
    }
}
