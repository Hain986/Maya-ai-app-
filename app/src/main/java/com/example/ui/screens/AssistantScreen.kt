package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.outlined.AddReaction
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.example.model.AssistantMode
import com.example.model.ChatMessageItem
import com.example.model.ChatSender
import com.example.model.DetectedUserMood
import com.example.model.VoiceChangerPreset
import com.example.system.GestureScrollDirection
import com.example.ui.components.EmojiReactionPickerDialog
import com.example.ui.components.HudGlassCard
import com.example.ui.components.MayaScreenBackdrop
import com.example.ui.components.MessageReactionsRow
import com.example.ui.components.ObserveGestureScroll
import com.example.ui.components.QuickEmojiReactionBar
import com.example.ui.components.RecentVoiceCommandsSheet
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalMayaTheme
import com.example.viewmodel.UiState
import kotlinx.coroutines.flow.SharedFlow

@Composable
fun AssistantScreen(
    messagesState: UiState<List<ChatMessageItem>>,
    selectedMode: AssistantMode,
    streamingReply: String,
    isGenerating: Boolean,
    aiError: String?,
    isVoiceListening: Boolean,
    isSpeaking: Boolean,
    autoSpeakEnabled: Boolean,
    onSelectMode: (AssistantMode) -> Unit,
    onSendPrompt: (String) -> Unit,
    onToggleVoice: () -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onClearChat: () -> Unit,
    onDismissError: () -> Unit,
    voiceLogs: List<com.example.data.room.VoiceCommandLogEntity> = emptyList(),
    onClearVoiceLogs: () -> Unit = {},
    selectedVoiceLanguage: com.example.model.VoiceLanguage = com.example.model.VoiceLanguage.AUTO,
    onSelectVoiceLanguage: (com.example.model.VoiceLanguage) -> Unit = {},
    onToggleReaction: (messageId: String, emoji: String) -> Unit = { _, _ -> },
    isOnline: Boolean = true,
    offlineVoiceMode: Boolean = false,
    onDeviceSpeechSupported: Boolean = false,
    onToggleOfflineVoiceMode: (Boolean) -> Unit = {},
    detectedUserMood: DetectedUserMood = DetectedUserMood.NEUTRAL,
    memoryCount: Int = 0,
    onOpenMemoryBrain: () -> Unit = {},
    realtimeVoiceChatEnabled: Boolean = false,
    onToggleRealtimeVoiceChat: (Boolean) -> Unit = {},
    activeVoiceChanger: VoiceChangerPreset = VoiceChangerPreset.NATURAL_MAYA,
    onCycleVoiceChanger: () -> Unit = {},
    scrollSignal: SharedFlow<GestureScrollDirection>? = null,
    modifier: Modifier = Modifier
) {
    val mayaTheme = LocalMayaTheme.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    var input by remember { mutableStateOf("") }
    var showRoomLogs by remember { mutableStateOf(false) }
    var showReactedOnly by remember { mutableStateOf(false) }
    var showVoiceHistorySheet by remember { mutableStateOf(false) }
    var showOfflineSheet by remember { mutableStateOf(false) }
    var activeReactionBarMsgId by remember { mutableStateOf<String?>(null) }
    var reactionDialogMsgId by remember { mutableStateOf<String?>(null) }
    var pullUpOffsetPx by remember { mutableFloatStateOf(0f) }
    val pullUpThresholdPx = remember(density) { with(density) { 68.dp.toPx() } }
    val listState = rememberLazyListState()

    ObserveGestureScroll(listState = listState, scrollSignal = scrollSignal)

    val feedSwipeUpConnection = remember(listState, showRoomLogs, pullUpThresholdPx) {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput && !showRoomLogs && !listState.canScrollForward) {
                    if (available.y < 0f) {
                        pullUpOffsetPx = (pullUpOffsetPx + (-available.y)).coerceAtMost(pullUpThresholdPx * 1.4f)
                        if (pullUpOffsetPx >= pullUpThresholdPx && !showVoiceHistorySheet) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            showVoiceHistorySheet = true
                            pullUpOffsetPx = 0f
                        }
                    } else if (available.y > 0f && pullUpOffsetPx > 0f) {
                        pullUpOffsetPx = (pullUpOffsetPx - available.y).coerceAtLeast(0f)
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (!showRoomLogs && !listState.canScrollForward && available.y < -900f && !showVoiceHistorySheet) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    showVoiceHistorySheet = true
                }
                pullUpOffsetPx = 0f
                return Velocity.Zero
            }
        }
    }

    val allMessages = (messagesState as? UiState.Success)?.data.orEmpty()
    val reactedCount = remember(allMessages) { allMessages.count { it.reactions.isNotEmpty() } }
    val messages = remember(allMessages, showReactedOnly) {
        if (showReactedOnly) allMessages.filter { it.reactions.isNotEmpty() } else allMessages
    }

    LaunchedEffect(messages.size, streamingReply) {
        if (messages.isNotEmpty() && !showReactedOnly) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    MayaScreenBackdrop(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top Mode Bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "MAYA AI & CODING LAB",
                            style = MaterialTheme.typography.labelMedium,
                            color = mayaTheme.primary
                        )
                        Text(
                            text = "Gemini 3.8 Neural Engine",
                            style = MaterialTheme.typography.titleLarge,
                            color = mayaTheme.onBackground
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AssistChip(
                            onClick = { showRoomLogs = !showRoomLogs },
                            label = { Text(if (showRoomLogs) "Live Chat" else "Room Logs (${voiceLogs.size})") }
                        )
                        IconButton(
                            onClick = {
                                if (isSpeaking) onStopSpeaking() else onToggleAutoSpeak(!autoSpeakEnabled)
                            }
                        ) {
                            Icon(
                                imageVector = if (autoSpeakEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                contentDescription = "Toggle Auto-Speak",
                                tint = if (autoSpeakEnabled) mayaTheme.primary else mayaTheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onClearChat) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Clear Conversation",
                                tint = mayaTheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (!showRoomLogs) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AssistantMode.entries.forEach { mode ->
                            FilterChip(
                                selected = selectedMode == mode && !showReactedOnly,
                                onClick = {
                                    showReactedOnly = false
                                    onSelectMode(mode)
                                },
                                label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = mayaTheme.primary.copy(alpha = 0.22f),
                                    selectedLabelColor = mayaTheme.primary
                                )
                            )
                        }
                        FilterChip(
                            selected = showReactedOnly,
                            onClick = { showReactedOnly = !showReactedOnly },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Favorite,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (reactedCount > 0) "Reacted ($reactedCount)" else "Reacted",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = mayaTheme.secondary.copy(alpha = 0.22f),
                                selectedLabelColor = mayaTheme.secondary,
                                selectedLeadingIconColor = mayaTheme.secondary
                            ),
                            modifier = Modifier.testTag("filter_reacted_messages_chip")
                        )
                        FilterChip(
                            selected = !isOnline || offlineVoiceMode,
                            onClick = { showOfflineSheet = true },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.CloudOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (!isOnline || offlineVoiceMode) "Offline Active" else "Offline Cmds",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = mayaTheme.secondary.copy(alpha = 0.22f),
                                selectedLabelColor = mayaTheme.secondary,
                                selectedLeadingIconColor = mayaTheme.secondary
                            ),
                            modifier = Modifier.testTag("assistant_offline_commands_chip")
                        )
                        FilterChip(
                            selected = realtimeVoiceChatEnabled,
                            onClick = { onToggleRealtimeVoiceChat(!realtimeVoiceChatEnabled) },
                            label = {
                                Text(
                                    text = if (realtimeVoiceChatEnabled) "Live Voice: ON" else "Live Voice",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = mayaTheme.primary.copy(alpha = 0.22f),
                                selectedLabelColor = mayaTheme.primary
                            ),
                            modifier = Modifier.testTag("assistant_live_voice_chip")
                        )
                        AssistChip(
                            onClick = onOpenMemoryBrain,
                            label = {
                                Text(
                                    text = "Memory ($memoryCount)",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.testTag("assistant_memory_chip")
                        )
                        AssistChip(
                            onClick = onCycleVoiceChanger,
                            label = {
                                Text(
                                    text = "${detectedUserMood.emoji} ${detectedUserMood.label} • ${activeVoiceChanger.label}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            },
                            modifier = Modifier.testTag("assistant_mood_voice_chip")
                        )
                    }

                    if (!isOnline || offlineVoiceMode) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = mayaTheme.secondary.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, mayaTheme.secondary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showOfflineSheet = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (!isOnline) {
                                        "No internet • Local keyword voice engine active"
                                    } else {
                                        "Offline Keyword Mode ON • Local commands execute directly"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mayaTheme.onBackground,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "View Cmds",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = mayaTheme.secondary
                                )
                            }
                        }
                    }

                    com.example.ui.components.VoiceLanguageSelectorBar(
                        selectedLanguage = selectedVoiceLanguage,
                        onSelectLanguage = onSelectVoiceLanguage,
                        compactHeader = true
                    )
                }
            }

            // Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .nestedScroll(feedSwipeUpConnection),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (showRoomLogs) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Room DB Persistent Voice & Command Logs (${voiceLogs.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = mayaTheme.primary
                            )
                            if (voiceLogs.isNotEmpty()) {
                                AssistChip(
                                    onClick = onClearVoiceLogs,
                                    label = { Text("Clear Room Logs") }
                                )
                            }
                        }
                    }
                    if (voiceLogs.isEmpty()) {
                        item {
                            HudGlassCard {
                                Text(
                                    text = "No Room database voice logs recorded yet. Commands and responses spoken or typed will persist locally in Room.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mayaTheme.onSurfaceVariant
                                )
                            }
                        }
                    } else {
                        items(voiceLogs, key = { it.id }) { log ->
                            HudGlassCard(accentColor = mayaTheme.secondary) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Mode: ${log.mode}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mayaTheme.primary
                                        )
                                        val timeStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault())
                                            .format(java.util.Date(log.timestampMillis))
                                        Text(
                                            text = timeStr,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mayaTheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = "User: ${log.userCommand}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
                                        color = mayaTheme.onBackground
                                    )
                                    Text(
                                        text = "Maya: ${log.mayaResponse}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = mayaTheme.secondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    if (messagesState is UiState.Loading) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = mayaTheme.primary)
                            }
                        }
                    } else if (showReactedOnly && messages.isEmpty()) {
                        item {
                            HudGlassCard(accentColor = mayaTheme.secondary) {
                                Text(
                                    text = "No reacted messages yet",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = mayaTheme.onBackground
                                )
                                Text(
                                    text = "Long-press any message or tap the smiley reaction icon to expressively react and highlight important replies.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mayaTheme.onSurfaceVariant
                                )
                                AssistChip(
                                    onClick = { showReactedOnly = false },
                                    label = { Text("Show All Messages") }
                                )
                            }
                        }
                    } else if (messages.isEmpty() && streamingReply.isBlank()) {
                        item {
                            HudGlassCard {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = mayaTheme.primary
                                    )
                                    Text(
                                        text = "Ask Maya in Hindi, Hinglish, or English",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = mayaTheme.onBackground
                                    )
                                }
                                Text(
                                    text = "Try coding help, debugging Kotlin/Python, Instagram captions, YouTube song suggestions, or daily planning.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mayaTheme.onSurfaceVariant
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        "Write a Kotlin Flow debounce example",
                                        "Hindi me ek motivational Instagram caption likho",
                                        "Explain REST vs GraphQL simply",
                                        "Suggest 5 upbeat coding songs"
                                    ).forEach { prompt ->
                                        AssistChip(
                                            onClick = { onSendPrompt(prompt) },
                                            label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(messages, key = { it.id.ifBlank { "${it.sender}_${it.content.hashCode()}" } }) { msg ->
                        ChatMessageBubble(
                            message = msg,
                            isReactionBarVisible = activeReactionBarMsgId == msg.id && msg.id.isNotBlank(),
                            onToggleReactionBar = {
                                activeReactionBarMsgId = if (activeReactionBarMsgId == msg.id) null else msg.id
                            },
                            onToggleReaction = { emoji ->
                                if (msg.id.isNotBlank()) {
                                    onToggleReaction(msg.id, emoji)
                                    activeReactionBarMsgId = null
                                }
                            },
                            onOpenMoreEmojis = {
                                activeReactionBarMsgId = null
                                reactionDialogMsgId = msg.id
                            },
                            onCopy = { text ->
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Maya AI", text))
                            },
                            onSpeak = { onSpeakText(msg.content) }
                        )
                    }
                }

                if (streamingReply.isNotBlank() || isGenerating) {
                    item {
                        ChatMessageBubble(
                            message = ChatMessageItem(
                                id = "streaming",
                                sender = ChatSender.MAYA.name,
                                mode = selectedMode.name,
                                content = streamingReply.ifBlank { "Thinking…" }
                            ),
                            onCopy = {},
                            onSpeak = {}
                        )
                    }
                }

                if (aiError != null) {
                    item {
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.28f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = aiError,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.weight(1f)
                                )
                                AssistChip(onClick = onDismissError, label = { Text("Dismiss") })
                            }
                        }
                    }
                }
            }

            // Swipe-Up Voice Command History Handle
            if (!showRoomLogs) {
                val pullProgress = (pullUpOffsetPx / pullUpThresholdPx).coerceIn(0f, 1f)
                Surface(
                    color = mayaTheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            var dragAcc = 0f
                            detectVerticalDragGestures(
                                onDragStart = { dragAcc = 0f },
                                onDragEnd = { dragAcc = 0f },
                                onDragCancel = { dragAcc = 0f },
                                onVerticalDrag = { _, dragAmount ->
                                    dragAcc += dragAmount
                                    if (dragAcc < -36f && !showVoiceHistorySheet) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        showVoiceHistorySheet = true
                                        dragAcc = 0f
                                    }
                                }
                            )
                        }
                        .clickable { showVoiceHistorySheet = true }
                        .testTag("swipe_up_voice_history_handle")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (pullProgress > 0.05f) {
                            LinearProgressIndicator(
                                progress = { pullProgress },
                                color = mayaTheme.primary,
                                trackColor = mayaTheme.primary.copy(alpha = 0.16f),
                                modifier = Modifier
                                    .width(96.dp)
                                    .height(3.dp)
                                    .clip(RoundedCornerShape(50))
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowUp,
                                contentDescription = null,
                                tint = mayaTheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Icon(
                                imageVector = Icons.Default.History,
                                contentDescription = null,
                                tint = mayaTheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Swipe up for recent voice commands (${voiceLogs.size})",
                                style = MaterialTheme.typography.labelSmall,
                                color = mayaTheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Bottom Composer
            Surface(
                color = mayaTheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.18f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        var dragAcc = 0f
                        detectVerticalDragGestures(
                            onDragStart = { dragAcc = 0f },
                            onDragEnd = { dragAcc = 0f },
                            onDragCancel = { dragAcc = 0f },
                            onVerticalDrag = { _, dragAmount ->
                                dragAcc += dragAmount
                                if (dragAcc < -48f && !showVoiceHistorySheet) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showVoiceHistorySheet = true
                                    dragAcc = 0f
                                }
                            }
                        )
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledIconButton(
                        onClick = onToggleVoice,
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = if (isVoiceListening) mayaTheme.secondary else mayaTheme.primary.copy(alpha = 0.18f),
                            contentColor = if (isVoiceListening) androidx.compose.ui.graphics.Color.White else mayaTheme.primary
                        ),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("assistant_mic_button")
                    ) {
                        Icon(
                            imageVector = if (isVoiceListening) Icons.Default.GraphicEq else Icons.Default.Mic,
                            contentDescription = "Voice Input"
                        )
                    }

                    OutlinedTextField(
                        value = input,
                        onValueChange = { input = it },
                        placeholder = {
                            Text(
                                text = if (selectedMode == AssistantMode.CODING) "Ask coding question or paste snippet…"
                                else "Message Maya AI…",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        maxLines = 4,
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = mayaTheme.primary,
                            unfocusedBorderColor = mayaTheme.primary.copy(alpha = 0.3f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("assistant_chat_input")
                    )

                    FilledIconButton(
                        onClick = {
                            if (input.isNotBlank()) {
                                onSendPrompt(input)
                                input = ""
                            }
                        },
                        enabled = input.isNotBlank() && !isGenerating,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("assistant_send_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send Message"
                        )
                    }
                }
            }
        }
    }

    val dialogTargetMsg = reactionDialogMsgId?.let { targetId ->
        allMessages.firstOrNull { it.id == targetId }
    }
    if (dialogTargetMsg != null) {
        EmojiReactionPickerDialog(
            activeReactions = dialogTargetMsg.reactions,
            onToggleEmoji = { emoji -> onToggleReaction(dialogTargetMsg.id, emoji) },
            onDismiss = { reactionDialogMsgId = null }
        )
    }

    if (showVoiceHistorySheet) {
        RecentVoiceCommandsSheet(
            voiceLogs = voiceLogs,
            onReExecuteCommand = { cmd -> onSendPrompt(cmd) },
            onEditCommand = { cmd -> input = cmd },
            onClearHistory = onClearVoiceLogs,
            onDismiss = { showVoiceHistorySheet = false }
        )
    }

    if (showOfflineSheet) {
        com.example.ui.components.OfflineCommandsSheet(
            isOnline = isOnline,
            offlineVoiceMode = offlineVoiceMode,
            onDeviceSpeechSupported = onDeviceSpeechSupported,
            onToggleOfflineVoiceMode = onToggleOfflineVoiceMode,
            onRunOfflineCommand = onSendPrompt,
            onDismiss = { showOfflineSheet = false }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatMessageBubble(
    message: ChatMessageItem,
    isReactionBarVisible: Boolean = false,
    onToggleReactionBar: () -> Unit = {},
    onToggleReaction: (String) -> Unit = {},
    onOpenMoreEmojis: () -> Unit = {},
    onCopy: (String) -> Unit,
    onSpeak: () -> Unit
) {
    val mayaTheme = LocalMayaTheme.current
    val haptic = LocalHapticFeedback.current
    val isUser = ChatSender.fromRaw(message.sender) == ChatSender.USER
    val isPersisted = message.id.isNotBlank() && message.id != "streaming"

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        if (isPersisted) {
            QuickEmojiReactionBar(
                visible = isReactionBarVisible,
                messageId = message.id,
                activeReactions = message.reactions,
                onSelectEmoji = onToggleReaction,
                onOpenMore = onOpenMoreEmojis,
                onDismiss = onToggleReactionBar
            )
        }

        val bubbleShape = RoundedCornerShape(
            topStart = 18.dp,
            topEnd = 18.dp,
            bottomStart = if (isUser) 18.dp else 4.dp,
            bottomEnd = if (isUser) 4.dp else 18.dp
        )

        Surface(
            shape = bubbleShape,
            color = if (isUser) mayaTheme.primary.copy(alpha = 0.20f) else mayaTheme.surfaceElevated.copy(alpha = 0.90f),
            border = BorderStroke(
                1.dp,
                if (isReactionBarVisible) mayaTheme.secondary
                else if (isUser) mayaTheme.primary.copy(alpha = 0.45f)
                else mayaTheme.primary.copy(alpha = 0.16f)
            ),
            modifier = Modifier
                .widthIn(max = 560.dp)
                .clip(bubbleShape)
                .then(
                    if (isPersisted) {
                        Modifier.combinedClickable(
                            onClick = {
                                if (isReactionBarVisible) onToggleReactionBar()
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleReactionBar()
                            }
                        )
                    } else {
                        Modifier
                    }
                )
                .testTag("chat_bubble_${message.id}")
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isUser) "YOU" else "MAYA • ${AssistantMode.fromRaw(message.mode).label.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isUser) mayaTheme.primary else mayaTheme.secondary
                    )
                    if (isPersisted) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onToggleReactionBar,
                                modifier = Modifier
                                    .size(30.dp)
                                    .testTag("react_btn_${message.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AddReaction,
                                    contentDescription = "Add Emoji Reaction",
                                    tint = if (message.reactions.isNotEmpty()) mayaTheme.secondary else mayaTheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            if (!isUser) {
                                IconButton(
                                    onClick = onSpeak,
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.VolumeUp,
                                        contentDescription = "Speak Reply",
                                        tint = mayaTheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onCopy(message.content) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy Message",
                                        tint = mayaTheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Render fenced code blocks cleanly in monospace
                val segments = remember(message.content) { message.content.split("```") }
                segments.forEachIndexed { idx, part ->
                    val trimmed = part.trim()
                    if (trimmed.isNotEmpty()) {
                        if (idx % 2 == 1) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = mayaTheme.background.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.25f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "CODE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mayaTheme.tertiary
                                        )
                                        IconButton(
                                            onClick = { onCopy(trimmed) },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ContentCopy,
                                                contentDescription = "Copy Code",
                                                tint = mayaTheme.primary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = trimmed,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFamily
                                        ),
                                        color = mayaTheme.onBackground
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = trimmed,
                                style = MaterialTheme.typography.bodyLarge,
                                color = mayaTheme.onBackground
                            )
                        }
                    }
                }
            }
        }

        if (isPersisted && message.reactions.isNotEmpty()) {
            MessageReactionsRow(
                messageId = message.id,
                reactions = message.reactions,
                onToggleReaction = onToggleReaction,
                onAddClick = onOpenMoreEmojis
            )
        }
    }
}
