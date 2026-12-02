package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.room.VoiceCommandLogEntity
import com.example.model.AssistantMode
import com.example.ui.theme.LocalMayaTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentVoiceCommandsSheet(
    voiceLogs: List<VoiceCommandLogEntity>,
    onReExecuteCommand: (String) -> Unit,
    onEditCommand: (String) -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    val mayaTheme = LocalMayaTheme.current
    val haptic = LocalHapticFeedback.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var voiceOnlyFilter by remember { mutableStateOf(false) }

    val distinctLogs = remember(voiceLogs, voiceOnlyFilter) {
        val base = if (voiceOnlyFilter) {
            voiceLogs.filter { it.mode == AssistantMode.VOICE.name }
        } else {
            voiceLogs
        }
        base.distinctBy { it.userCommand.trim().lowercase() }.take(25)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = mayaTheme.surfaceElevated,
        contentColor = mayaTheme.onBackground,
        modifier = Modifier.testTag("recent_voice_commands_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = mayaTheme.primary.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = mayaTheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Recent Voice Commands",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = mayaTheme.onBackground
                        )
                        Text(
                            text = "Tap any command to re-run instantly",
                            style = MaterialTheme.typography.labelSmall,
                            color = mayaTheme.onSurfaceVariant
                        )
                    }
                }

                if (voiceLogs.isNotEmpty()) {
                    IconButton(
                        onClick = onClearHistory,
                        modifier = Modifier.testTag("clear_voice_history_sheet_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = "Clear Command History",
                            tint = mayaTheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Filter Pills
            if (voiceLogs.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !voiceOnlyFilter,
                        onClick = { voiceOnlyFilter = false },
                        label = { Text("All Recent (${voiceLogs.distinctBy { it.userCommand.trim().lowercase() }.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = mayaTheme.primary.copy(alpha = 0.22f),
                            selectedLabelColor = mayaTheme.primary
                        ),
                        modifier = Modifier.testTag("history_filter_all")
                    )
                    FilterChip(
                        selected = voiceOnlyFilter,
                        onClick = { voiceOnlyFilter = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        },
                        label = { Text("Mic Only") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = mayaTheme.secondary.copy(alpha = 0.22f),
                            selectedLabelColor = mayaTheme.secondary,
                            selectedLeadingIconColor = mayaTheme.secondary
                        ),
                        modifier = Modifier.testTag("history_filter_voice_only")
                    )
                }
            }

            if (distinctLogs.isEmpty()) {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = mayaTheme.surface.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = null,
                            tint = mayaTheme.primary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = if (voiceOnlyFilter) "No mic-triggered commands yet" else "No recent voice commands yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = mayaTheme.onBackground
                        )
                        Text(
                            text = "Speak or send a command to Maya AI and it will appear here for 1-tap re-execution.",
                            style = MaterialTheme.typography.bodySmall,
                            color = mayaTheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("Show my IP", "Live location").forEach { quick ->
                                AssistChip(
                                    onClick = {
                                        onReExecuteCommand(quick)
                                        onDismiss()
                                    },
                                    label = { Text(quick, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(distinctLogs, key = { it.id }) { log ->
                        val isVoiceMode = log.mode == AssistantMode.VOICE.name
                        val timeStr = remember(log.timestampMillis) {
                            SimpleDateFormat("MMM dd • HH:mm", Locale.getDefault())
                                .format(Date(log.timestampMillis))
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = mayaTheme.surface.copy(alpha = 0.88f),
                            border = BorderStroke(
                                1.dp,
                                if (isVoiceMode) mayaTheme.secondary.copy(alpha = 0.4f)
                                else mayaTheme.primary.copy(alpha = 0.2f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onReExecuteCommand(log.userCommand)
                                    onDismiss()
                                }
                                .testTag("voice_history_item_${log.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (isVoiceMode) {
                                                mayaTheme.secondary.copy(alpha = 0.18f)
                                            } else {
                                                mayaTheme.primary.copy(alpha = 0.14f)
                                            }
                                        ) {
                                            Text(
                                                text = if (isVoiceMode) "VOICE" else log.mode,
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = if (isVoiceMode) mayaTheme.secondary else mayaTheme.primary,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = timeStr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mayaTheme.onSurfaceVariant
                                        )
                                    }

                                    Text(
                                        text = log.userCommand,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = mayaTheme.onBackground,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    if (log.mayaResponse.isNotBlank()) {
                                        Text(
                                            text = "Maya: ${log.mayaResponse}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mayaTheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        onEditCommand(log.userCommand)
                                        onDismiss()
                                    },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("edit_history_cmd_${log.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Command",
                                        tint = mayaTheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                FilledIconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onReExecuteCommand(log.userCommand)
                                        onDismiss()
                                    },
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = mayaTheme.primary,
                                        contentColor = if (mayaTheme.isLight) androidx.compose.ui.graphics.Color.White
                                        else androidx.compose.ui.graphics.Color(0xFF040A14)
                                    ),
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("rerun_history_cmd_${log.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = "Re-execute Command"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
