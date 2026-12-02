package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.room.MayaMemoryEntity
import com.example.model.AvatarConfig
import com.example.model.FaceTrackingPose
import com.example.model.StoryGenre
import com.example.model.VoiceLanguage
import com.example.ui.theme.LocalMayaTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiStoryModeTab(
    avatarConfig: AvatarConfig,
    storyGenre: StoryGenre,
    storyText: String,
    isGeneratingStory: Boolean,
    storyError: String?,
    selectedVoiceLanguage: VoiceLanguage,
    isSpeaking: Boolean,
    audioLevel: Float,
    faceTrackingActive: Boolean,
    facePose: FaceTrackingPose,
    onSelectGenre: (StoryGenre) -> Unit,
    onSelectVoiceLanguage: (VoiceLanguage) -> Unit,
    onGenerateStory: (directionPrompt: String, speakAloud: Boolean) -> Unit,
    onSpeakStory: (String) -> Unit,
    onStopSpeaking: () -> Unit,
    onResetStory: () -> Unit
) {
    val mayaTheme = LocalMayaTheme.current
    var directionInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HudGlassCard(accentColor = mayaTheme.primary) {
            Maya3DAvatarViewport(
                config = avatarConfig,
                isSpeaking = isSpeaking,
                audioLevel = audioLevel,
                faceTrackingActive = faceTrackingActive,
                facePose = facePose,
                height = 205.dp
            )

            HudSectionHeader(
                title = "Maya AI Story Mode",
                subtitle = "Interactive Gemini storytelling with 15-language voice & live lip sync",
                icon = Icons.Default.AutoStories
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StoryGenre.entries.forEach { genre ->
                    FilterChip(
                        selected = storyGenre == genre,
                        onClick = { onSelectGenre(genre) },
                        label = { Text(genre.label, style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("story_genre_${genre.name}")
                    )
                }
            }

            VoiceLanguageSelectorBar(
                selectedLanguage = selectedVoiceLanguage,
                onSelectLanguage = onSelectVoiceLanguage,
                compactHeader = true
            )

            OutlinedTextField(
                value = directionInput,
                onValueChange = { directionInput = it },
                label = {
                    Text(
                        if (storyText.isBlank()) "Optional hero, setting, or plot idea"
                        else "What happens next in the story?"
                    )
                },
                placeholder = { Text(storyGenre.starterHook) },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("story_direction_input")
            )

            if (!storyError.isNullOrBlank()) {
                Text(
                    text = storyError,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val dir = directionInput.trim()
                        directionInput = ""
                        onGenerateStory(dir, true)
                    },
                    enabled = !isGeneratingStory,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("generate_story_button")
                ) {
                    if (isGeneratingStory) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(if (storyText.isBlank()) "Start & Speak Story" else "Continue Chapter")
                    }
                }

                if (isSpeaking) {
                    OutlinedButton(onClick = onStopSpeaking) {
                        Icon(Icons.Default.VolumeOff, contentDescription = "Stop Reading Story", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Mute")
                    }
                } else if (storyText.isNotBlank()) {
                    OutlinedButton(onClick = { onSpeakStory(storyText) }) {
                        Icon(Icons.Default.VolumeUp, contentDescription = "Read Story Aloud", modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Read")
                    }
                }
            }

            if (storyText.isNotBlank()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = { onGenerateStory("Add a dramatic unexpected plot twist!", true) },
                        label = { Text("Plot Twist") }
                    )
                    AssistChip(
                        onClick = { onGenerateStory("Add a warm emotional dialogue moment.", true) },
                        label = { Text("Dialogue Moment") }
                    )
                    AssistChip(
                        onClick = { onGenerateStory("Bring this story to a memorable satisfying ending.", true) },
                        label = { Text("Finale") }
                    )
                    AssistChip(
                        onClick = onResetStory,
                        leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { Text("New Story") }
                    )
                }
            }
        }

        if (storyText.isNotBlank()) {
            HudGlassCard(accentColor = mayaTheme.secondary) {
                Text(
                    text = "${storyGenre.label.uppercase()} CHRONICLE",
                    style = MaterialTheme.typography.labelMedium,
                    color = mayaTheme.secondary
                )
                Text(
                    text = storyText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = mayaTheme.onBackground
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryBrainTab(
    memories: List<MayaMemoryEntity>,
    onAddMemory: (category: String, text: String) -> Unit,
    onDeleteMemory: (Long) -> Unit,
    onClearMemories: () -> Unit
) {
    val mayaTheme = LocalMayaTheme.current
    val categories = listOf("Identity", "Preference", "Goal & Project", "Pinned Fact")
    var selectedCategory by remember { mutableStateOf(categories.first()) }
    var memoryInput by remember { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        HudGlassCard(accentColor = mayaTheme.primary) {
            HudSectionHeader(
                title = "Maya Long-Term Memory Brain (${memories.size})",
                subtitle = "Maya automatically remembers facts you share and injects them into replies & stories",
                icon = Icons.Default.Psychology
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            OutlinedTextField(
                value = memoryInput,
                onValueChange = { memoryInput = it },
                label = { Text("Teach Maya something to always remember") },
                placeholder = { Text("e.g. Call me Boss, I prefer concise Hinglish coding tips") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("memory_input_field")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        if (memoryInput.isNotBlank()) {
                            onAddMemory(selectedCategory, memoryInput)
                            memoryInput = ""
                        }
                    },
                    enabled = memoryInput.isNotBlank(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_memory_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save to Memory")
                }

                if (memories.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearMemories,
                        modifier = Modifier.testTag("clear_memories_button")
                    ) {
                        Text("Clear All")
                    }
                }
            }
        }

        if (memories.isEmpty()) {
            HudGlassCard {
                Text(
                    text = "No saved memories yet. Say things like \"My name is...\", \"Remember that I like...\", or add one above.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = mayaTheme.onSurfaceVariant
                )
            }
        } else {
            memories.forEach { mem ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = mayaTheme.surface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, mayaTheme.primary.copy(alpha = 0.24f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = mem.category.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                color = mayaTheme.secondary
                            )
                            Text(
                                text = mem.memoryText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = mayaTheme.onBackground
                            )
                        }
                        IconButton(
                            onClick = { onDeleteMemory(mem.id) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete Memory",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}
