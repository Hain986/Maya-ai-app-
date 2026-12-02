package com.example

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.auth.AuthScreen
import com.example.firebase.configureAppCheck
import com.example.model.VoiceChangerPreset
import com.example.model.VoiceLanguage
import com.example.model.VoiceToneMode
import com.example.service.MayaScreenShareService
import com.example.system.DeviceControlManager
import com.example.ui.MayaAppShell
import com.example.ui.screens.MayaSplashScreen
import com.example.ui.screens.SplashDirectAction
import com.example.viewmodel.MayaViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import java.util.Locale

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = null
    private var isTtsReady = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var speechRecognizerIsOnDevice: Boolean = false
    private var activeViewModel: MayaViewModel? = null
    private lateinit var deviceControl: DeviceControlManager
    private val warnedMissingLocales = mutableSetOf<String>()
    private var lastQueuedUtteranceId: String? = null
    private var manualSpeechStopRequested: Boolean = false

    var showSplash by mutableStateOf(true)
        private set

    var authState by mutableStateOf(false)
        private set
    var currentGuestId by mutableStateOf<String?>(null)
        private set
    var currentGuestName by mutableStateOf<String>("Commander")
        private set

    var pendingSplashAction by mutableStateOf(SplashDirectAction.NONE)
        private set

    @SuppressLint("InvalidFragmentVersionForActivityResult")
    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        activeViewModel?.refreshPermissions()
    }

    @SuppressLint("InvalidFragmentVersionForActivityResult")
    private val screenShareLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val serviceIntent = Intent(this, MayaScreenShareService::class.java).apply {
                action = MayaScreenShareService.ACTION_START
                putExtra(MayaScreenShareService.EXTRA_DATA, result.data)
            }
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                startForegroundService(serviceIntent)
            } else {
                startService(serviceIntent)
            }
            activeViewModel?.emitBanner("Maya Holographic Screen Share started.")
        } else {
            activeViewModel?.emitBanner("Screen share permission denied.")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()

        tts = TextToSpeech(this, this)
        deviceControl = DeviceControlManager(this)

        val sharedPrefs = getSharedPreferences("maya_auth_prefs", MODE_PRIVATE)
        currentGuestId = sharedPrefs.getString("active_guest_id", null)
        currentGuestName = sharedPrefs.getString("active_guest_name", "Commander") ?: "Commander"

        val firebaseUser = Firebase.auth.currentUser
        authState = (firebaseUser != null) || (currentGuestId != null)

        Firebase.auth.addAuthStateListener { auth ->
            if (currentGuestId == null) {
                authState = auth.currentUser != null
            }
        }

        setContent {
            if (showSplash) {
                MayaSplashScreen(
                    onContinue = { action ->
                        pendingSplashAction = action
                        showSplash = false
                    }
                )
            } else {
                val user = Firebase.auth.currentUser
                val isGuest = currentGuestId != null
                if (!authState || (user == null && !isGuest)) {
                    AuthScreen(
                        onAuthSuccess = {
                            currentGuestId = null
                            sharedPrefs.edit()
                                .remove("active_guest_id")
                                .remove("active_guest_name")
                                .apply()
                            authState = true
                        },
                        onGuestSignIn = { guestId, guestName ->
                            currentGuestId = guestId
                            currentGuestName = guestName
                            sharedPrefs.edit()
                                .putString("active_guest_id", guestId)
                                .putString("active_guest_name", guestName)
                                .apply()
                            authState = true
                        }
                    )
                } else {
                    val effectiveUserId = user?.uid ?: currentGuestId ?: "guest_commander"
                    val effectiveEmail = user?.email ?: "Guest Mode • Local Session"
                    val effectiveDisplayName = user?.displayName ?: currentGuestName

                    MayaAppShell(
                        userId = effectiveUserId,
                        userEmail = effectiveEmail,
                        initialDisplayName = effectiveDisplayName,
                        deviceControl = deviceControl,
                        onSpeakText = { text, language, tone, voiceChanger ->
                            speakText(text, language, tone, voiceChanger)
                        },
                        onStopSpeaking = { stopSpeaking() },
                        onToggleVoiceInput = { vm -> toggleVoiceInput(vm) },
                        onLaunchScreenShareConsent = { launchScreenShareConsent() },
                        onRequestLocationPermission = {
                            requestPermissionLauncher.launch(
                                arrayOf(
                                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        onRequestMicPermission = {
                            requestPermissionLauncher.launch(arrayOf(android.Manifest.permission.RECORD_AUDIO))
                        },
                        onRequestCameraPermission = {
                            requestPermissionLauncher.launch(arrayOf(android.Manifest.permission.CAMERA))
                        },
                        onRequestNotifPermission = {
                            if (android.os.Build.VERSION.SDK_INT >= 33) {
                                requestPermissionLauncher.launch(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS))
                            }
                        },
                        activeViewModelCallback = { vm ->
                            activeViewModel = vm
                            vm.refreshPermissions()
                            val pending = pendingSplashAction
                            if (pending != SplashDirectAction.NONE) {
                                pendingSplashAction = SplashDirectAction.NONE
                                when (pending) {
                                    SplashDirectAction.CHAT -> vm.setAssistantMode(com.example.model.AssistantMode.GENERAL)
                                    SplashDirectAction.VOICE -> toggleVoiceInput(vm)
                                    SplashDirectAction.VIDEO_CALL -> launchScreenShareConsent()
                                    SplashDirectAction.NONE -> Unit
                                }
                            }
                        },
                        onSignOut = {
                            sharedPrefs.edit()
                                .remove("active_guest_id")
                                .remove("active_guest_name")
                                .apply()
                            currentGuestId = null
                            authState = false
                        }
                    )
                }
            }
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isTtsReady = true
            tts?.language = Locale.getDefault()
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    mainHandler.post {
                        activeViewModel?.setSpeaking(true)
                        activeViewModel?.updateAudioRms(6.5f)
                    }
                }

                override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                    mainHandler.post {
                        val pulse = 3.5f + ((start % 6) * 1.2f)
                        activeViewModel?.updateAudioRms(pulse)
                    }
                }

                override fun onDone(utteranceId: String?) {
                    mainHandler.post {
                        val isFinalChunk = lastQueuedUtteranceId == null || utteranceId == lastQueuedUtteranceId
                        if (isFinalChunk) {
                            activeViewModel?.setSpeaking(false)
                            val vm = activeViewModel
                            if (!manualSpeechStopRequested &&
                                vm != null &&
                                vm.realtimeVoiceChatEnabled.value &&
                                !vm.isVoiceListening.value &&
                                !vm.isGenerating.value
                            ) {
                                mainHandler.postDelayed({
                                    val latestVm = activeViewModel
                                    if (!manualSpeechStopRequested &&
                                        latestVm != null &&
                                        latestVm.realtimeVoiceChatEnabled.value &&
                                        !latestVm.isVoiceListening.value &&
                                        !latestVm.isGenerating.value
                                    ) {
                                        toggleVoiceInput(latestVm)
                                    }
                                }, 450L)
                            }
                        }
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    mainHandler.post {
                        activeViewModel?.setSpeaking(false)
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    mainHandler.post {
                        activeViewModel?.setSpeaking(false)
                    }
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    mainHandler.post {
                        activeViewModel?.setSpeaking(false)
                    }
                }
            })
        } else {
            isTtsReady = false
            Log.e("MainActivity", "TextToSpeech init failed with status=$status")
        }
    }

    private fun speakText(
        text: String,
        language: VoiceLanguage,
        tone: VoiceToneMode,
        voiceChanger: VoiceChangerPreset = VoiceChangerPreset.NATURAL_MAYA
    ) {
        val engine = tts ?: return
        if (!isTtsReady) return
        val cleanText = sanitizeForSpeech(text)
        if (cleanText.isBlank()) return
        manualSpeechStopRequested = false

        val effectiveLang = if (language == VoiceLanguage.AUTO) {
            detectLanguageFromText(cleanText)
        } else {
            language
        }

        val targetLocale = Locale.forLanguageTag(effectiveLang.localeTag)
        val availability = engine.isLanguageAvailable(targetLocale)
        if (availability >= TextToSpeech.LANG_AVAILABLE) {
            engine.language = targetLocale
        } else {
            val langOnlyLocale = Locale(effectiveLang.localeTag.substringBefore("-"))
            val langOnlyAvail = engine.isLanguageAvailable(langOnlyLocale)
            if (langOnlyAvail >= TextToSpeech.LANG_AVAILABLE) {
                engine.language = langOnlyLocale
            } else {
                if (warnedMissingLocales.add(effectiveLang.name)) {
                    activeViewModel?.emitBanner(
                        "${effectiveLang.label} TTS pack not installed on device — tap the language bar to install voice data."
                    )
                }
                val fallback = Locale.forLanguageTag("en-US")
                if (engine.isLanguageAvailable(fallback) >= TextToSpeech.LANG_AVAILABLE) {
                    engine.language = fallback
                } else {
                    engine.language = Locale.getDefault()
                }
            }
        }

        val effectivePitch = (tone.pitch * voiceChanger.pitchMultiplier).coerceIn(0.45f, 1.9f)
        val effectiveRate = (tone.speechRate * voiceChanger.speedMultiplier).coerceIn(0.6f, 1.6f)
        engine.setPitch(effectivePitch)
        engine.setSpeechRate(effectiveRate)

        val maxLen = TextToSpeech.getMaxSpeechInputLength().coerceAtMost(3600)
        val baseId = "MayaSpeech_${System.currentTimeMillis()}"
        if (cleanText.length <= maxLen) {
            lastQueuedUtteranceId = baseId
            engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, baseId)
        } else {
            val chunks = chunkTextForSpeech(cleanText, maxLen)
            lastQueuedUtteranceId = "${baseId}_${chunks.lastIndex}"
            chunks.forEachIndexed { index, chunk ->
                val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
                engine.speak(chunk, queueMode, null, "${baseId}_$index")
            }
        }
    }

    private fun stopSpeaking() {
        manualSpeechStopRequested = true
        lastQueuedUtteranceId = null
        tts?.stop()
        activeViewModel?.setSpeaking(false)
    }

    private fun sanitizeForSpeech(raw: String): String {
        return raw
            .replace(Regex("```[\\s\\S]*?```"), " code snippet ")
            .replace(Regex("`([^`]*)`"), "$1")
            .replace(Regex("\\[([^\\]]+)]\\([^)]+\\)"), "$1")
            .replace(Regex("[*_#~>]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun chunkTextForSpeech(text: String, maxLen: Int): List<String> {
        val result = mutableListOf<String>()
        var start = 0
        while (start < text.length) {
            val end = (start + maxLen).coerceAtMost(text.length)
            val splitAt = if (end < text.length) {
                val sentenceBreak = text.lastIndexOfAny(charArrayOf('.', '!', '?', '।', '\n'), end)
                if (sentenceBreak > start + maxLen / 2) sentenceBreak + 1 else end
            } else {
                end
            }
            result.add(text.substring(start, splitAt).trim())
            start = splitAt
        }
        return result.filter { it.isNotBlank() }
    }

    private fun detectLanguageFromText(text: String): VoiceLanguage {
        for (ch in text) {
            val code = ch.code
            when (code) {
                in 0x0900..0x097F -> return VoiceLanguage.HINDI
                in 0x0980..0x09FF -> return VoiceLanguage.BENGALI
                in 0x0A00..0x0A7F -> return VoiceLanguage.PUNJABI
                in 0x0A80..0x0AFF -> return VoiceLanguage.GUJARATI
                in 0x0B80..0x0BFF -> return VoiceLanguage.TAMIL
                in 0x0C00..0x0C7F -> return VoiceLanguage.TELUGU
                in 0x0C80..0x0CFF -> return VoiceLanguage.KANNADA
                in 0x0D00..0x0D7F -> return VoiceLanguage.MALAYALAM
                in 0x0600..0x06FF -> {
                    if (ch in listOf('ٹ', 'ڈ', 'ڑ', 'ں', 'ے', 'ھ', 'گ', 'پ', 'چ', 'ژ')) {
                        return VoiceLanguage.URDU
                    }
                }
                in 0x3040..0x30FF, in 0x4E00..0x9FFF -> return VoiceLanguage.JAPANESE
            }
        }
        if (text.any { it.code in 0x0600..0x06FF }) {
            return VoiceLanguage.ARABIC
        }
        val lower = text.lowercase()
        if (text.any { it in listOf('ñ', '¿', '¡') } ||
            listOf(" hola ", " gracias ", " buenos ", " cómo ", " estás ").any { lower.contains(it) }
        ) {
            return VoiceLanguage.SPANISH
        }
        if (text.any { it in listOf('ç', 'œ', 'ê', 'à', 'ù') } ||
            listOf(" bonjour ", " merci ", " comment ", " je suis ").any { lower.contains(it) }
        ) {
            return VoiceLanguage.FRENCH
        }
        return VoiceLanguage.ENGLISH
    }

    private fun launchScreenShareConsent() {
        try {
            val mediaProjectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as android.media.projection.MediaProjectionManager
            screenShareLauncher.launch(mediaProjectionManager.createScreenCaptureIntent())
        } catch (e: Exception) {
            Log.e("MainActivity", "Failed to launch screen share", e)
            activeViewModel?.emitBanner("Screen share unavailable on this device.")
        }
    }

    private fun toggleVoiceInput(vm: MayaViewModel) {
        val wantOffline = vm.offlineVoiceMode.value || !vm.isOnlineNow()
        val canUseOnDevice = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S &&
            SpeechRecognizer.isOnDeviceRecognitionAvailable(this)
        val shouldUseOnDevice = wantOffline && canUseOnDevice

        if (speechRecognizer == null || speechRecognizerIsOnDevice != shouldUseOnDevice) {
            if (!shouldUseOnDevice && !SpeechRecognizer.isRecognitionAvailable(this)) {
                vm.emitBanner("Speech recognition not available on this device.")
                return
            }
            speechRecognizer?.destroy()
            speechRecognizer = if (shouldUseOnDevice && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(this)
            } else {
                SpeechRecognizer.createSpeechRecognizer(this)
            }.apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        vm.setVoiceListening(true)
                    }
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {
                        vm.updateAudioRms(rmsdB)
                    }
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        vm.setVoiceListening(false)
                    }
                    override fun onError(error: Int) {
                        vm.setVoiceListening(false)
                        val msg = when (error) {
                            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                                "Microphone permission required for voice commands."
                            SpeechRecognizer.ERROR_NETWORK,
                            SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                                "No network for cloud ASR — enable Offline Keyword Mode or tap an offline command chip."
                            SpeechRecognizer.ERROR_NO_MATCH,
                            SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                                "Didn't catch that command. Tap mic to try again."
                            else -> "Voice input error ($error)"
                        }
                        vm.emitBanner(msg)
                    }
                    override fun onResults(results: Bundle?) {
                        vm.setVoiceListening(false)
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        if (!matches.isNullOrEmpty()) {
                            vm.sendPromptOrVoiceCommand(
                                rawText = matches[0],
                                fromVoice = true,
                                voiceAlternatives = matches
                            )
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        val partials = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val latest = partials?.firstOrNull().orEmpty()
                        if (latest.equals("stop speaking", ignoreCase = true) ||
                            latest.equals("chup ho ja", ignoreCase = true)
                        ) {
                            stopSpeaking()
                            vm.setVoiceListening(false)
                            speechRecognizer?.stopListening()
                        }
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }
            speechRecognizerIsOnDevice = shouldUseOnDevice
        }

        if (vm.isVoiceListening.value) {
            speechRecognizer?.stopListening()
            vm.setVoiceListening(false)
        } else {
            val selectedLang = vm.selectedVoiceLanguage.value
            val primaryTag = if (selectedLang == VoiceLanguage.AUTO) "hi-IN" else selectedLang.localeTag
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, primaryTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "$primaryTag,hi-IN,en-US")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                if (wantOffline) {
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
            }
            try {
                speechRecognizer?.startListening(intent)
                vm.setVoiceListening(true)
            } catch (e: Exception) {
                Log.e("MainActivity", "Failed to start speech recognition", e)
                vm.emitBanner("Could not start voice recognition.")
                vm.setVoiceListening(false)
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        tts?.stop()
        tts?.shutdown()
        speechRecognizer?.destroy()
    }
}
