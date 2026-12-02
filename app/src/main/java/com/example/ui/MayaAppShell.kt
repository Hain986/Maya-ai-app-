package com.example.ui

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.SettingsInputAntenna
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.auth.signOut
import com.example.data.MayaAiRepository
import com.example.data.MayaFirestoreRepository
import com.example.model.AssistantMode
import com.example.model.ChatSender
import com.example.model.StudioSectionTab
import com.example.model.VoiceChangerPreset
import com.example.service.MayaScreenShareService
import com.example.system.CameraGestureScrollListener
import com.example.system.DeviceControlManager
import com.example.system.FaceTrackingAnalyzer
import com.example.ui.components.FaceScanLockOverlay
import com.example.ui.screens.AssistantScreen
import com.example.ui.screens.CoreHudScreen
import com.example.ui.screens.StudioScreen
import com.example.ui.screens.SystemsHubScreen
import com.example.ui.screens.ThemesAndProfileScreen
import com.example.ui.theme.LocalMayaTheme
import com.example.ui.theme.MayaAiTheme
import com.example.viewmodel.MayaActionEvent
import com.example.viewmodel.MayaViewModel
import com.example.viewmodel.UiState

private enum class MayaNavTab(
    val route: String,
    val labelRes: Int,
    val icon: ImageVector
) {
    CORE("core", R.string.nav_core, Icons.Default.Hub),
    ASSISTANT("assistant", R.string.nav_assistant, Icons.Default.AutoAwesome),
    SYSTEMS("systems", R.string.nav_systems, Icons.Default.SettingsInputAntenna),
    STUDIO("studio", R.string.nav_studio, Icons.Default.Description),
    PROFILE("profile", R.string.nav_profile, Icons.Default.Palette)
}

@Composable
fun MayaAppShell(
    userId: String,
    userEmail: String?,
    initialDisplayName: String,
    deviceControl: DeviceControlManager,
    onSpeakText: (String, com.example.model.VoiceLanguage, com.example.model.VoiceToneMode, VoiceChangerPreset) -> Unit,
    onStopSpeaking: () -> Unit,
    onToggleVoiceInput: (MayaViewModel) -> Unit,
    onLaunchScreenShareConsent: () -> Unit,
    onRequestLocationPermission: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onRequestCameraPermission: () -> Unit,
    onRequestNotifPermission: () -> Unit,
    activeViewModelCallback: (MayaViewModel) -> Unit,
    onSignOut: () -> Unit = {}
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    val viewModel: MayaViewModel = viewModel(
        key = "maya_vm_$userId",
        factory = remember(userId) {
            object : androidx.lifecycle.ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                    return MayaViewModel(
                        firestoreRepo = MayaFirestoreRepository(appContext),
                        aiRepo = MayaAiRepository(),
                        deviceControl = deviceControl,
                        currentUserId = userId,
                        initialDisplayName = initialDisplayName,
                        appContext = appContext
                    ) as T
                }
            }
        }
    )

    LaunchedEffect(viewModel) {
        activeViewModelCallback(viewModel)
    }

    val activeTheme by viewModel.activeTheme.collectAsStateWithLifecycle()
    val profile by viewModel.activeProfile.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val resumesState by viewModel.resumesState.collectAsStateWithLifecycle()
    val whatsappMessages by viewModel.whatsappMessages.collectAsStateWithLifecycle()
    val whatsappConnected by viewModel.whatsappServiceConnected.collectAsStateWithLifecycle()
    val screenShare by viewModel.screenShareState.collectAsStateWithLifecycle()
    val network by viewModel.networkTelemetry.collectAsStateWithLifecycle()
    val location by viewModel.liveLocation.collectAsStateWithLifecycle()
    val permissions by viewModel.permissionStatus.collectAsStateWithLifecycle()
    val isCorePulseActive by viewModel.isCorePulseActive.collectAsStateWithLifecycle()
    val isVoiceListening by viewModel.isVoiceListening.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val isGenerating by viewModel.isGenerating.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()
    val selectedMode by viewModel.selectedMode.collectAsStateWithLifecycle()
    val quickRepliesMap by viewModel.quickRepliesMap.collectAsStateWithLifecycle()
    val isGeneratingResume by viewModel.isGeneratingResume.collectAsStateWithLifecycle()
    val resumeDraft by viewModel.resumeDraft.collectAsStateWithLifecycle()
    val resumeError by viewModel.resumeError.collectAsStateWithLifecycle()
    val isFaceUnlocked by viewModel.isFaceUnlocked.collectAsStateWithLifecycle()
    val faceLockError by viewModel.faceLockError.collectAsStateWithLifecycle()
    val cameraGestureActive by viewModel.cameraGestureActive.collectAsStateWithLifecycle()
    val batteryTelemetry by viewModel.batteryTelemetry.collectAsStateWithLifecycle()
    val lowBatteryAlert by viewModel.lowBatteryAlert.collectAsStateWithLifecycle()
    val audioLevel by viewModel.audioLevel.collectAsStateWithLifecycle()
    val resolvedVoiceTone by viewModel.resolvedVoiceTone.collectAsStateWithLifecycle()
    val selectedVoiceLanguage by viewModel.selectedVoiceLanguage.collectAsStateWithLifecycle()
    val voiceLogs by viewModel.voiceLogsState.collectAsStateWithLifecycle()
    val offlineVoiceMode by viewModel.offlineVoiceMode.collectAsStateWithLifecycle()
    val lastOfflineMatch by viewModel.lastOfflineMatch.collectAsStateWithLifecycle()
    val avatarConfig by viewModel.avatarConfig.collectAsStateWithLifecycle()
    val detectedUserMood by viewModel.detectedUserMood.collectAsStateWithLifecycle()
    val realtimeVoiceChatEnabled by viewModel.realtimeVoiceChatEnabled.collectAsStateWithLifecycle()
    val faceTrackingActive by viewModel.faceTrackingActive.collectAsStateWithLifecycle()
    val faceTrackingPose by viewModel.faceTrackingPose.collectAsStateWithLifecycle()
    val autoRotate360 by viewModel.autoRotate360.collectAsStateWithLifecycle()
    val show3DAvatarOnHud by viewModel.show3DAvatarOnHud.collectAsStateWithLifecycle()
    val isGeneratingAvatarFromPhoto by viewModel.isGeneratingAvatarFromPhoto.collectAsStateWithLifecycle()
    val memoriesState by viewModel.memoriesState.collectAsStateWithLifecycle()
    val savedAvatarsState by viewModel.savedAvatarsState.collectAsStateWithLifecycle()
    val storyGenre by viewModel.storyGenre.collectAsStateWithLifecycle()
    val storyText by viewModel.storyText.collectAsStateWithLifecycle()
    val isGeneratingStory by viewModel.isGeneratingStory.collectAsStateWithLifecycle()
    val storyError by viewModel.storyError.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var currentRoute by rememberSaveable { mutableStateOf(MayaNavTab.CORE.route) }
    var selectedStudioTab by rememberSaveable { mutableStateOf(StudioSectionTab.AVATAR_CREATOR) }

    LaunchedEffect(viewModel) {
        viewModel.actionEvents.collect { event ->
            when (event) {
                is MayaActionEvent.SpeakText -> onSpeakText(event.text, event.language, event.tone, event.voiceChanger)
                MayaActionEvent.RequestScreenShare -> onLaunchScreenShareConsent()
                MayaActionEvent.StopScreenShare -> {
                    val stopIntent = Intent(context, MayaScreenShareService::class.java).apply {
                        action = MayaScreenShareService.ACTION_STOP
                    }
                    context.startService(stopIntent)
                }
                MayaActionEvent.StopSpeaking -> onStopSpeaking()
                is MayaActionEvent.RequestPermissions -> Unit
                is MayaActionEvent.ShowBanner -> snackbarHostState.showSnackbar(event.message)
            }
        }
    }

    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    DisposableEffect(cameraGestureActive, permissions.cameraGranted, lifecycleOwner) {
        var listener: CameraGestureScrollListener? = null
        if (cameraGestureActive && permissions.cameraGranted) {
            listener = CameraGestureScrollListener(
                context = appContext,
                onGestureDetected = { dir ->
                    mainExecutor.execute { viewModel.emitGestureScroll(dir) }
                },
                onError = { msg ->
                    mainExecutor.execute {
                        viewModel.setCameraGestureActive(false)
                        viewModel.emitBanner(msg)
                    }
                }
            )
            listener.start(lifecycleOwner)
        }
        onDispose {
            listener?.release()
        }
    }

    DisposableEffect(faceTrackingActive, permissions.cameraGranted, lifecycleOwner) {
        var tracker: FaceTrackingAnalyzer? = null
        if (faceTrackingActive && permissions.cameraGranted) {
            tracker = FaceTrackingAnalyzer(
                context = appContext,
                onPoseUpdated = { pose ->
                    mainExecutor.execute { viewModel.updateFaceTrackingPose(pose) }
                },
                onError = { msg ->
                    mainExecutor.execute {
                        viewModel.setFaceTrackingActive(false)
                        viewModel.emitBanner(msg)
                    }
                }
            )
            tracker.start(lifecycleOwner)
        }
        onDispose {
            tracker?.release()
        }
    }

    val toggleCameraGesture: () -> Unit = {
        if (!permissions.cameraGranted) {
            onRequestCameraPermission()
            viewModel.emitBanner("Grant Camera permission to enable hand-gesture scrolling.")
        } else {
            val next = !cameraGestureActive
            viewModel.setCameraGestureActive(next)
            viewModel.emitBanner(
                if (next) "Camera hand-gesture scroll listener active."
                else "Camera hand-gesture scroll listener paused."
            )
        }
    }

    val toggleFaceTracking: () -> Unit = {
        if (!permissions.cameraGranted) {
            onRequestCameraPermission()
            viewModel.emitBanner("Grant Camera permission to enable 3D Avatar Face Tracking.")
        } else {
            val next = !faceTrackingActive
            viewModel.setFaceTrackingActive(next)
            viewModel.emitBanner(
                if (next) "3D Face Tracking active — move your head in front camera to mirror."
                else "3D Face Tracking paused."
            )
        }
    }

    val cycleVoiceChanger: () -> Unit = {
        val presets = VoiceChangerPreset.entries
        val nextIndex = (presets.indexOf(avatarConfig.voiceChanger) + 1) % presets.size
        viewModel.updateVoiceChanger(presets[nextIndex])
    }

    val lastMayaReply = remember(messagesState) {
        (messagesState as? UiState.Success)?.data
            ?.lastOrNull { ChatSender.fromRaw(it.sender) == ChatSender.MAYA }
            ?.content
    }

    if (currentRoute != MayaNavTab.CORE.route) {
        BackHandler {
            currentRoute = MayaNavTab.CORE.route
        }
    }

    MayaAiTheme(preset = activeTheme) {
        val mayaTheme = LocalMayaTheme.current
        if (profile?.faceLockEnabled == true && !isFaceUnlocked) {
            FaceScanLockOverlay(
                errorMessage = faceLockError,
                onScanFaceClick = { viewModel.unlockWithFaceScan(context) }
            )
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp
                Scaffold(
                    containerColor = mayaTheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = mayaTheme.surface.copy(alpha = 0.96f),
                                contentColor = mayaTheme.primary
                            ) {
                                MayaNavTab.entries.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentRoute = tab.route },
                                        icon = {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = mayaTheme.primary,
                                            selectedTextColor = mayaTheme.primary,
                                            indicatorColor = mayaTheme.primary.copy(alpha = 0.16f),
                                            unselectedIconColor = mayaTheme.onSurfaceVariant,
                                            unselectedTextColor = mayaTheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = mayaTheme.surface.copy(alpha = 0.96f),
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                MayaNavTab.entries.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentRoute = tab.route },
                                        icon = {
                                            Icon(
                                                imageVector = tab.icon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = mayaTheme.primary,
                                            selectedTextColor = mayaTheme.primary,
                                            indicatorColor = mayaTheme.primary.copy(alpha = 0.16f),
                                            unselectedIconColor = mayaTheme.onSurfaceVariant,
                                            unselectedTextColor = mayaTheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("rail_${tab.route}")
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                            when (currentRoute) {
                                MayaNavTab.CORE.route -> CoreHudScreen(
                                    profile = profile,
                                    network = network,
                                    location = location,
                                    permissions = permissions,
                                    whatsappMessages = whatsappMessages,
                                    isCorePulseActive = isCorePulseActive,
                                    isVoiceListening = isVoiceListening,
                                    isSpeaking = isSpeaking,
                                    isGenerating = isGenerating,
                                    streamingReply = streamingReply,
                                    lastMayaReply = lastMayaReply,
                                    onToggleVoiceInput = { onToggleVoiceInput(viewModel) },
                                    onStopSpeaking = onStopSpeaking,
                                    onSendCommand = { viewModel.sendPromptOrVoiceCommand(it) },
                                    onPlayFavouriteSong = {
                                        val song = profile?.favouriteSong.orEmpty()
                                        if (song.isNotBlank()) {
                                            deviceControl.playFavouriteSong(
                                                song,
                                                profile?.favouriteArtist.orEmpty(),
                                                profile?.favouriteSongUrl.orEmpty()
                                            )
                                        }
                                    },
                                    onToggleTorch = { viewModel.toggleTorch() },
                                    onOpenYouTube = { deviceControl.openYouTubeQuery(it) },
                                    onOpenInstagram = { deviceControl.openInstagram(profile?.instagramUrl.orEmpty()) },
                                    onRequestScreenShare = onLaunchScreenShareConsent,
                                    onOpenUrl = { deviceControl.launchUrl(it) },
                                    onNavigateTab = { target ->
                                        if (target == MayaNavTab.STUDIO.route) {
                                            selectedStudioTab = StudioSectionTab.AVATAR_CREATOR
                                        }
                                        currentRoute = target
                                    },
                                    onSelectEmotionMode = { viewModel.setEmotionMode(it) },
                                    onToggleAppAccess = { viewModel.setAppAccessEnabled(it) },
                                    onToggleFaceLock = { viewModel.setFaceLockEnabled(it) },
                                    onScrollUp = {
                                        if (!viewModel.scrollScreenUp()) {
                                            viewModel.emitBanner("Enable Accessibility Scroll or Camera Gesture for system-wide scrolling.")
                                        }
                                    },
                                    onScrollDown = {
                                        if (!viewModel.scrollScreenDown()) {
                                            viewModel.emitBanner("Enable Accessibility Scroll or Camera Gesture for system-wide scrolling.")
                                        }
                                    },
                                    onRequestOrRefreshLocation = {
                                        if (permissions.locationGranted) {
                                            viewModel.refreshLiveLocation()
                                        } else {
                                            onRequestLocationPermission()
                                        }
                                    },
                                    cameraGestureActive = cameraGestureActive,
                                    onToggleCameraGesture = toggleCameraGesture,
                                    battery = batteryTelemetry,
                                    lowBatteryAlert = lowBatteryAlert,
                                    onApplyPowerSaver = { viewModel.applyMayaPowerSaver() },
                                    onDismissLowBatteryAlert = { viewModel.dismissLowBatteryAlert() },
                                    onOpenBatterySaverSettings = { deviceControl.openBatterySaverSettings() },
                                    audioLevel = audioLevel,
                                    resolvedVoiceTone = resolvedVoiceTone,
                                    onSelectVoiceTone = { viewModel.setVoiceTone(it) },
                                    selectedVoiceLanguage = selectedVoiceLanguage,
                                    onSelectVoiceLanguage = { viewModel.setVoiceLanguage(it) },
                                    onShareAppLink = {
                                        if (!deviceControl.shareAppLink()) {
                                            viewModel.emitBanner("Unable to open share sheet.")
                                        }
                                    },
                                    onInstallShortcut = {
                                        deviceControl.pinAppHomeShortcut()
                                            .onSuccess { viewModel.emitBanner(it) }
                                            .onFailure { viewModel.emitBanner(it.localizedMessage ?: "Shortcut not supported.") }
                                    },
                                    offlineVoiceMode = offlineVoiceMode,
                                    onDeviceSpeechSupported = viewModel.onDeviceSpeechSupported,
                                    lastOfflineMatch = lastOfflineMatch,
                                    onToggleOfflineVoiceMode = { viewModel.setOfflineVoiceMode(it) },
                                    avatarConfig = avatarConfig,
                                    show3DAvatarOnHud = show3DAvatarOnHud,
                                    onToggleShow3DAvatarOnHud = { viewModel.setShow3DAvatarOnHud(it) },
                                    detectedUserMood = detectedUserMood,
                                    realtimeVoiceChatEnabled = realtimeVoiceChatEnabled,
                                    onToggleRealtimeVoiceChat = { viewModel.setRealtimeVoiceChatEnabled(it) },
                                    faceTrackingActive = faceTrackingActive,
                                    facePose = faceTrackingPose,
                                    onToggleFaceTracking = toggleFaceTracking,
                                    autoRotate360 = autoRotate360,
                                    onToggleAutoRotate360 = { viewModel.toggleAutoRotate360() },
                                    onActivateDance = { viewModel.activateDanceMode() },
                                    onCycleVoiceChanger = cycleVoiceChanger,
                                    scrollSignal = viewModel.gestureScrollEvents
                                )

                                MayaNavTab.ASSISTANT.route -> AssistantScreen(
                                    messagesState = messagesState,
                                    selectedMode = selectedMode,
                                    streamingReply = streamingReply,
                                    isGenerating = isGenerating,
                                    aiError = aiError,
                                    isVoiceListening = isVoiceListening,
                                    isSpeaking = isSpeaking,
                                    autoSpeakEnabled = profile?.voiceAutoSpeak ?: true,
                                    onSelectMode = { viewModel.setAssistantMode(it) },
                                    onSendPrompt = { viewModel.sendPromptOrVoiceCommand(it) },
                                    onToggleVoice = { onToggleVoiceInput(viewModel) },
                                    onSpeakText = { text -> viewModel.speakReply(text) },
                                    onStopSpeaking = onStopSpeaking,
                                    onToggleAutoSpeak = { enabled ->
                                        viewModel.updateVoiceToggles(enabled, profile?.touchlessMode ?: false)
                                    },
                                    onClearChat = { viewModel.clearChatHistory() },
                                    onDismissError = { viewModel.clearAiError() },
                                    voiceLogs = voiceLogs,
                                    onClearVoiceLogs = { viewModel.clearVoiceLogs() },
                                    selectedVoiceLanguage = selectedVoiceLanguage,
                                    onSelectVoiceLanguage = { viewModel.setVoiceLanguage(it) },
                                    onToggleReaction = { msgId, emoji -> viewModel.toggleMessageReaction(msgId, emoji) },
                                    isOnline = network.isConnected,
                                    offlineVoiceMode = offlineVoiceMode,
                                    onDeviceSpeechSupported = viewModel.onDeviceSpeechSupported,
                                    onToggleOfflineVoiceMode = { viewModel.setOfflineVoiceMode(it) },
                                    detectedUserMood = detectedUserMood,
                                    memoryCount = memoriesState.size,
                                    onOpenMemoryBrain = {
                                        selectedStudioTab = StudioSectionTab.MEMORY_BRAIN
                                        currentRoute = MayaNavTab.STUDIO.route
                                    },
                                    realtimeVoiceChatEnabled = realtimeVoiceChatEnabled,
                                    onToggleRealtimeVoiceChat = { viewModel.setRealtimeVoiceChatEnabled(it) },
                                    activeVoiceChanger = avatarConfig.voiceChanger,
                                    onCycleVoiceChanger = cycleVoiceChanger,
                                    scrollSignal = viewModel.gestureScrollEvents
                                )

                                MayaNavTab.SYSTEMS.route -> SystemsHubScreen(
                                    whatsappMessages = whatsappMessages,
                                    whatsappConnected = whatsappConnected,
                                    quickRepliesMap = quickRepliesMap,
                                    network = network,
                                    location = location,
                                    screenShare = screenShare,
                                    permissions = permissions,
                                    onRefreshNetwork = { viewModel.refreshTelemetry() },
                                    onRefreshLocation = { viewModel.refreshLiveLocation() },
                                    onRequestLocationPermission = onRequestLocationPermission,
                                    onRequestMicPermission = onRequestMicPermission,
                                    onRequestNotifPermission = onRequestNotifPermission,
                                    onOpenNotificationListenerSettings = { deviceControl.openNotificationListenerSettings() },
                                    onMarkWhatsAppSeen = { viewModel.markWhatsAppSeen(it) },
                                    onGenerateQuickReplies = { viewModel.generateWhatsAppQuickReplies(it) },
                                    onReplySentResult = { ok, err -> viewModel.onWhatsAppReplySent(ok, err) },
                                    onOpenWhatsAppNewChat = { phone, msg -> deviceControl.openWhatsAppChat(phone, msg) },
                                    onStartScreenShare = onLaunchScreenShareConsent,
                                    onStopScreenShare = {
                                        val stopIntent = Intent(context, MayaScreenShareService::class.java).apply {
                                            action = MayaScreenShareService.ACTION_STOP
                                        }
                                        context.startService(stopIntent)
                                    },
                                    onOpenCastSettings = { deviceControl.openCastSettings() },
                                    onOpenMaps = { lat, lng -> deviceControl.openMapsCoordinates(lat, lng) },
                                    onShareLocationWhatsApp = { lat, lng ->
                                        val link = "https://maps.google.com/?q=$lat,$lng"
                                        deviceControl.openWhatsAppChat("", "My live location via Maya AI: $link")
                                    },
                                    onOpenYouTube = { deviceControl.openYouTubeQuery(it) },
                                    onOpenInstagram = { deviceControl.openInstagram(it) },
                                    onToggleTorch = { viewModel.toggleTorch() },
                                    onSetAlarm = { deviceControl.setAlarm(7, 0, "Maya AI Morning Briefing") },
                                    onSetTimer = { deviceControl.setTimer(300, "Maya AI 5-Minute Focus Timer") },
                                    onOpenCamera = { deviceControl.openCamera() },
                                    onOpenDialer = { deviceControl.openDialer() },
                                    onOpenWifi = { deviceControl.openWifiSettings() },
                                    onOpenBluetooth = { deviceControl.openBluetoothSettings() },
                                    onOpenAppSettings = { deviceControl.openAppDetailsSettings() },
                                    onOpenAccessibilitySettings = { deviceControl.openAccessibilitySettings() },
                                    onScrollUp = { viewModel.scrollScreenUp() },
                                    onScrollDown = { viewModel.scrollScreenDown() },
                                    onRequestCameraPermission = onRequestCameraPermission,
                                    cameraGestureActive = cameraGestureActive,
                                    onToggleCameraGesture = toggleCameraGesture,
                                    battery = batteryTelemetry,
                                    onRefreshBattery = { viewModel.refreshBatteryTelemetry() },
                                    onApplyPowerSaver = { viewModel.applyMayaPowerSaver() },
                                    onOpenBatterySaverSettings = { deviceControl.openBatterySaverSettings() },
                                    scrollSignal = viewModel.gestureScrollEvents
                                )

                                MayaNavTab.STUDIO.route -> StudioScreen(
                                    selectedSection = selectedStudioTab,
                                    onSelectSection = { selectedStudioTab = it },
                                    avatarConfig = avatarConfig,
                                    savedAvatars = savedAvatarsState,
                                    memories = memoriesState,
                                    isSpeaking = isSpeaking,
                                    isListening = isVoiceListening,
                                    audioLevel = audioLevel,
                                    faceTrackingActive = faceTrackingActive,
                                    facePose = faceTrackingPose,
                                    autoRotate360 = autoRotate360,
                                    realtimeVoiceChatEnabled = realtimeVoiceChatEnabled,
                                    isGeneratingAvatarFromPhoto = isGeneratingAvatarFromPhoto,
                                    onUpdateAvatarName = { viewModel.updateAvatarName(it) },
                                    onUpdateAvatarArchetype = { viewModel.updateAvatarArchetype(it) },
                                    onUpdateAvatarHair = { viewModel.updateAvatarHair(it) },
                                    onUpdateAvatarOutfit = { viewModel.updateAvatarOutfit(it) },
                                    onUpdateAvatarAccessory = { viewModel.updateAvatarAccessory(it) },
                                    onUpdateAvatarAnimation = { viewModel.updateAvatarAnimation(it) },
                                    onUpdateAvatarExpression = { viewModel.updateAvatarExpression(it) },
                                    onUpdateAvatarRoom = { viewModel.updateAvatarRoom(it) },
                                    onUpdateAvatarPalette = { p, s, sk, h, rg ->
                                        viewModel.updateAvatarPalette(p, s, sk, h, rg)
                                    },
                                    onSelectVoiceChanger = { viewModel.updateVoiceChanger(it) },
                                    onToggleFaceTracking = toggleFaceTracking,
                                    onToggleAutoRotate360 = { viewModel.toggleAutoRotate360() },
                                    onSelectModelPreset = { viewModel.apply3DModelPreset(it) },
                                    onToggleVoiceChat = {
                                        if (!permissions.micGranted) {
                                            onRequestMicPermission()
                                            viewModel.emitBanner("Grant Microphone permission to start 3D Voice Chat.")
                                        } else {
                                            viewModel.setRealtimeVoiceChatEnabled(true)
                                            onToggleVoiceInput(viewModel)
                                        }
                                    },
                                    onStartVideoCall = {
                                        if (!permissions.cameraGranted) {
                                            onRequestCameraPermission()
                                            viewModel.emitBanner("Grant Camera permission for 3D Video Call & ML Kit Face Tracking.")
                                        } else {
                                            viewModel.setFaceTrackingActive(true)
                                            viewModel.setRealtimeVoiceChatEnabled(true)
                                            viewModel.setShow3DAvatarOnHud(true)
                                            viewModel.emitBanner("3D Video Call active — ML Kit Face Tracking + Live Voice ON!")
                                        }
                                    },
                                    onActivateDance = { viewModel.activateDanceMode() },
                                    onCreateNow = { viewModel.createAndShowcaseCurrentModel() },
                                    onGenerateAvatarFromPhoto = { viewModel.generateAvatarFromPhoto(it) },
                                    onSpeakText = { viewModel.speakReply(it) },
                                    onStopSpeaking = onStopSpeaking,
                                    onSaveAvatar = { viewModel.saveCurrentAvatar() },
                                    onLoadAvatar = { viewModel.loadSavedAvatar(it) },
                                    onDeleteAvatar = { viewModel.deleteSavedAvatar(it) },
                                    onShareAvatar = { viewModel.shareCurrentAvatar() },
                                    storyGenre = storyGenre,
                                    storyText = storyText,
                                    isGeneratingStory = isGeneratingStory,
                                    storyError = storyError,
                                    selectedVoiceLanguage = selectedVoiceLanguage,
                                    onSelectVoiceLanguage = { viewModel.setVoiceLanguage(it) },
                                    onSelectStoryGenre = { viewModel.selectStoryGenre(it) },
                                    onGenerateStory = { dir, speak -> viewModel.generateOrContinueStory(dir, speak) },
                                    onResetStory = { viewModel.resetStory() },
                                    onAddMemory = { cat, txt -> viewModel.addManualMemory(cat, txt) },
                                    onDeleteMemory = { viewModel.deleteMemory(it) },
                                    onClearMemories = { viewModel.clearAllMemories() },
                                    resumesState = resumesState,
                                    resumeDraft = resumeDraft,
                                    isGeneratingResume = isGeneratingResume,
                                    resumeError = resumeError,
                                    onGenerateResume = { details, style -> viewModel.generateAiResume(details, style) },
                                    onUpdateDraft = { viewModel.setResumeDraft(it) },
                                    onSaveResume = { viewModel.saveResumeToCloud(it) },
                                    onDeleteResume = { viewModel.deleteResume(it) },
                                    onShareResumeText = { title, body -> deviceControl.shareText(title, body) },
                                    onAskMayaCreator = { prompt ->
                                        viewModel.setAssistantMode(AssistantMode.SOCIAL)
                                        currentRoute = MayaNavTab.ASSISTANT.route
                                        viewModel.sendPromptOrVoiceCommand(prompt)
                                    },
                                    scrollSignal = viewModel.gestureScrollEvents
                                )

                                MayaNavTab.PROFILE.route -> ThemesAndProfileScreen(
                                    profile = profile,
                                    userEmail = userEmail,
                                    onSelectTheme = { viewModel.selectTheme(it) },
                                    onSaveCustomTheme = { p, s, b -> viewModel.saveCustomTheme(p, s, b) },
                                    onSaveProfile = { d, r, bio, fs, fa, fsu, ig, yt, gh, li, tw, web, auto, touch ->
                                        viewModel.saveProfileAndLinks(d, r, bio, fs, fa, fsu, ig, yt, gh, li, tw, web, auto, touch)
                                    },
                                    onOpenUrl = { deviceControl.launchUrl(it) },
                                    onSignOut = {
                                        val cm = CredentialManager.create(context)
                                        signOut(cm, coroutineScope) {
                                            onSignOut()
                                        }
                                    },
                                    deviceControl = deviceControl,
                                    onShowBanner = { viewModel.emitBanner(it) },
                                    scrollSignal = viewModel.gestureScrollEvents
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
