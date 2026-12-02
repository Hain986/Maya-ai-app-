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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalMayaTheme
import com.example.voice.OfflineCommandCategory
import com.example.voice.OfflineKeywordDetector

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineCommandsSheet(
    isOnline: Boolean,
    offlineVoiceMode: Boolean,
    onDeviceSpeechSupported: Boolean,
    onToggleOfflineVoiceMode: (Boolean) -> Unit,
    onRunOfflineCommand: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val mayaTheme = LocalMayaTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedCategory by remember { mutableStateOf<OfflineCommandCategory?>(null) }

    val commands = remember(selectedCategory) {
        val base = OfflineKeywordDetector.commandCatalog
        if (selectedCategory == null) base else base.filter { it.category == selectedCategory }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = mayaTheme.surfaceElevated,
        contentColor = mayaTheme.onBackground,
        modifier = Modifier.testTag("offline_commands_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                        color = mayaTheme.secondary.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, mayaTheme.secondary.copy(alpha = 0.4f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = mayaTheme.secondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "Offline Local Keyword Engine",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = mayaTheme.onBackground
                        )
                        Text(
                            text = if (onDeviceSpeechSupported) {
                                "On-device Speech + Commons-Text Fuzzy/Phonetic"
                            } else {
                                "Prefer-Offline ASR + Commons-Text Fuzzy/Phonetic"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = mayaTheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Offline Voice Mode Switch Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = mayaTheme.surface.copy(alpha = 0.88f),
                border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (!isOnline) "Offline Mode (Auto-Active: No Internet)" else "Force Offline Keyword Voice Mode",
                            style = MaterialTheme.typography.labelLarge,
                            color = mayaTheme.onBackground
                        )
                        Text(
                            text = "Uses local on-device SpeechRecognizer & executes matched commands without cloud calls.",
                            style = MaterialTheme.typography.labelSmall,
                            color = mayaTheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = offlineVoiceMode || !isOnline,
                        onCheckedChange = onToggleOfflineVoiceMode,
                        modifier = Modifier.testTag("offline_sheet_mode_switch")
                    )
                }
            }

            // Category Filter Chips
            androidx.compose.foundation.lazy.LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All (${OfflineKeywordDetector.commandCatalog.size})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = mayaTheme.primary.copy(alpha = 0.22f),
                            selectedLabelColor = mayaTheme.primary
                        )
                    )
                }
                items(OfflineCommandCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = mayaTheme.secondary.copy(alpha = 0.22f),
                            selectedLabelColor = mayaTheme.secondary
                        )
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(commands, key = { it.action.name }) { spec ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = mayaTheme.surface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.2f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                onRunOfflineCommand(spec.samplePhrase)
                                onDismiss()
                            }
                            .testTag("offline_cmd_${spec.action.name}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = null,
                                tint = mayaTheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = spec.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = mayaTheme.onBackground
                                )
                                Text(
                                    text = "Say: ${spec.triggers.take(3).joinToString(" • ") { "\"$it\"" }}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mayaTheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FilledIconButton(
                                onClick = {
                                    onRunOfflineCommand(spec.samplePhrase)
                                    onDismiss()
                                },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = mayaTheme.primary,
                                    contentColor = if (mayaTheme.isLight) androidx.compose.ui.graphics.Color.White
                                    else androidx.compose.ui.graphics.Color(0xFF040A14)
                                ),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = "Run ${spec.title}"
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
        }
    }
}
