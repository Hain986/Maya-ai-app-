package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import android.graphics.Bitmap
import com.example.data.room.MayaMemoryEntity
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
import com.example.model.ResumeTemplateStyle
import com.example.model.RoomEnvironment
import com.example.model.SavedResume
import com.example.model.StoryGenre
import com.example.model.StudioSectionTab
import com.example.model.VoiceChangerPreset
import com.example.model.VoiceLanguage
import com.example.system.GestureScrollDirection
import com.example.ui.components.AiStoryModeTab
import com.example.ui.components.Avatar3DCreatorTab
import com.example.ui.components.HudGlassCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.MayaScreenBackdrop
import com.example.ui.components.MemoryBrainTab
import com.example.ui.components.ObserveGestureScroll
import com.example.ui.theme.LocalMayaTheme
import com.example.viewmodel.UiState
import kotlinx.coroutines.flow.SharedFlow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StudioScreen(
    selectedSection: StudioSectionTab,
    onSelectSection: (StudioSectionTab) -> Unit,
    avatarConfig: AvatarConfig,
    savedAvatars: List<SavedAvatarEntity>,
    memories: List<MayaMemoryEntity>,
    isSpeaking: Boolean,
    isListening: Boolean,
    audioLevel: Float,
    faceTrackingActive: Boolean,
    facePose: FaceTrackingPose,
    autoRotate360: Boolean,
    realtimeVoiceChatEnabled: Boolean,
    isGeneratingAvatarFromPhoto: Boolean,
    onUpdateAvatarName: (String) -> Unit,
    onUpdateAvatarArchetype: (AvatarArchetype) -> Unit,
    onUpdateAvatarHair: (AvatarHairStyle) -> Unit,
    onUpdateAvatarOutfit: (AvatarOutfitStyle) -> Unit,
    onUpdateAvatarAccessory: (AvatarAccessory) -> Unit,
    onUpdateAvatarAnimation: (AvatarAnimation) -> Unit,
    onUpdateAvatarExpression: (AvatarExpression) -> Unit,
    onUpdateAvatarRoom: (RoomEnvironment) -> Unit,
    onUpdateAvatarPalette: (String, String, String, String, String) -> Unit,
    onSelectVoiceChanger: (VoiceChangerPreset) -> Unit,
    onToggleFaceTracking: () -> Unit,
    onToggleAutoRotate360: () -> Unit,
    onSelectModelPreset: (Maya3DModelPreset) -> Unit,
    onToggleVoiceChat: () -> Unit,
    onStartVideoCall: () -> Unit,
    onActivateDance: () -> Unit,
    onCreateNow: () -> Unit,
    onGenerateAvatarFromPhoto: (Bitmap) -> Unit,
    onSpeakText: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onSaveAvatar: () -> Unit,
    onLoadAvatar: (SavedAvatarEntity) -> Unit,
    onDeleteAvatar: (String) -> Unit,
    onShareAvatar: () -> Unit,
    storyGenre: StoryGenre,
    storyText: String,
    isGeneratingStory: Boolean,
    storyError: String?,
    selectedVoiceLanguage: VoiceLanguage,
    onSelectVoiceLanguage: (VoiceLanguage) -> Unit,
    onSelectStoryGenre: (StoryGenre) -> Unit,
    onGenerateStory: (String, Boolean) -> Unit,
    onResetStory: () -> Unit,
    onAddMemory: (String, String) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onClearMemories: () -> Unit,
    resumesState: UiState<List<SavedResume>>,
    resumeDraft: SavedResume?,
    isGeneratingResume: Boolean,
    resumeError: String?,
    onGenerateResume: (String, ResumeTemplateStyle) -> Unit,
    onUpdateDraft: (SavedResume?) -> Unit,
    onSaveResume: (SavedResume) -> Unit,
    onDeleteResume: (String) -> Unit,
    onShareResumeText: (String, String) -> Unit,
    onAskMayaCreator: (String) -> Unit,
    scrollSignal: SharedFlow<GestureScrollDirection>? = null,
    modifier: Modifier = Modifier
) {
    val mayaTheme = LocalMayaTheme.current
    val listState = rememberLazyListState()
    var promptDetails by remember { mutableStateOf("") }
    var selectedStyle by remember { mutableStateOf(ResumeTemplateStyle.MODERN_TECH) }

    ObserveGestureScroll(listState = listState, scrollSignal = scrollSignal)

    // Editable fields synced with draft
    var editName by remember { mutableStateOf("") }
    var editHeadline by remember { mutableStateOf("") }
    var editSummary by remember { mutableStateOf("") }
    var editSkillsText by remember { mutableStateOf("") }
    var editExperience by remember { mutableStateOf("") }
    var editEducation by remember { mutableStateOf("") }
    var editContact by remember { mutableStateOf("") }

    LaunchedEffect(resumeDraft) {
        if (resumeDraft != null) {
            editName = resumeDraft.fullName
            editHeadline = resumeDraft.headline
            editSummary = resumeDraft.summary
            editSkillsText = resumeDraft.skills.joinToString(", ")
            editExperience = resumeDraft.experience
            editEducation = resumeDraft.education
            editContact = resumeDraft.contactInfo
            selectedStyle = ResumeTemplateStyle.fromRaw(resumeDraft.templateStyle)
        }
    }

    val savedList = (resumesState as? UiState.Success)?.data.orEmpty()

    MayaScreenBackdrop(modifier = modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "MAYA 3D MODEL & AI STUDIO",
                        style = MaterialTheme.typography.labelMedium,
                        color = mayaTheme.primary
                    )
                    Text(
                        text = when (selectedSection) {
                            StudioSectionTab.AVATAR_CREATOR -> "3D Avatar, Room & Voice Engine"
                            StudioSectionTab.STORY_MODE -> "Interactive AI Storyteller"
                            StudioSectionTab.MEMORY_BRAIN -> "Long-Term Memory Database"
                            StudioSectionTab.RESUME_STUDIO -> "AI Resume & Social Studio"
                        },
                        style = MaterialTheme.typography.headlineSmall,
                        color = mayaTheme.onBackground
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudioSectionTab.entries.forEach { tab ->
                            FilterChip(
                                selected = selectedSection == tab,
                                onClick = { onSelectSection(tab) },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.testTag("studio_tab_${tab.name}")
                            )
                        }
                    }
                }
            }

            if (selectedSection == StudioSectionTab.AVATAR_CREATOR) {
                item {
                    Avatar3DCreatorTab(
                        config = avatarConfig,
                        savedAvatars = savedAvatars,
                        isSpeaking = isSpeaking,
                        isListening = isListening,
                        audioLevel = audioLevel,
                        faceTrackingActive = faceTrackingActive,
                        facePose = facePose,
                        autoRotate360 = autoRotate360,
                        realtimeVoiceChatEnabled = realtimeVoiceChatEnabled,
                        isGeneratingFromPhoto = isGeneratingAvatarFromPhoto,
                        onUpdateName = onUpdateAvatarName,
                        onUpdateArchetype = onUpdateAvatarArchetype,
                        onUpdateHair = onUpdateAvatarHair,
                        onUpdateOutfit = onUpdateAvatarOutfit,
                        onUpdateAccessory = onUpdateAvatarAccessory,
                        onUpdateAnimation = onUpdateAvatarAnimation,
                        onUpdateExpression = onUpdateAvatarExpression,
                        onUpdateRoom = onUpdateAvatarRoom,
                        onUpdatePalette = onUpdateAvatarPalette,
                        onSelectVoiceChanger = onSelectVoiceChanger,
                        onToggleFaceTracking = onToggleFaceTracking,
                        onToggleAutoRotate360 = onToggleAutoRotate360,
                        onSelectModelPreset = onSelectModelPreset,
                        onToggleVoiceChat = onToggleVoiceChat,
                        onStartVideoCall = onStartVideoCall,
                        onActivateDance = onActivateDance,
                        onCreateNow = onCreateNow,
                        onGenerateFromPhoto = onGenerateAvatarFromPhoto,
                        onTestLipSyncVoice = onSpeakText,
                        onSaveAvatar = onSaveAvatar,
                        onLoadAvatar = onLoadAvatar,
                        onDeleteAvatar = onDeleteAvatar,
                        onShareAvatar = onShareAvatar
                    )
                }
            } else if (selectedSection == StudioSectionTab.STORY_MODE) {
                item {
                    AiStoryModeTab(
                        avatarConfig = avatarConfig,
                        storyGenre = storyGenre,
                        storyText = storyText,
                        isGeneratingStory = isGeneratingStory,
                        storyError = storyError,
                        selectedVoiceLanguage = selectedVoiceLanguage,
                        isSpeaking = isSpeaking,
                        audioLevel = audioLevel,
                        faceTrackingActive = faceTrackingActive,
                        facePose = facePose,
                        onSelectGenre = onSelectStoryGenre,
                        onSelectVoiceLanguage = onSelectVoiceLanguage,
                        onGenerateStory = onGenerateStory,
                        onSpeakStory = onSpeakText,
                        onStopSpeaking = onStopSpeaking,
                        onResetStory = onResetStory
                    )
                }
            } else if (selectedSection == StudioSectionTab.MEMORY_BRAIN) {
                item {
                    MemoryBrainTab(
                        memories = memories,
                        onAddMemory = onAddMemory,
                        onDeleteMemory = onDeleteMemory,
                        onClearMemories = onClearMemories
                    )
                }
            } else {

            // 1. AI Resume & Biodata Generator
            item {
                HudGlassCard(accentColor = mayaTheme.primary) {
                    HudSectionHeader(
                        title = "Biodata & Resume Builder",
                        subtitle = "Generate structured Resumes or Biodata with Gemini AI",
                        icon = Icons.Default.Description
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ResumeTemplateStyle.entries.forEach { style ->
                            val label = when (style) {
                                ResumeTemplateStyle.MODERN_TECH -> "Modern Tech"
                                ResumeTemplateStyle.EXECUTIVE -> "Executive"
                                ResumeTemplateStyle.BIODATA -> "Biodata"
                            }
                            FilterChip(
                                selected = selectedStyle == style,
                                onClick = { selectedStyle = style },
                                label = { Text(label) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = promptDetails,
                        onValueChange = { promptDetails = it },
                        label = { Text("Describe your background, skills & education") },
                        placeholder = { Text("e.g. Android Developer with 2 years Kotlin & Compose experience, B.Tech CSE, seeking product role…") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("resume_prompt_input")
                    )

                    if (resumeError != null) {
                        Text(
                            text = resumeError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onGenerateResume(promptDetails, selectedStyle) },
                            enabled = !isGeneratingResume,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("generate_resume_button")
                        ) {
                            if (isGeneratingResume) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Generate with Maya")
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                onUpdateDraft(
                                    SavedResume(
                                        templateStyle = selectedStyle.name
                                    )
                                )
                            }
                        ) {
                            Text("Blank")
                        }
                    }
                }
            }

            // 2. Active Resume Editor & Export
            if (resumeDraft != null) {
                item {
                    HudGlassCard(accentColor = mayaTheme.secondary) {
                        HudSectionHeader(
                            title = if (resumeDraft.id.isBlank()) "New Resume Draft" else "Editing Resume",
                            subtitle = "Edit details, save to cloud, or export",
                            icon = Icons.Default.Edit
                        )

                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text("Full Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editHeadline,
                            onValueChange = { editHeadline = it },
                            label = { Text("Headline / Objective Title") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editSummary,
                            onValueChange = { editSummary = it },
                            label = { Text("Summary") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editSkillsText,
                            onValueChange = { editSkillsText = it },
                            label = { Text("Skills (comma-separated)") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editExperience,
                            onValueChange = { editExperience = it },
                            label = { Text("Experience & Projects") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editEducation,
                            onValueChange = { editEducation = it },
                            label = { Text("Education") },
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = editContact,
                            onValueChange = { editContact = it },
                            label = { Text("Contact & Social Links") },
                            modifier = Modifier.fillMaxWidth()
                        )

                        val builtResume = resumeDraft.copy(
                            fullName = editName,
                            headline = editHeadline,
                            summary = editSummary,
                            skills = editSkillsText.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                            experience = editExperience,
                            education = editEducation,
                            contactInfo = editContact,
                            templateStyle = selectedStyle.name
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onSaveResume(builtResume) },
                                enabled = editName.isNotBlank(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("save_resume_button")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Cloud")
                            }
                            OutlinedButton(
                                onClick = {
                                    onShareResumeText(
                                        "${builtResume.fullName} - Resume",
                                        formatResumeForExport(builtResume)
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Export")
                            }
                        }
                        OutlinedButton(
                            onClick = { onUpdateDraft(null) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Close Editor")
                        }
                    }
                }
            }

            // 3. Saved Resumes from Firestore
            if (savedList.isNotEmpty()) {
                item {
                    Text(
                        text = "SAVED BIODATA & RESUMES (${savedList.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = mayaTheme.primary
                    )
                }

                items(savedList, key = { it.id }) { item ->
                    HudGlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.fullName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = mayaTheme.onBackground
                                )
                                Text(
                                    text = item.headline.ifBlank { item.templateStyle },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = mayaTheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(onClick = { onUpdateDraft(item) }) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Resume", tint = mayaTheme.primary)
                                }
                                IconButton(onClick = {
                                    onShareResumeText("${item.fullName} - Resume", formatResumeForExport(item))
                                }) {
                                    Icon(Icons.Default.Share, contentDescription = "Share Resume", tint = mayaTheme.secondary)
                                }
                                IconButton(onClick = { onDeleteResume(item.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete Resume", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                        if (item.skills.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                item.skills.take(6).forEach { skill ->
                                    Surface(
                                        shape = MaterialTheme.shapes.small,
                                        color = mayaTheme.primary.copy(alpha = 0.14f),
                                        border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.28f))
                                    ) {
                                        Text(
                                            text = skill,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = mayaTheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

                // 4. Instagram & YouTube Creator Prompts
                item {
                    HudGlassCard(accentColor = mayaTheme.tertiary) {
                        HudSectionHeader(
                            title = "Instagram & YouTube Creator AI",
                            subtitle = "Launch Maya AI directly in Social & Video Creator mode",
                            icon = Icons.Default.VideoLibrary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "Write 5 viral Instagram reel hooks & captions",
                                "Generate a clean Instagram bio for tech creator",
                                "Suggest trending hashtags for coding reels",
                                "Recommend 5 energetic YouTube study playlists",
                                "Write a YouTube video script intro in Hinglish"
                            ).forEach { prompt ->
                                AssistChip(
                                    onClick = { onAskMayaCreator(prompt) },
                                    label = { Text(prompt, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

private fun formatResumeForExport(r: SavedResume): String = buildString {
    appendLine(r.fullName.uppercase())
    if (r.headline.isNotBlank()) appendLine(r.headline)
    if (r.contactInfo.isNotBlank()) appendLine(r.contactInfo)
    appendLine()
    if (r.summary.isNotBlank()) {
        appendLine("SUMMARY")
        appendLine(r.summary)
        appendLine()
    }
    if (r.skills.isNotEmpty()) {
        appendLine("SKILLS")
        appendLine(r.skills.joinToString(" • "))
        appendLine()
    }
    if (r.experience.isNotBlank()) {
        appendLine("EXPERIENCE & PROJECTS")
        appendLine(r.experience)
        appendLine()
    }
    if (r.education.isNotBlank()) {
        appendLine("EDUCATION")
        appendLine(r.education)
    }
}
