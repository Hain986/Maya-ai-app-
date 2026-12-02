package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MayaAiRepository
import com.example.data.MayaFirestoreRepository
import com.example.data.room.MayaCreatorRepository
import com.example.data.room.MayaMemoryEntity
import com.example.data.room.SavedAvatarEntity
import com.example.model.AssistantMode
import com.example.model.AvatarAccessory
import com.example.model.AvatarAnimation
import com.example.model.AvatarArchetype
import com.example.model.AvatarConfig
import com.example.model.AvatarExpression
import com.example.model.AvatarHairStyle
import com.example.model.AvatarOutfitStyle
import com.example.model.BatteryTelemetry
import com.example.model.ChatMessageItem
import com.example.model.ChatSender
import com.example.model.DetectedUserMood
import com.example.model.DevicePermissionStatus
import com.example.model.FaceTrackingPose
import com.example.model.LiveLocationState
import com.example.model.Maya3DModelPreset
import com.example.model.NetworkTelemetry
import com.example.model.ResumeTemplateStyle
import com.example.model.RoomEnvironment
import com.example.model.SavedResume
import com.example.model.StoryGenre
import com.example.model.UserProfile
import com.example.model.VoiceChangerPreset
import com.example.service.ScreenShareBus
import com.example.service.ScreenShareUiState
import com.example.service.WhatsAppInboxBus
import com.example.service.WhatsAppIncomingMessage
import com.example.system.DeviceControlManager
import com.example.system.EmotionDetector
import com.example.ui.theme.MayaThemePreset
import com.example.ui.theme.MayaThemeRegistry
import com.example.voice.OfflineCommandAction
import com.example.voice.OfflineKeywordDetector
import com.example.voice.OfflineKeywordMatch
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface MayaActionEvent {
    data class SpeakText(
        val text: String,
        val language: com.example.model.VoiceLanguage = com.example.model.VoiceLanguage.AUTO,
        val tone: com.example.model.VoiceToneMode = com.example.model.VoiceToneMode.AUTO,
        val voiceChanger: VoiceChangerPreset = VoiceChangerPreset.NATURAL_MAYA
    ) : MayaActionEvent
    data object RequestScreenShare : MayaActionEvent
    data object StopScreenShare : MayaActionEvent
    data object StopSpeaking : MayaActionEvent
    data class RequestPermissions(val permissions: List<String>) : MayaActionEvent
    data class ShowBanner(val message: String) : MayaActionEvent
}

private const val TAG = "MayaViewModel"
private const val STOP_TIMEOUT_MS = 5000L

class MayaViewModel(
    private val firestoreRepo: MayaFirestoreRepository,
    private val aiRepo: MayaAiRepository,
    private val deviceControl: DeviceControlManager,
    private val currentUserId: String,
    initialDisplayName: String,
    private val appContext: android.content.Context
) : ViewModel() {

    private val voiceLogRepo = com.example.data.room.VoiceCommandLogRepository(appContext)
    val voiceLogsState: kotlinx.coroutines.flow.StateFlow<List<com.example.data.room.VoiceCommandLogEntity>> = voiceLogRepo.recentLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val creatorRepo = MayaCreatorRepository(appContext)
    val memoriesState: StateFlow<List<MayaMemoryEntity>> = creatorRepo.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())
    val savedAvatarsState: StateFlow<List<SavedAvatarEntity>> = creatorRepo.savedAvatars
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    fun clearVoiceLogs() {
        viewModelScope.launch {
            voiceLogRepo.clearAll()
        }
    }

    val profileState: StateFlow<UiState<UserProfile?>> = firestoreRepo.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(root.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val activeProfile: StateFlow<UserProfile?> = profileState
        .map { (it as? UiState.Success)?.data }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null
        )

    val activeTheme: StateFlow<MayaThemePreset> = activeProfile
        .map { prof ->
            if (prof == null) MayaThemeRegistry.presets.first()
            else MayaThemeRegistry.resolve(
                themeId = prof.selectedThemeId,
                customPrimaryHex = prof.customPrimaryHex,
                customSecondaryHex = prof.customSecondaryHex,
                customBackgroundHex = prof.customBackgroundHex
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = MayaThemeRegistry.presets.first()
        )

    val resumesState: StateFlow<UiState<List<SavedResume>>> = firestoreRepo.observeResumes(currentUserId)
        .map<List<SavedResume>, UiState<List<SavedResume>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Error observing resumes", root)
            emit(UiState.Error(root.message ?: "Failed to load resumes"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val messagesState: StateFlow<UiState<List<ChatMessageItem>>> = firestoreRepo.observeMessages(currentUserId)
        .map<List<ChatMessageItem>, UiState<List<ChatMessageItem>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Error observing messages", root)
            emit(UiState.Error(root.message ?: "Failed to load chat history"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val whatsappMessages: StateFlow<List<WhatsAppIncomingMessage>> = WhatsAppInboxBus.messages
    val whatsappServiceConnected: StateFlow<Boolean> = WhatsAppInboxBus.serviceConnected
    val screenShareState: StateFlow<ScreenShareUiState> = ScreenShareBus.state

    private val _selectedMode = MutableStateFlow(AssistantMode.GENERAL)
    val selectedMode: StateFlow<AssistantMode> = _selectedMode.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _isVoiceListening = MutableStateFlow(false)
    val isVoiceListening: StateFlow<Boolean> = _isVoiceListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _networkTelemetry = MutableStateFlow(deviceControl.readLocalNetworkTelemetrySync())
    val networkTelemetry: StateFlow<NetworkTelemetry> = _networkTelemetry.asStateFlow()

    val onDeviceSpeechSupported: Boolean = deviceControl.isOnDeviceSpeechAvailable()

    private val _offlineVoiceMode = MutableStateFlow(false)
    val offlineVoiceMode: StateFlow<Boolean> = _offlineVoiceMode.asStateFlow()

    private val _lastOfflineMatch = MutableStateFlow<OfflineKeywordMatch?>(null)
    val lastOfflineMatch: StateFlow<OfflineKeywordMatch?> = _lastOfflineMatch.asStateFlow()

    private var stopConnectivityObserver: (() -> Unit)? = null

    private val _liveLocation = MutableStateFlow(LiveLocationState())
    val liveLocation: StateFlow<LiveLocationState> = _liveLocation.asStateFlow()

    private val _permissionStatus = MutableStateFlow(deviceControl.checkPermissionsStatus())
    val permissionStatus: StateFlow<DevicePermissionStatus> = _permissionStatus.asStateFlow()

    private val _quickRepliesMap = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    val quickRepliesMap: StateFlow<Map<String, List<String>>> = _quickRepliesMap.asStateFlow()

    private val _isGeneratingResume = MutableStateFlow(false)
    val isGeneratingResume: StateFlow<Boolean> = _isGeneratingResume.asStateFlow()

    private val _resumeDraft = MutableStateFlow<SavedResume?>(null)
    val resumeDraft: StateFlow<SavedResume?> = _resumeDraft.asStateFlow()

    private val _resumeError = MutableStateFlow<String?>(null)
    val resumeError: StateFlow<String?> = _resumeError.asStateFlow()

    private val _isFaceUnlocked = MutableStateFlow(false)
    val isFaceUnlocked: StateFlow<Boolean> = _isFaceUnlocked.asStateFlow()

    private val _faceLockError = MutableStateFlow<String?>(null)
    val faceLockError: StateFlow<String?> = _faceLockError.asStateFlow()

    private val _cameraGestureActive = MutableStateFlow(false)
    val cameraGestureActive: StateFlow<Boolean> = _cameraGestureActive.asStateFlow()

    private val _gestureScrollEvents = MutableSharedFlow<com.example.system.GestureScrollDirection>(extraBufferCapacity = 16)
    val gestureScrollEvents: SharedFlow<com.example.system.GestureScrollDirection> = _gestureScrollEvents.asSharedFlow()

    private val _lowBatteryAlert = MutableStateFlow<String?>(null)
    val lowBatteryAlert: StateFlow<String?> = _lowBatteryAlert.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    // 3D Avatar Creator, Room, Animation, Emotion, Face Tracking, Voice Changer, Real-Time Voice & Story Mode
    private val _avatarConfig = MutableStateFlow(AvatarConfig())
    val avatarConfig: StateFlow<AvatarConfig> = _avatarConfig.asStateFlow()

    private val _detectedUserMood = MutableStateFlow(DetectedUserMood.NEUTRAL)
    val detectedUserMood: StateFlow<DetectedUserMood> = _detectedUserMood.asStateFlow()

    private val _realtimeVoiceChatEnabled = MutableStateFlow(false)
    val realtimeVoiceChatEnabled: StateFlow<Boolean> = _realtimeVoiceChatEnabled.asStateFlow()

    private val _faceTrackingActive = MutableStateFlow(false)
    val faceTrackingActive: StateFlow<Boolean> = _faceTrackingActive.asStateFlow()

    private val _faceTrackingPose = MutableStateFlow(FaceTrackingPose())
    val faceTrackingPose: StateFlow<FaceTrackingPose> = _faceTrackingPose.asStateFlow()

    private val _show3DAvatarOnHud = MutableStateFlow(true)
    val show3DAvatarOnHud: StateFlow<Boolean> = _show3DAvatarOnHud.asStateFlow()

    private val _autoRotate360 = MutableStateFlow(false)
    val autoRotate360: StateFlow<Boolean> = _autoRotate360.asStateFlow()

    private val _isGeneratingAvatarFromPhoto = MutableStateFlow(false)
    val isGeneratingAvatarFromPhoto: StateFlow<Boolean> = _isGeneratingAvatarFromPhoto.asStateFlow()

    private val _storyGenre = MutableStateFlow(StoryGenre.SCI_FI)
    val storyGenre: StateFlow<StoryGenre> = _storyGenre.asStateFlow()

    private val _storyText = MutableStateFlow("")
    val storyText: StateFlow<String> = _storyText.asStateFlow()

    private val _isGeneratingStory = MutableStateFlow(false)
    val isGeneratingStory: StateFlow<Boolean> = _isGeneratingStory.asStateFlow()

    private val _storyError = MutableStateFlow<String?>(null)
    val storyError: StateFlow<String?> = _storyError.asStateFlow()

    private val batteryMonitor = deviceControl.createBatteryMonitor { state ->
        onLowPowerDetected(state)
    }
    val batteryTelemetry: StateFlow<BatteryTelemetry> = batteryMonitor.battery

    val resolvedVoiceTone: StateFlow<com.example.model.VoiceToneMode> = combine(
        activeProfile,
        messagesState
    ) { prof, msgsUi ->
        val selected = com.example.model.VoiceToneMode.fromRaw(prof?.voiceTone)
        if (selected != com.example.model.VoiceToneMode.AUTO) {
            selected
        } else {
            val msgs = (msgsUi as? UiState.Success)?.data.orEmpty()
            val recentUser = msgs.filter { ChatSender.fromRaw(it.sender) == ChatSender.USER }.takeLast(5)
            val combined = recentUser.joinToString(" ") { it.content.lowercase() }
            when {
                combined.contains("code") || combined.contains("resume") || combined.contains("formal") || combined.contains("kotlin") ->
                    com.example.model.VoiceToneMode.FORMAL
                combined.contains("haha") || combined.contains("joke") || combined.contains("funny") || combined.contains("playful") ->
                    com.example.model.VoiceToneMode.PLAYFUL
                recentUser.size >= 3 -> com.example.model.VoiceToneMode.CASUAL
                else -> com.example.model.VoiceToneMode.AUTO
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), com.example.model.VoiceToneMode.AUTO)

    val selectedVoiceLanguage: StateFlow<com.example.model.VoiceLanguage> = activeProfile
        .map { com.example.model.VoiceLanguage.fromRaw(it?.voiceLanguage) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), com.example.model.VoiceLanguage.AUTO)

    private val _actionEvents = MutableSharedFlow<MayaActionEvent>(extraBufferCapacity = 12)
    val actionEvents: SharedFlow<MayaActionEvent> = _actionEvents.asSharedFlow()

    val isCorePulseActive: StateFlow<Boolean> = combine(
        _isVoiceListening,
        _isGenerating,
        _isSpeaking
    ) { listen, gen, speak -> listen || gen || speak }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    init {
        batteryMonitor.start()
        stopConnectivityObserver = deviceControl.observeNetworkConnected { _ ->
            refreshTelemetry()
        }
        viewModelScope.launch {
            firestoreRepo.ensureProfileInitialized(currentUserId, initialDisplayName)
        }
        refreshTelemetry()
    }

    override fun onCleared() {
        batteryMonitor.stop()
        stopConnectivityObserver?.invoke()
        super.onCleared()
    }

    fun isOnlineNow(): Boolean = deviceControl.isNetworkConnectedNow()

    fun setOfflineVoiceMode(enabled: Boolean) {
        _offlineVoiceMode.value = enabled
        val engineInfo = if (onDeviceSpeechSupported) "On-device Speech + Local Keyword" else "Prefer-Offline ASR + Local Keyword"
        _actionEvents.tryEmit(
            MayaActionEvent.ShowBanner(
                if (enabled) "Offline Keyword Mode ON ($engineInfo)."
                else "Hybrid Cloud + Local Keyword Mode restored."
            )
        )
    }

    fun toggleOfflineVoiceMode() {
        setOfflineVoiceMode(!_offlineVoiceMode.value)
    }

    private fun onLowPowerDetected(state: BatteryTelemetry) {
        val tips = buildString {
            append("Battery low at ${state.levelPercent}%. ")
            append("Maya recommends: (1) Pause Camera Gesture Scroll & Screen Share, ")
            append("(2) Switch to an OLED Dark theme (e.g. Arc Reactor / Matrix Green), ")
            append("(3) Enable Android Battery Saver.")
        }
        _lowBatteryAlert.value = tips
        _actionEvents.tryEmit(MayaActionEvent.ShowBanner("Low battery (${state.levelPercent}%): Power-saving suggestions ready."))
        if (activeProfile.value?.voiceAutoSpeak == true) {
            _actionEvents.tryEmit(
                MayaActionEvent.SpeakText(
                    text = "Alert: device battery is at ${state.levelPercent} percent. Would you like me to enable Maya Power Saver?",
                    language = selectedVoiceLanguage.value,
                    tone = resolvedVoiceTone.value
                )
            )
        }
    }

    fun dismissLowBatteryAlert() {
        _lowBatteryAlert.value = null
    }

    fun applyMayaPowerSaver() {
        _cameraGestureActive.value = false
        if (ScreenShareBus.state.value.active) {
            _actionEvents.tryEmit(MayaActionEvent.StopScreenShare)
        }
        if (_permissionStatus.value.torchEnabled) {
            deviceControl.toggleFlashlight(false)
            refreshPermissions()
        }
        viewModelScope.launch {
            firestoreRepo.updateProfileFields(
                currentUserId,
                mapOf(
                    "selectedThemeId" to "arc_reactor",
                    "touchlessMode" to false
                )
            )
        }
        _lowBatteryAlert.value = null
        _actionEvents.tryEmit(
            MayaActionEvent.ShowBanner("Maya Power Saver applied: Gesture camera & torch paused, OLED HUD active.")
        )
    }

    fun refreshBatteryTelemetry() {
        val fresh = batteryMonitor.refreshNow()
        if (fresh.isLowPower && !fresh.isCharging && _lowBatteryAlert.value == null) {
            onLowPowerDetected(fresh)
        }
    }

    fun setCameraGestureActive(active: Boolean) {
        if (active && _faceTrackingActive.value) {
            _faceTrackingActive.value = false
            _faceTrackingPose.value = FaceTrackingPose()
        }
        _cameraGestureActive.value = active
    }

    fun emitGestureScroll(dir: com.example.system.GestureScrollDirection) {
        _gestureScrollEvents.tryEmit(dir)
        if (dir == com.example.system.GestureScrollDirection.DOWN) {
            deviceControl.triggerSystemScrollDown()
        } else {
            deviceControl.triggerSystemScrollUp()
        }
    }

    fun emitBanner(message: String) {
        _actionEvents.tryEmit(MayaActionEvent.ShowBanner(message))
    }

    fun unlockWithFaceScan(hostContext: android.content.Context? = null) {
        _faceLockError.value = null
        if (hostContext != null) {
            deviceControl.authenticateFaceOrBiometric(
                hostContext = hostContext,
                onSuccess = { _isFaceUnlocked.value = true },
                onError = { msg -> _faceLockError.value = msg }
            )
        } else {
            deviceControl.authenticateFaceOrBiometric(
                onSuccess = { _isFaceUnlocked.value = true },
                onError = { msg -> _faceLockError.value = msg }
            )
        }
    }

    fun lockNow() {
        _isFaceUnlocked.value = false
    }

    fun setEmotionMode(mode: com.example.model.MayaEmotionMode) {
        viewModelScope.launch {
            firestoreRepo.updateProfileFields(currentUserId, mapOf("emotionMode" to mode.name))
        }
    }

    fun setVoiceTone(tone: com.example.model.VoiceToneMode) {
        viewModelScope.launch {
            firestoreRepo.updateProfileFields(currentUserId, mapOf("voiceTone" to tone.name))
        }
    }

    fun setVoiceLanguage(language: com.example.model.VoiceLanguage) {
        viewModelScope.launch {
            firestoreRepo.updateProfileFields(currentUserId, mapOf("voiceLanguage" to language.name))
            _actionEvents.tryEmit(
                MayaActionEvent.ShowBanner("Maya voice language set to ${language.label} (${language.nativeName})")
            )
        }
    }

    fun updateAudioRms(rmsdB: Float) {
        _audioLevel.value = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
    }

    fun setAppAccessEnabled(enabled: Boolean) {
        viewModelScope.launch {
            firestoreRepo.updateProfileFields(currentUserId, mapOf("appAccessEnabled" to enabled))
        }
    }

    fun setFaceLockEnabled(enabled: Boolean) {
        if (enabled) _isFaceUnlocked.value = true
        viewModelScope.launch {
            firestoreRepo.updateProfileFields(currentUserId, mapOf("faceLockEnabled" to enabled))
        }
    }

    fun scrollScreenDown(): Boolean {
        _gestureScrollEvents.tryEmit(com.example.system.GestureScrollDirection.DOWN)
        return deviceControl.triggerSystemScrollDown()
    }

    fun scrollScreenUp(): Boolean {
        _gestureScrollEvents.tryEmit(com.example.system.GestureScrollDirection.UP)
        return deviceControl.triggerSystemScrollUp()
    }

    fun setAssistantMode(mode: AssistantMode) {
        _selectedMode.value = mode
    }

    fun setVoiceListening(listening: Boolean) {
        _isVoiceListening.value = listening
        if (!listening) _audioLevel.value = 0f
    }

    fun setSpeaking(speaking: Boolean) {
        _isSpeaking.value = speaking
        if (!speaking) _audioLevel.value = 0f
    }

    fun clearAiError() {
        _aiError.value = null
    }

    fun refreshPermissions() {
        _permissionStatus.value = deviceControl.checkPermissionsStatus()
    }

    fun refreshTelemetry() {
        refreshPermissions()
        viewModelScope.launch {
            _networkTelemetry.value = deviceControl.fetchNetworkTelemetry()
        }
    }

    fun refreshLiveLocation() {
        refreshPermissions()
        viewModelScope.launch {
            _liveLocation.value = _liveLocation.value.copy(statusMessage = "Acquiring GPS lock…")
            _liveLocation.value = deviceControl.fetchLiveLocation()
        }
    }

    fun toggleTorch() {
        val next = !_permissionStatus.value.torchEnabled
        val res = deviceControl.toggleFlashlight(next)
        if (res.isFailure) {
            _actionEvents.tryEmit(MayaActionEvent.ShowBanner(res.exceptionOrNull()?.localizedMessage ?: "Flashlight unavailable"))
        }
        refreshPermissions()
    }

    fun speakReply(text: String) {
        if (text.isNotBlank()) {
            _actionEvents.tryEmit(
                MayaActionEvent.SpeakText(
                    text = text,
                    language = selectedVoiceLanguage.value,
                    tone = resolvedVoiceTone.value,
                    voiceChanger = _avatarConfig.value.voiceChanger
                )
            )
        }
    }

    fun sendPromptOrVoiceCommand(
        rawText: String,
        fromVoice: Boolean = false,
        voiceAlternatives: List<String> = emptyList()
    ) {
        val text = rawText.trim()
        if (text.isEmpty()) return
        if (_isGenerating.value) {
            _actionEvents.tryEmit(MayaActionEvent.ShowBanner("Maya is still replying — please wait a moment."))
            return
        }
        if (activeProfile.value?.appAccessEnabled == false) {
            _actionEvents.tryEmit(MayaActionEvent.ShowBanner("Maya App Access is currently OFF. Turn it ON in the HUD."))
            return
        }

        // Emotion Detection + Automatic Memory Extraction
        val userMood = EmotionDetector.detectUserMood(text)
        _detectedUserMood.value = userMood
        if (userMood != DetectedUserMood.NEUTRAL) {
            _avatarConfig.value = _avatarConfig.value.copy(expression = userMood.avatarExpression)
        }
        viewModelScope.launch {
            creatorRepo.autoExtractMemoryIfPresent(text)
        }

        val isOnline = isOnlineNow()
        val offlineForced = _offlineVoiceMode.value
        val mode = if (fromVoice && _selectedMode.value == AssistantMode.GENERAL) {
            AssistantMode.VOICE
        } else {
            _selectedMode.value
        }

        val handledDirect = handleDirectDeviceCommand(
            original = text,
            voiceAlternatives = voiceAlternatives,
            isOnline = isOnline
        )

        if (handledDirect != null) {
            _aiError.value = null
            viewModelScope.launch {
                firestoreRepo.addMessage(currentUserId, ChatSender.USER, mode, text)
                firestoreRepo.addMessage(currentUserId, ChatSender.MAYA, mode, handledDirect)
            }
            viewModelScope.launch {
                voiceLogRepo.logCommand(text, handledDirect, mode.name)
            }
            if (activeProfile.value?.voiceAutoSpeak != false && _lastOfflineMatch.value?.action != OfflineCommandAction.STOP_SPEAKING) {
                _actionEvents.tryEmit(
                    MayaActionEvent.SpeakText(
                        text = handledDirect,
                        language = selectedVoiceLanguage.value,
                        tone = resolvedVoiceTone.value,
                        voiceChanger = _avatarConfig.value.voiceChanger
                    )
                )
            }
            return
        }

        if (!isOnline || (offlineForced && fromVoice)) {
            val offlineNotice = buildString {
                if (!isOnline) {
                    append("No internet connection detected. ")
                } else {
                    append("Offline Keyword Mode is active. ")
                }
                append("Local essential commands work offline — try: ")
                append("Torch on/off, Live location, Show my IP, Battery status, Power saver, ")
                append("Set alarm, Set timer, Open camera, Open dialer, Wi-Fi settings, Bluetooth settings, Scroll up/down, or Angry/Sweet mode.")
            }
            _aiError.value = null
            viewModelScope.launch {
                firestoreRepo.addMessage(currentUserId, ChatSender.USER, mode, text)
                firestoreRepo.addMessage(currentUserId, ChatSender.MAYA, mode, offlineNotice)
            }
            viewModelScope.launch {
                voiceLogRepo.logCommand(text, offlineNotice, mode.name)
            }
            if (activeProfile.value?.voiceAutoSpeak != false) {
                _actionEvents.tryEmit(
                    MayaActionEvent.SpeakText(
                        text = offlineNotice,
                        language = selectedVoiceLanguage.value,
                        tone = resolvedVoiceTone.value,
                        voiceChanger = _avatarConfig.value.voiceChanger
                    )
                )
            }
            return
        }

        viewModelScope.launch {
            _aiError.value = null
            firestoreRepo.addMessage(currentUserId, ChatSender.USER, mode, text)

            _isGenerating.value = true
            _streamingReply.value = ""
            val history = (messagesState.value as? UiState.Success)?.data.orEmpty()
            val topMemories = creatorRepo.getTopMemories()
            val activeLang = selectedVoiceLanguage.value
            val activeTone = resolvedVoiceTone.value
            val activeVoiceChanger = _avatarConfig.value.voiceChanger
            try {
                var finalReply = ""
                aiRepo.streamAssistantReply(
                    history = history,
                    userPrompt = text,
                    mode = mode,
                    profile = activeProfile.value,
                    voiceTone = activeTone,
                    voiceLanguage = activeLang,
                    memories = topMemories,
                    detectedUserMood = userMood
                ).collect { accumulated ->
                    finalReply = accumulated
                    _streamingReply.value = accumulated
                }
                _streamingReply.value = ""
                _isGenerating.value = false
                if (finalReply.isNotBlank()) {
                    firestoreRepo.addMessage(currentUserId, ChatSender.MAYA, mode, finalReply)
                    voiceLogRepo.logCommand(text, finalReply, mode.name)
                    if (activeProfile.value?.voiceAutoSpeak != false || _realtimeVoiceChatEnabled.value) {
                        _actionEvents.tryEmit(
                            MayaActionEvent.SpeakText(
                                text = finalReply,
                                language = activeLang,
                                tone = activeTone,
                                voiceChanger = activeVoiceChanger
                            )
                        )
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _isGenerating.value = false
                _streamingReply.value = ""
                _aiError.value = "Maya timed out after 60 seconds. Please check your connection and retry."
            } catch (e: CancellationException) {
                _isGenerating.value = false
                _streamingReply.value = ""
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI streaming error", e)
                _isGenerating.value = false
                _streamingReply.value = ""
                _aiError.value = e.localizedMessage ?: "Maya encountered an error connecting to Gemini."
            }
        }
    }

    private fun handleDirectDeviceCommand(
        original: String,
        voiceAlternatives: List<String> = emptyList(),
        isOnline: Boolean = true
    ): String? {
        val prof = activeProfile.value
        val lower = original.lowercase()

        // 1. Evaluate online/social/media shortcuts first when clearly phrased
        when {
            lower.contains("play") && (lower.contains("favourite song") || lower.contains("favorite song") || lower.contains("my song")) -> {
                if (!isOnline) {
                    return "Playing your favourite track requires internet access. Offline hardware & system voice commands remain ready."
                }
                val song = prof?.favouriteSong.orEmpty()
                return if (song.isBlank()) {
                    "You haven't set a favourite song yet. Set it in Themes & ID and I'll play it on command!"
                } else {
                    deviceControl.playFavouriteSong(song, prof?.favouriteArtist.orEmpty(), prof?.favouriteSongUrl.orEmpty())
                    "Playing your favourite track: $song."
                }
            }
            lower.startsWith("play ") && lower.contains("youtube") -> {
                if (!isOnline) return "YouTube search requires an internet connection."
                val q = original.replace("youtube", "", ignoreCase = true)
                    .replace("play", "", ignoreCase = true)
                    .replace("on", "", ignoreCase = true)
                    .trim()
                deviceControl.openYouTubeQuery(q.ifBlank { prof?.favouriteSong ?: "Trending music" })
                return "Opening YouTube for ${q.ifBlank { "your music" }}."
            }
            lower.contains("open youtube") -> {
                if (!isOnline) return "YouTube requires an internet connection."
                val q = original.substringAfter("youtube", "").trim()
                deviceControl.openYouTubeQuery(q.ifBlank { "Home" })
                return "Launching YouTube now."
            }
            lower.contains("open instagram") -> {
                if (!isOnline) return "Instagram requires an internet connection."
                deviceControl.openInstagram(prof?.instagramUrl.orEmpty())
                return "Launching Instagram now."
            }
            lower.contains("share screen") || lower.contains("screen sharing") -> {
                _actionEvents.tryEmit(MayaActionEvent.RequestScreenShare)
                return "Initiating Touchless Screen Sharing consent."
            }
            lower.contains("stop screen") -> {
                _actionEvents.tryEmit(MayaActionEvent.StopScreenShare)
                return "Stopping screen share session."
            }
            lower.contains("share app") || lower.contains("app link") || lower.contains("share link") -> {
                deviceControl.shareAppLink()
                return "Opening app share sheet with your Maya AI link."
            }
            lower.contains("browser shortcut") || lower.contains("web shortcut") -> {
                val res = deviceControl.pinBrowserWebShortcut()
                return res.getOrElse { it.localizedMessage ?: "Unable to pin browser shortcut." }
            }
        }

        // 2. Run local Apache Commons Text + DoubleMetaphone offline keyword detection
        val match = OfflineKeywordDetector.detect(original, voiceAlternatives) ?: return null
        _lastOfflineMatch.value = match

        return when (match.action) {
            OfflineCommandAction.TORCH_ON -> {
                val res = deviceControl.toggleFlashlight(true)
                refreshPermissions()
                if (res.isSuccess) "Torch enabled offline." else (res.exceptionOrNull()?.localizedMessage ?: "Flashlight unavailable.")
            }
            OfflineCommandAction.TORCH_OFF -> {
                val res = deviceControl.toggleFlashlight(false)
                refreshPermissions()
                if (res.isSuccess) "Torch disabled." else (res.exceptionOrNull()?.localizedMessage ?: "Flashlight unavailable.")
            }
            OfflineCommandAction.SCROLL_DOWN -> {
                val ok = scrollScreenDown()
                if (ok) "Scrolling screen down." else "Please enable Maya Touchless Scroll in Accessibility Settings to scroll other screens."
            }
            OfflineCommandAction.SCROLL_UP -> {
                val ok = scrollScreenUp()
                if (ok) "Scrolling screen up." else "Please enable Maya Touchless Scroll in Accessibility Settings to scroll other screens."
            }
            OfflineCommandAction.CHECK_LOCATION -> {
                refreshLiveLocation()
                val loc = _liveLocation.value
                if (loc.latitude != null && loc.longitude != null) {
                    "Your offline GPS coordinates are ${String.format(java.util.Locale.US, "%.4f", loc.latitude)}, ${String.format(java.util.Locale.US, "%.4f", loc.longitude)}."
                } else {
                    "Checking your GPS coordinates locally now. Open Systems tab for the live fix."
                }
            }
            OfflineCommandAction.CHECK_NETWORK_IP -> {
                val localNet = deviceControl.readLocalNetworkTelemetrySync()
                _networkTelemetry.value = localNet
                if (isOnline) refreshTelemetry()
                "Network status is ${localNet.transportType}. Local IPv4 is ${localNet.localIpv4}, and Public IP is ${localNet.publicIp}."
            }
            OfflineCommandAction.CHECK_BATTERY -> {
                val bat = batteryMonitor.refreshNow()
                val chargingLabel = if (bat.isCharging) "charging" else "on battery"
                val saverLabel = if (bat.isPowerSaveMode) ", OS Battery Saver is ON" else ""
                "Device battery is at ${bat.levelPercent} percent ($chargingLabel$saverLabel)."
            }
            OfflineCommandAction.ENABLE_POWER_SAVER -> {
                applyMayaPowerSaver()
                "Maya Power Saver activated offline: gesture camera and torch paused."
            }
            OfflineCommandAction.SET_ALARM -> {
                val h = match.alarmHour ?: 7
                val m = match.alarmMinute ?: 0
                val ok = deviceControl.setAlarm(h, m, "Maya AI Offline Alarm")
                if (ok) {
                    "Setting alarm for ${String.format(java.util.Locale.US, "%02d:%02d", h, m)}."
                } else {
                    "Unable to open Clock alarm app on this device."
                }
            }
            OfflineCommandAction.SET_TIMER -> {
                val sec = match.timerSeconds ?: 300
                val ok = deviceControl.setTimer(sec, "Maya AI Offline Timer")
                val desc = if (sec >= 60 && sec % 60 == 0) "${sec / 60} minutes" else "$sec seconds"
                if (ok) "Starting offline timer for $desc." else "Unable to launch system timer app."
            }
            OfflineCommandAction.OPEN_CAMERA -> {
                if (deviceControl.openCamera()) "Opening device camera." else "Camera app unavailable."
            }
            OfflineCommandAction.OPEN_DIALER -> {
                val phone = match.dialPhone.orEmpty()
                if (deviceControl.openDialer(phone)) {
                    if (phone.isNotBlank()) "Opening phone dialer for $phone." else "Opening phone dialer."
                } else {
                    "Phone dialer unavailable."
                }
            }
            OfflineCommandAction.OPEN_WIFI_SETTINGS -> {
                if (deviceControl.openWifiSettings()) "Opening Wi-Fi settings." else "Unable to open Wi-Fi settings."
            }
            OfflineCommandAction.OPEN_BLUETOOTH_SETTINGS -> {
                if (deviceControl.openBluetoothSettings()) "Opening Bluetooth settings." else "Unable to open Bluetooth settings."
            }
            OfflineCommandAction.OPEN_BATTERY_SETTINGS -> {
                if (deviceControl.openBatterySaverSettings()) "Opening Android Battery Saver settings." else "Unable to open Battery settings."
            }
            OfflineCommandAction.OPEN_ACCESSIBILITY_SETTINGS -> {
                if (deviceControl.openAccessibilitySettings()) "Opening Accessibility settings." else "Unable to open Accessibility settings."
            }
            OfflineCommandAction.MOOD_ANGRY -> {
                setEmotionMode(com.example.model.MayaEmotionMode.COMPANION_ANGRY)
                "Hmph! Angry companion mode ON. Don't ignore me now!"
            }
            OfflineCommandAction.MOOD_SWEET -> {
                setEmotionMode(com.example.model.MayaEmotionMode.COMPANION_SWEET)
                "Sweet companion mode activated. Always here for you!"
            }
            OfflineCommandAction.MOOD_TACTICAL -> {
                setEmotionMode(com.example.model.MayaEmotionMode.JARVIS_TACTICAL)
                "Jarvis Tactical mode active."
            }
            OfflineCommandAction.MOOD_PLAYFUL -> {
                setEmotionMode(com.example.model.MayaEmotionMode.PLAYFUL_WITTY)
                "Playful witty mode activated."
            }
            OfflineCommandAction.SWITCH_LANGUAGE -> {
                val searchSpace = (listOf(original) + voiceAlternatives).joinToString(" ").lowercase()
                val matchedLang = com.example.model.VoiceLanguage.fifteenLanguages.firstOrNull { lang ->
                    searchSpace.contains(lang.label.lowercase()) || searchSpace.contains(lang.nativeName.lowercase())
                }
                when {
                    matchedLang != null -> {
                        setVoiceLanguage(matchedLang)
                        "Voice language switched to ${matchedLang.label}."
                    }
                    searchSpace.contains("auto") -> {
                        setVoiceLanguage(com.example.model.VoiceLanguage.AUTO)
                        "Voice language switched to Auto Detect across all 15 languages."
                    }
                    else -> null
                }
            }
            OfflineCommandAction.STOP_SPEAKING -> {
                setSpeaking(false)
                _actionEvents.tryEmit(MayaActionEvent.StopSpeaking)
                _actionEvents.tryEmit(MayaActionEvent.ShowBanner("Maya voice stopped."))
                "Voice muted."
            }
            OfflineCommandAction.LOCK_FACE_GATE -> {
                setFaceLockEnabled(true)
                lockNow()
                "Maya Face Lock gate engaged."
            }
            OfflineCommandAction.PIN_HOME_SHORTCUT -> {
                val res = deviceControl.pinAppHomeShortcut()
                res.getOrElse { it.localizedMessage ?: "Unable to pin home screen shortcut." }
            }
            OfflineCommandAction.SHOW_OFFLINE_COMMANDS -> {
                "Offline Keyword Engine (${match.engineLabel}) supports: Torch on/off, Live location, Show my IP, Battery status, Power saver, Set alarm, Set timer, Open camera, Open dialer, Wi-Fi & Bluetooth settings, Scroll up/down, Companion moods, Language switch, and Stop speaking."
            }
        }
    }

    fun toggleMessageReaction(messageId: String, emoji: String) {
        viewModelScope.launch {
            val res = firestoreRepo.toggleMessageReaction(currentUserId, messageId, emoji)
            if (res.isFailure) {
                _actionEvents.tryEmit(
                    MayaActionEvent.ShowBanner(
                        res.exceptionOrNull()?.localizedMessage ?: "Failed to update reaction"
                    )
                )
            }
        }
    }

    fun clearChatHistory() {
        viewModelScope.launch {
            val res = firestoreRepo.clearConversation(currentUserId)
            if (res.isFailure) {
                _aiError.value = res.exceptionOrNull()?.localizedMessage ?: "Failed to clear chat history"
            }
        }
    }

    fun selectTheme(themeId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.updateProfileFields(
                currentUserId,
                mapOf("selectedThemeId" to themeId)
            )
            if (res.isFailure) {
                _actionEvents.tryEmit(MayaActionEvent.ShowBanner("Failed to save theme"))
            }
        }
    }

    fun saveCustomTheme(primaryHex: String, secondaryHex: String, backgroundHex: String) {
        viewModelScope.launch {
            val res = firestoreRepo.updateProfileFields(
                currentUserId,
                mapOf(
                    "selectedThemeId" to MayaThemeRegistry.CUSTOM_THEME_ID,
                    "customPrimaryHex" to primaryHex.take(12),
                    "customSecondaryHex" to secondaryHex.take(12),
                    "customBackgroundHex" to backgroundHex.take(12)
                )
            )
            if (res.isSuccess) {
                _actionEvents.tryEmit(MayaActionEvent.ShowBanner("Custom HUD theme applied & synced"))
            } else {
                _actionEvents.tryEmit(MayaActionEvent.ShowBanner("Failed saving custom theme"))
            }
        }
    }

    fun saveProfileAndLinks(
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
    ) {
        viewModelScope.launch {
            val safeName = displayName.trim().ifBlank { "Commander" }.take(60)
            val res = firestoreRepo.updateProfileFields(
                currentUserId,
                mapOf(
                    "displayName" to safeName,
                    "roleTitle" to roleTitle.trim().take(80),
                    "bio" to bio.trim().take(300),
                    "favouriteSong" to favouriteSong.trim().take(120),
                    "favouriteArtist" to favouriteArtist.trim().take(100),
                    "favouriteSongUrl" to favouriteSongUrl.trim().take(300),
                    "instagramUrl" to instagramUrl.trim().take(200),
                    "youtubeUrl" to youtubeUrl.trim().take(200),
                    "githubUrl" to githubUrl.trim().take(200),
                    "linkedinUrl" to linkedinUrl.trim().take(200),
                    "twitterUrl" to twitterUrl.trim().take(200),
                    "websiteUrl" to websiteUrl.trim().take(200),
                    "voiceAutoSpeak" to voiceAutoSpeak,
                    "touchlessMode" to touchlessMode
                )
            )
            if (res.isSuccess) {
                _actionEvents.tryEmit(MayaActionEvent.ShowBanner("Profile, Social Links & Song saved to cloud"))
            } else {
                _actionEvents.tryEmit(MayaActionEvent.ShowBanner(res.exceptionOrNull()?.localizedMessage ?: "Save failed"))
            }
        }
    }

    fun updateVoiceToggles(autoSpeak: Boolean, touchless: Boolean) {
        viewModelScope.launch {
            firestoreRepo.updateProfileFields(
                currentUserId,
                mapOf("voiceAutoSpeak" to autoSpeak, "touchlessMode" to touchless)
            )
        }
    }

    fun generateAiResume(promptDetails: String, style: ResumeTemplateStyle) {
        if (promptDetails.isBlank()) {
            _resumeError.value = "Please enter your background, skills, or goals for Maya to build your resume."
            return
        }
        viewModelScope.launch {
            _resumeError.value = null
            _isGeneratingResume.value = true
            val result = aiRepo.generateStructuredResume(promptDetails, activeProfile.value, style)
            _isGeneratingResume.value = false
            result.onSuccess { generated ->
                _resumeDraft.value = generated
            }.onFailure { err ->
                _resumeError.value = err.localizedMessage ?: "Failed to generate resume"
            }
        }
    }

    fun setResumeDraft(draft: SavedResume?) {
        _resumeDraft.value = draft
    }

    fun saveResumeToCloud(resume: SavedResume) {
        viewModelScope.launch {
            val res = firestoreRepo.saveResume(currentUserId, resume)
            if (res.isSuccess) {
                _resumeDraft.value = null
                _actionEvents.tryEmit(MayaActionEvent.ShowBanner("Biodata / Resume saved to cloud"))
            } else {
                _resumeError.value = res.exceptionOrNull()?.localizedMessage ?: "Could not save resume"
            }
        }
    }

    fun deleteResume(resumeId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteResume(currentUserId, resumeId)
        }
    }

    fun markWhatsAppSeen(messageId: String) {
        WhatsAppInboxBus.markSeen(messageId)
    }

    fun generateWhatsAppQuickReplies(msg: WhatsAppIncomingMessage) {
        viewModelScope.launch {
            val res = aiRepo.generateQuickReplies(msg.sender, msg.text)
            res.onSuccess { list ->
                _quickRepliesMap.value = _quickRepliesMap.value + (msg.id to list)
            }.onFailure { err ->
                _actionEvents.tryEmit(MayaActionEvent.ShowBanner(err.localizedMessage ?: "Smart reply failed"))
            }
        }
    }

    fun onWhatsAppReplySent(success: Boolean, errorMsg: String? = null) {
        if (success) {
            _actionEvents.tryEmit(MayaActionEvent.ShowBanner("WhatsApp reply sent"))
        } else {
            _actionEvents.tryEmit(MayaActionEvent.ShowBanner(errorMsg ?: "Unable to send reply"))
        }
    }

    // --- 3D Avatar Creator, Face Tracking, Real-Time Voice, Memory & AI Story Controls ---

    fun setShow3DAvatarOnHud(showAvatar: Boolean) {
        _show3DAvatarOnHud.value = showAvatar
    }

    fun setRealtimeVoiceChatEnabled(enabled: Boolean) {
        _realtimeVoiceChatEnabled.value = enabled
        _actionEvents.tryEmit(
            MayaActionEvent.ShowBanner(
                if (enabled) "Real-Time Voice Chat ON — continuous hands-free replies active."
                else "Real-Time Voice Chat paused."
            )
        )
    }

    fun setFaceTrackingActive(active: Boolean) {
        if (active && _cameraGestureActive.value) {
            _cameraGestureActive.value = false
        }
        _faceTrackingActive.value = active
        if (!active) _faceTrackingPose.value = FaceTrackingPose()
    }

    fun updateFaceTrackingPose(pose: FaceTrackingPose) {
        _faceTrackingPose.value = pose
    }

    fun updateAvatarName(name: String) {
        _avatarConfig.value = _avatarConfig.value.copy(avatarName = name.take(36))
    }

    fun updateAvatarArchetype(archetype: AvatarArchetype) {
        _avatarConfig.value = _avatarConfig.value.copy(archetype = archetype)
    }

    fun updateAvatarHair(hair: AvatarHairStyle) {
        _avatarConfig.value = _avatarConfig.value.copy(hairStyle = hair)
    }

    fun updateAvatarOutfit(outfit: AvatarOutfitStyle) {
        _avatarConfig.value = _avatarConfig.value.copy(outfitStyle = outfit)
    }

    fun updateAvatarAccessory(accessory: AvatarAccessory) {
        _avatarConfig.value = _avatarConfig.value.copy(accessory = accessory)
    }

    fun updateAvatarAnimation(animation: AvatarAnimation) {
        _avatarConfig.value = _avatarConfig.value.copy(animation = animation)
    }

    fun updateAvatarExpression(expression: AvatarExpression) {
        _avatarConfig.value = _avatarConfig.value.copy(expression = expression)
    }

    fun updateAvatarRoom(room: RoomEnvironment) {
        _avatarConfig.value = _avatarConfig.value.copy(roomEnvironment = room)
    }

    fun updateAvatarPalette(primaryHex: String, secondaryHex: String, skinHex: String, hairHex: String, roomGlowHex: String) {
        _avatarConfig.value = _avatarConfig.value.copy(
            primaryHex = primaryHex,
            secondaryHex = secondaryHex,
            skinToneHex = skinHex,
            hairColorHex = hairHex,
            roomGlowHex = roomGlowHex
        )
    }

    fun updateVoiceChanger(preset: VoiceChangerPreset) {
        _avatarConfig.value = _avatarConfig.value.copy(voiceChanger = preset)
        _actionEvents.tryEmit(MayaActionEvent.ShowBanner("Voice Changer set to ${preset.label}"))
    }

    fun generateAvatarFromPhoto(bitmap: Bitmap) {
        if (!isOnlineNow()) {
            _actionEvents.tryEmit(MayaActionEvent.ShowBanner("Internet required for Gemini Vision Photo-to-3D Avatar analysis."))
            return
        }
        viewModelScope.launch {
            _isGeneratingAvatarFromPhoto.value = true
            val res = aiRepo.analyzePhotoFor3DAvatar(bitmap, _avatarConfig.value)
            _isGeneratingAvatarFromPhoto.value = false
            res.onSuccess { generated ->
                _avatarConfig.value = generated
                _actionEvents.tryEmit(
                    MayaActionEvent.ShowBanner("3D Avatar sculpted from photo: ${generated.avatarName}!")
                )
            }.onFailure { err ->
                _actionEvents.tryEmit(
                    MayaActionEvent.ShowBanner(err.localizedMessage ?: "Failed converting photo to 3D avatar.")
                )
            }
        }
    }

    fun toggleAutoRotate360() {
        val next = !_autoRotate360.value
        _autoRotate360.value = next
        _actionEvents.tryEmit(
            MayaActionEvent.ShowBanner(
                if (next) "360° Turntable Rotation active." else "360° Rotation paused — drag stage manually."
            )
        )
    }

    fun apply3DModelPreset(preset: Maya3DModelPreset) {
        _avatarConfig.value = preset.toAvatarConfig()
        _actionEvents.tryEmit(
            MayaActionEvent.ShowBanner("3D Model #${preset.number}: ${preset.title} loaded!")
        )
    }

    fun activateDanceMode() {
        val dancing = _avatarConfig.value.animation != AvatarAnimation.DANCE_GROOVE
        _avatarConfig.value = _avatarConfig.value.copy(
            animation = if (dancing) AvatarAnimation.DANCE_GROOVE else AvatarAnimation.IDLE_BREATHING,
            expression = if (dancing) AvatarExpression.EXCITED else AvatarExpression.HAPPY
        )
        _actionEvents.tryEmit(
            MayaActionEvent.ShowBanner(
                if (dancing) "Dance Animation ON!" else "Returned to Idle pose."
            )
        )
    }

    fun createAndShowcaseCurrentModel() {
        viewModelScope.launch {
            val savedId = creatorRepo.saveAvatar(_avatarConfig.value)
            val updated = _avatarConfig.value.copy(id = savedId)
            _avatarConfig.value = updated
            _actionEvents.tryEmit(
                MayaActionEvent.ShowBanner("Created & saved 3D model '${updated.avatarName}'!")
            )
            speakReply(
                "Hi! I am ${updated.avatarName}, wearing ${updated.outfitStyle.label} inside ${updated.roomEnvironment.label}. Ready to talk, chat, and dance!"
            )
        }
    }

    fun saveCurrentAvatar() {
        viewModelScope.launch {
            val savedId = creatorRepo.saveAvatar(_avatarConfig.value)
            _avatarConfig.value = _avatarConfig.value.copy(id = savedId)
            _actionEvents.tryEmit(MayaActionEvent.ShowBanner("Saved 3D Avatar '${_avatarConfig.value.avatarName}'!"))
        }
    }

    fun loadSavedAvatar(entity: SavedAvatarEntity) {
        _avatarConfig.value = entity.toConfig()
        _actionEvents.tryEmit(MayaActionEvent.ShowBanner("Loaded 3D Avatar '${entity.avatarName}'"))
    }

    fun deleteSavedAvatar(id: String) {
        viewModelScope.launch {
            creatorRepo.deleteAvatar(id)
        }
    }

    fun shareCurrentAvatar() {
        val c = _avatarConfig.value
        val summary = buildString {
            appendLine("Maya AI 3D Avatar Model: ${c.avatarName}")
            appendLine("Archetype: ${c.archetype.label} | Outfit: ${c.outfitStyle.label}")
            appendLine("Hair: ${c.hairStyle.label} | Accessory: ${c.accessory.label}")
            appendLine("3D Room: ${c.roomEnvironment.label} | Animation: ${c.animation.label}")
            appendLine("Voice Preset: ${c.voiceChanger.label}")
            appendLine("Colors: Primary ${c.primaryHex}, Accent ${c.secondaryHex}")
            appendLine("Launch Maya AI: ${deviceControl.getAppShareUrl()}")
        }
        deviceControl.shareText("Share Maya 3D Avatar — ${c.avatarName}", summary)
    }

    fun addManualMemory(category: String, text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            creatorRepo.addMemory(category, text, importance = 3)
            _actionEvents.tryEmit(MayaActionEvent.ShowBanner("Memory saved for future conversations."))
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            creatorRepo.deleteMemory(id)
        }
    }

    fun clearAllMemories() {
        viewModelScope.launch {
            creatorRepo.clearMemories()
        }
    }

    fun selectStoryGenre(genre: StoryGenre) {
        _storyGenre.value = genre
    }

    fun resetStory() {
        _storyText.value = ""
        _storyError.value = null
    }

    fun generateOrContinueStory(directionPrompt: String, speakAloud: Boolean = true) {
        if (!isOnlineNow()) {
            _storyError.value = "Internet required to stream new AI Story chapters."
            return
        }
        if (_isGeneratingStory.value) return
        viewModelScope.launch {
            _storyError.value = null
            _isGeneratingStory.value = true
            _avatarConfig.value = _avatarConfig.value.copy(
                animation = AvatarAnimation.STORY_TELLER,
                expression = AvatarExpression.STORYTELLER
            )
            val existing = _storyText.value
            val memories = creatorRepo.getTopMemories()
            var latestSegment = ""
            try {
                aiRepo.streamInteractiveStory(
                    genre = _storyGenre.value,
                    directionPrompt = directionPrompt,
                    storySoFar = existing,
                    voiceLanguage = selectedVoiceLanguage.value,
                    memories = memories
                ).collect { accumulated ->
                    latestSegment = accumulated
                    _storyText.value = if (existing.isBlank()) accumulated else "$existing\n\n$accumulated"
                }
                _isGeneratingStory.value = false
                if (speakAloud && latestSegment.isNotBlank()) {
                    speakReply(latestSegment)
                }
            } catch (e: CancellationException) {
                _isGeneratingStory.value = false
                throw e
            } catch (e: Exception) {
                _isGeneratingStory.value = false
                _storyError.value = e.localizedMessage ?: "Unable to generate story."
            }
        }
    }
}
