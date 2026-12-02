package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.UserProfile
import com.example.system.GestureScrollDirection
import com.example.ui.components.HudGlassCard
import com.example.ui.components.HudSectionHeader
import com.example.ui.components.MayaScreenBackdrop
import com.example.ui.components.ObserveGestureScroll
import com.example.ui.components.StatusPillBadge
import com.example.ui.theme.LocalMayaTheme
import com.example.ui.theme.MayaThemePreset
import com.example.ui.theme.MayaThemeRegistry
import kotlinx.coroutines.flow.SharedFlow

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemesAndProfileScreen(
    profile: UserProfile?,
    userEmail: String?,
    onSelectTheme: (String) -> Unit,
    onSaveCustomTheme: (String, String, String) -> Unit,
    onSaveProfile: (
        displayName: String,
        roleTitle: String,
        bio: String,
        favouriteSong: String,
        favouriteArtist: String,
        favouriteSongUrl: String,
        instagramUrl: String,
        youtubeUrl: String,
        githubUrl: String,
        linkedinUrl: String,
        twitterUrl: String,
        websiteUrl: String,
        voiceAutoSpeak: Boolean,
        touchlessMode: Boolean
    ) -> Unit,
    onOpenUrl: (String) -> Unit,
    onSignOut: () -> Unit,
    deviceControl: com.example.system.DeviceControlManager? = null,
    onShowBanner: (String) -> Unit = {},
    scrollSignal: SharedFlow<GestureScrollDirection>? = null,
    modifier: Modifier = Modifier
) {
    val mayaTheme = LocalMayaTheme.current
    val listState = rememberLazyListState()
    ObserveGestureScroll(listState = listState, scrollSignal = scrollSignal)

    var localAvatarUri by remember { mutableStateOf<Uri?>(null) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri -> if (uri != null) localAvatarUri = uri }
    )

    var displayName by remember { mutableStateOf(profile?.displayName ?: "Commander") }
    var roleTitle by remember { mutableStateOf(profile?.roleTitle ?: "") }
    var bio by remember { mutableStateOf(profile?.bio ?: "") }
    var favSong by remember { mutableStateOf(profile?.favouriteSong ?: "") }
    var favArtist by remember { mutableStateOf(profile?.favouriteArtist ?: "") }
    var favSongUrl by remember { mutableStateOf(profile?.favouriteSongUrl ?: "") }
    var igUrl by remember { mutableStateOf(profile?.instagramUrl ?: "") }
    var ytUrl by remember { mutableStateOf(profile?.youtubeUrl ?: "") }
    var ghUrl by remember { mutableStateOf(profile?.githubUrl ?: "") }
    var liUrl by remember { mutableStateOf(profile?.linkedinUrl ?: "") }
    var twUrl by remember { mutableStateOf(profile?.twitterUrl ?: "") }
    var webUrl by remember { mutableStateOf(profile?.websiteUrl ?: "") }
    var voiceAutoSpeak by remember { mutableStateOf(profile?.voiceAutoSpeak ?: true) }
    var touchlessMode by remember { mutableStateOf(profile?.touchlessMode ?: false) }

    var customPrimaryHex by remember { mutableStateOf(profile?.customPrimaryHex ?: "#00E5FF") }
    var customSecondaryHex by remember { mutableStateOf(profile?.customSecondaryHex ?: "#7C4DFF") }
    var customBgHex by remember { mutableStateOf(profile?.customBackgroundHex ?: "#060B18") }

    LaunchedEffect(profile) {
        if (profile != null) {
            displayName = profile.displayName
            roleTitle = profile.roleTitle
            bio = profile.bio
            favSong = profile.favouriteSong
            favArtist = profile.favouriteArtist
            favSongUrl = profile.favouriteSongUrl
            igUrl = profile.instagramUrl
            ytUrl = profile.youtubeUrl
            ghUrl = profile.githubUrl
            liUrl = profile.linkedinUrl
            twUrl = profile.twitterUrl
            webUrl = profile.websiteUrl
            voiceAutoSpeak = profile.voiceAutoSpeak
            touchlessMode = profile.touchlessMode
            customPrimaryHex = profile.customPrimaryHex
            customSecondaryHex = profile.customSecondaryHex
            customBgHex = profile.customBackgroundHex
        }
    }

    MayaScreenBackdrop(modifier = modifier) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "THEMES & COMMANDER ID",
                            style = MaterialTheme.typography.labelMedium,
                            color = mayaTheme.primary
                        )
                        Text(
                            text = "16+ HUD Themes & Profile Sync",
                            style = MaterialTheme.typography.headlineSmall,
                            color = mayaTheme.onBackground
                        )
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.sign_out))
                    }
                }
            }

            // 1. 16 Premium Jarvis/Maya Themes
            item {
                HudGlassCard(accentColor = mayaTheme.primary) {
                    HudSectionHeader(
                        title = "16 Premium HUD Themes",
                        subtitle = "Instant visual transformation across the 3D Core & UI",
                        icon = Icons.Default.Palette
                    )

                    val activeId = profile?.selectedThemeId ?: mayaTheme.id
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        maxItemsInEachRow = 2
                    ) {
                        MayaThemeRegistry.presets.forEach { preset ->
                            ThemePresetTile(
                                preset = preset,
                                selected = activeId == preset.id,
                                onClick = { onSelectTheme(preset.id) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_tile_${preset.id}")
                            )
                        }
                    }
                }
            }

            // 2. Custom Theme Studio
            item {
                HudGlassCard(accentColor = mayaTheme.secondary) {
                    HudSectionHeader(
                        title = "Custom Theme Studio",
                        subtitle = "Design your own Primary, Secondary & Backdrop palette",
                        icon = Icons.Default.ColorLens,
                        trailing = {
                            if (profile?.selectedThemeId == MayaThemeRegistry.CUSTOM_THEME_ID) {
                                StatusPillBadge(label = "ACTIVE", active = true)
                            }
                        }
                    )

                    Text(
                        text = "Primary Accent Swatches",
                        style = MaterialTheme.typography.labelMedium,
                        color = mayaTheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Color(0xFF00E5FF),
                            Color(0xFFFF2E4D),
                            Color(0xFFFFB300),
                            Color(0xFF00E676),
                            Color(0xFFFF00A8),
                            Color(0xFFB388FF),
                            Color(0xFF448AFF),
                            Color(0xFFC6FF00)
                        ).forEach { col ->
                            val hex = MayaThemeRegistry.colorToHex(col)
                            ColorSwatchDot(
                                color = col,
                                selected = customPrimaryHex.equals(hex, ignoreCase = true),
                                onClick = { customPrimaryHex = hex }
                            )
                        }
                    }

                    Text(
                        text = "Secondary & Background Swatches",
                        style = MaterialTheme.typography.labelMedium,
                        color = mayaTheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            Color(0xFF060B18),
                            Color(0xFF120709),
                            Color(0xFF030D08),
                            Color(0xFF090614),
                            Color(0xFF14181D),
                            Color(0xFFF2F7FC)
                        ).forEach { bgCol ->
                            val hex = MayaThemeRegistry.colorToHex(bgCol)
                            ColorSwatchDot(
                                color = bgCol,
                                selected = customBgHex.equals(hex, ignoreCase = true),
                                onClick = { customBgHex = hex }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = customPrimaryHex,
                            onValueChange = { customPrimaryHex = it },
                            label = { Text("Primary") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customSecondaryHex,
                            onValueChange = { customSecondaryHex = it },
                            label = { Text("Secondary") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = customBgHex,
                            onValueChange = { customBgHex = it },
                            label = { Text("Backdrop") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = { onSaveCustomTheme(customPrimaryHex, customSecondaryHex, customBgHex) },
                        colors = ButtonDefaults.buttonColors(containerColor = mayaTheme.secondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apply_custom_theme_button")
                    ) {
                        Text("Apply Custom Theme")
                    }
                }
            }

            // 3. Profile, Photo Picker Avatar, Favourite Song & Social Links
            item {
                HudGlassCard {
                    HudSectionHeader(
                        title = "Profile, Song & Social Links",
                        subtitle = userEmail ?: "Synced with Firebase Cloud",
                        icon = Icons.Default.Person
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (localAvatarUri != null) {
                            AsyncImage(
                                model = localAvatarUri,
                                contentDescription = "Profile Avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, mayaTheme.primary, CircleShape)
                            )
                        } else {
                            AsyncImage(
                                model = R.drawable.maya_icon_master,
                                contentDescription = "Maya AI Avatar",
                                placeholder = painterResource(R.drawable.maya_icon_master),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .border(2.dp, mayaTheme.primary, CircleShape)
                            )
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        ) {
                            Icon(Icons.Default.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Choose Photo")
                        }
                    }

                    OutlinedTextField(
                        value = displayName,
                        onValueChange = { displayName = it },
                        label = { Text("Display Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_name_input")
                    )
                    OutlinedTextField(
                        value = roleTitle,
                        onValueChange = { roleTitle = it },
                        label = { Text("Role / Title (e.g. Android Developer)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { bio = it },
                        label = { Text("Bio") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.MusicNote, contentDescription = null, tint = mayaTheme.secondary, modifier = Modifier.size(18.dp))
                        Text("FAVOURITE SONG", style = MaterialTheme.typography.labelMedium, color = mayaTheme.secondary)
                    }
                    OutlinedTextField(
                        value = favSong,
                        onValueChange = { favSong = it },
                        label = { Text("Favourite Song Title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("favourite_song_input")
                    )
                    OutlinedTextField(
                        value = favArtist,
                        onValueChange = { favArtist = it },
                        label = { Text("Artist") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = favSongUrl,
                        onValueChange = { favSongUrl = it },
                        label = { Text("Direct Song URL (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = mayaTheme.primary, modifier = Modifier.size(18.dp))
                        Text("SOCIAL MEDIA LINKS", style = MaterialTheme.typography.labelMedium, color = mayaTheme.primary)
                    }
                    OutlinedTextField(
                        value = igUrl,
                        onValueChange = { igUrl = it },
                        label = { Text("Instagram URL / Handle") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ytUrl,
                        onValueChange = { ytUrl = it },
                        label = { Text("YouTube Channel URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ghUrl,
                        onValueChange = { ghUrl = it },
                        label = { Text("GitHub URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = liUrl,
                        onValueChange = { liUrl = it },
                        label = { Text("LinkedIn URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = twUrl,
                        onValueChange = { twUrl = it },
                        label = { Text("X / Twitter URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = webUrl,
                        onValueChange = { webUrl = it },
                        label = { Text("Personal Website URL") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Voice Auto-Speak", style = MaterialTheme.typography.bodyLarge, color = mayaTheme.onBackground)
                            Text("Maya speaks replies aloud automatically", style = MaterialTheme.typography.bodyMedium, color = mayaTheme.onSurfaceVariant)
                        }
                        Switch(checked = voiceAutoSpeak, onCheckedChange = { voiceAutoSpeak = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Touchless Voice Loop", style = MaterialTheme.typography.bodyLarge, color = mayaTheme.onBackground)
                            Text("Hands-free continuous listening after Maya responds", style = MaterialTheme.typography.bodyMedium, color = mayaTheme.onSurfaceVariant)
                        }
                        Switch(checked = touchlessMode, onCheckedChange = { touchlessMode = it })
                    }

                    Button(
                        onClick = {
                            onSaveProfile(
                                displayName, roleTitle, bio,
                                favSong, favArtist, favSongUrl,
                                igUrl, ytUrl, ghUrl, liUrl, twUrl, webUrl,
                                voiceAutoSpeak, touchlessMode
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_profile_button")
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Profile & Links")
                    }
                }
            }

            // 4. App Share Link & Browser / Home Shortcut Installer
            if (deviceControl != null) {
                item {
                    com.example.ui.components.AppShareShortcutCard(
                        deviceControl = deviceControl,
                        onShowBanner = onShowBanner
                    )
                }
            }

            // 5. Updates & Experience Hub
            item {
                HudGlassCard(accentColor = mayaTheme.tertiary) {
                    HudSectionHeader(
                        title = "Maya Core Updates & Creator",
                        subtitle = "Built by Ravindra Ghost Hacker • v2.4 Neural Core",
                        icon = Icons.Default.SystemUpdate,
                        trailing = {
                            StatusPillBadge(label = "CREATOR EDITION", active = true)
                        }
                    )
                    Text(
                        text = "• Creator: Ravindra Ghost Hacker\n" +
                            "• Multi-Language Coding AI Agent (Kotlin, Compose, Python, JS & more)\n" +
                            "• Touchless Camera Hand-Gesture Scroll, Face Scan Lock & Companion Moods\n" +
                            "• WhatsApp Notification Bridge, Live GPS & IP Telemetry, 16+ Themes",
                        style = MaterialTheme.typography.bodyMedium,
                        color = mayaTheme.onSurfaceVariant
                    )
                    if (webUrl.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onOpenUrl(webUrl) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Portfolio / Creator Page")
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ThemePresetTile(
    preset: MayaThemePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        color = preset.surface,
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) preset.primary else preset.primary.copy(alpha = 0.25f)
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(preset.primary),
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Selected",
                        tint = if (preset.isLight) Color.White else Color(0xFF040A14),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = preset.name,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = preset.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = preset.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = preset.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ColorSwatchDot(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) Color.White else Color.Gray.copy(alpha = 0.5f),
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    )
}
