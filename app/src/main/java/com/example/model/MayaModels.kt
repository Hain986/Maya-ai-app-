package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

enum class MayaEmotionMode(val label: String, val badge: String) {
    JARVIS_TACTICAL("Jarvis Tactical", "TACTICAL"),
    COMPANION_SWEET("Sweet Companion", "CARING"),
    COMPANION_ANGRY("Angry Companion", "ANGRY"),
    PLAYFUL_WITTY("Playful Witty", "PLAYFUL");

    companion object {
        fun fromRaw(raw: String?): MayaEmotionMode =
            entries.firstOrNull { it.name == raw } ?: JARVIS_TACTICAL
    }
}

enum class VoiceToneMode(val label: String, val pitch: Float, val speechRate: Float) {
    AUTO("Adaptive", 1.04f, 1.03f),
    FORMAL("Formal", 0.94f, 0.98f),
    CASUAL("Casual", 1.06f, 1.05f),
    PLAYFUL("Playful", 1.15f, 1.10f);

    companion object {
        fun fromRaw(raw: String?): VoiceToneMode =
            entries.firstOrNull { it.name == raw } ?: AUTO
    }
}

enum class VoiceLanguage(
    val label: String,
    val nativeName: String,
    val localeTag: String
) {
    AUTO("Auto Detect", "Auto (15 Langs)", "hi-IN"),
    ENGLISH("English", "English", "en-US"),
    HINDI("Hindi", "हिन्दी", "hi-IN"),
    BENGALI("Bengali", "বাংলা", "bn-IN"),
    MARATHI("Marathi", "मराठी", "mr-IN"),
    TELUGU("Telugu", "తెలుగు", "te-IN"),
    TAMIL("Tamil", "தமிழ்", "ta-IN"),
    GUJARATI("Gujarati", "ગુજરાતી", "gu-IN"),
    URDU("Urdu", "اردو", "ur-IN"),
    KANNADA("Kannada", "ಕನ್ನಡ", "kn-IN"),
    MALAYALAM("Malayalam", "മലയാളം", "ml-IN"),
    PUNJABI("Punjabi", "ਪੰਜਾਬੀ", "pa-IN"),
    SPANISH("Spanish", "Español", "es-ES"),
    FRENCH("French", "Français", "fr-FR"),
    ARABIC("Arabic", "العربية", "ar-SA"),
    JAPANESE("Japanese", "日本語", "ja-JP");

    companion object {
        val fifteenLanguages: List<VoiceLanguage>
            get() = entries.filter { it != AUTO }

        fun fromRaw(raw: String?): VoiceLanguage =
            entries.firstOrNull { it.name == raw } ?: AUTO
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Commander",
    val bio: String = "",
    val roleTitle: String = "",
    val favouriteSong: String = "",
    val favouriteArtist: String = "",
    val favouriteSongUrl: String = "",
    val instagramUrl: String = "",
    val youtubeUrl: String = "",
    val githubUrl: String = "",
    val linkedinUrl: String = "",
    val twitterUrl: String = "",
    val websiteUrl: String = "",
    val selectedThemeId: String = "arc_reactor",
    val customPrimaryHex: String = "#00E5FF",
    val customSecondaryHex: String = "#7C4DFF",
    val customBackgroundHex: String = "#060B18",
    val emotionMode: String = MayaEmotionMode.JARVIS_TACTICAL.name,
    val voiceTone: String = VoiceToneMode.AUTO.name,
    val voiceLanguage: String = VoiceLanguage.AUTO.name,
    val appAccessEnabled: Boolean = true,
    val faceLockEnabled: Boolean = false,
    val voiceAutoSpeak: Boolean = true,
    val touchlessMode: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> {
        val safeName = displayName.trim().ifBlank { "Commander" }.take(60)
        return mapOf(
            "userId" to uid,
            "displayName" to safeName,
            "bio" to bio.trim().take(300),
            "roleTitle" to roleTitle.trim().take(80),
            "favouriteSong" to favouriteSong.trim().take(120),
            "favouriteArtist" to favouriteArtist.trim().take(100),
            "favouriteSongUrl" to favouriteSongUrl.trim().take(300),
            "instagramUrl" to instagramUrl.trim().take(200),
            "youtubeUrl" to youtubeUrl.trim().take(200),
            "githubUrl" to githubUrl.trim().take(200),
            "linkedinUrl" to linkedinUrl.trim().take(200),
            "twitterUrl" to twitterUrl.trim().take(200),
            "websiteUrl" to websiteUrl.trim().take(200),
            "selectedThemeId" to selectedThemeId.trim().ifBlank { "arc_reactor" }.take(50),
            "customPrimaryHex" to customPrimaryHex.trim().take(12),
            "customSecondaryHex" to customSecondaryHex.trim().take(12),
            "customBackgroundHex" to customBackgroundHex.trim().take(12),
            "emotionMode" to MayaEmotionMode.fromRaw(emotionMode).name,
            "voiceTone" to VoiceToneMode.fromRaw(voiceTone).name,
            "voiceLanguage" to VoiceLanguage.fromRaw(voiceLanguage).name,
            "appAccessEnabled" to appAccessEnabled,
            "faceLockEnabled" to faceLockEnabled,
            "voiceAutoSpeak" to voiceAutoSpeak,
            "touchlessMode" to touchlessMode,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }
}

enum class ResumeTemplateStyle {
    MODERN_TECH,
    EXECUTIVE,
    BIODATA;

    companion object {
        fun fromRaw(raw: String?): ResumeTemplateStyle =
            entries.firstOrNull { it.name == raw } ?: MODERN_TECH
    }
}

@Keep
@IgnoreExtraProperties
data class SavedResume(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val headline: String = "",
    val summary: String = "",
    val skills: List<String> = emptyList(),
    val experience: String = "",
    val education: String = "",
    val contactInfo: String = "",
    val templateStyle: String = ResumeTemplateStyle.MODERN_TECH.name,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(uid: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "fullName" to fullName.trim().ifBlank { "Unnamed Profile" }.take(80),
        "headline" to headline.trim().take(140),
        "summary" to summary.trim().take(2000),
        "skills" to skills.map { it.trim() }.filter { it.isNotEmpty() }.take(30),
        "experience" to experience.trim().take(4000),
        "education" to education.trim().take(2000),
        "contactInfo" to contactInfo.trim().take(500),
        "templateStyle" to ResumeTemplateStyle.fromRaw(templateStyle).name,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

enum class ChatSender {
    USER,
    MAYA;

    companion object {
        fun fromRaw(raw: String?): ChatSender =
            entries.firstOrNull { it.name == raw } ?: MAYA
    }
}

enum class AssistantMode(val label: String) {
    GENERAL("General AI"),
    VOICE("Voice HUD"),
    CODING("Coding Lab"),
    SOCIAL("Insta & Social");

    companion object {
        fun fromRaw(raw: String?): AssistantMode =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

object MayaReactions {
    val QUICK_EMOJIS = listOf("❤️", "👍", "😂", "🔥", "🤯", "🙏")
    val ALL_EMOJIS = listOf(
        "❤️", "👍", "😂", "🔥", "🤯", "🙏",
        "😍", "🤩", "🥳", "👏", "💡", "⚡",
        "✨", "💯", "🤔", "😢", "😡", "🫡"
    )
    const val MAX_REACTIONS_PER_MESSAGE = 8
}

@Keep
@IgnoreExtraProperties
data class ChatMessageItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = ChatSender.MAYA.name,
    val mode: String = AssistantMode.GENERAL.name,
    val content: String = "",
    val reactions: List<String> = emptyList(),
    val createdAt: Timestamp? = null
)

data class NetworkTelemetry(
    val localIpv4: String = "Unavailable",
    val localIpv6: String = "Unavailable",
    val publicIp: String = "Checking…",
    val transportType: String = "Unknown",
    val isConnected: Boolean = false
)

data class LiveLocationState(
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Float? = null,
    val altitudeMeters: Double? = null,
    val provider: String = "GPS/Fused",
    val statusMessage: String = "Tap Refresh to lock GPS coordinates",
    val updatedAtMillis: Long = 0L
)

data class DevicePermissionStatus(
    val micGranted: Boolean = false,
    val cameraGranted: Boolean = false,
    val locationGranted: Boolean = false,
    val notificationsGranted: Boolean = false,
    val notificationListenerEnabled: Boolean = false,
    val accessibilityScrollEnabled: Boolean = false,
    val screenShareActive: Boolean = false,
    val torchAvailable: Boolean = false,
    val torchEnabled: Boolean = false
)

data class BatteryTelemetry(
    val levelPercent: Int = 100,
    val isCharging: Boolean = false,
    val isPowerSaveMode: Boolean = false,
    val isLowPower: Boolean = false,
    val temperatureCelsius: Float = 0f
)

