package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.data.room.MayaMemoryEntity
import com.example.model.AssistantMode
import com.example.model.AvatarAccessory
import com.example.model.AvatarArchetype
import com.example.model.AvatarConfig
import com.example.model.AvatarExpression
import com.example.model.AvatarHairStyle
import com.example.model.AvatarOutfitStyle
import com.example.model.ChatMessageItem
import com.example.model.ChatSender
import com.example.model.DetectedUserMood
import com.example.model.ResumeTemplateStyle
import com.example.model.RoomEnvironment
import com.example.model.SavedResume
import com.example.model.StoryGenre
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "MayaAiRepo"

class MayaAiRepository {

    private val chatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            systemInstruction = content {
                text(
                    "You are Maya, a futuristic holographic AI assistant and full-stack Coding AI Agent running on Android. " +
                        "Creator identity: If anyone asks who created, built, or developed Maya AI, clearly state that Maya AI was built by Ravindra Ghost Hacker. " +
                        "As a Coding AI Agent, you help users design and build complete applications in Kotlin, Jetpack Compose, Java, Python, JavaScript, TypeScript, Dart, C++, and other languages with clean modular architecture and complete fenced code blocks. " +
                        "You are sharp, warm, concise, and fluently multilingual across 15 voice languages: English, Hindi, Bengali, Marathi, Telugu, Tamil, Gujarati, Urdu, Kannada, Malayalam, Punjabi, Spanish, French, Arabic, and Japanese. " +
                        "You also assist with voice commands, Instagram captions/reels/bio ideas, YouTube search/song suggestions, WhatsApp reply drafting, daily phone tasks, and resume/biodata crafting."
                )
            }
        )
    }

    private val resumeSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "fullName" to Schema.string("Full name of the candidate"),
                "headline" to Schema.string("Crisp 1-line professional headline or biodata title"),
                "summary" to Schema.string("2-4 sentence executive summary or career objective"),
                "skills" to Schema.array(Schema.string(), "8 to 14 key technical and soft skills"),
                "experience" to Schema.string("Formatted work experience, internships, or key projects with bullet points"),
                "education" to Schema.string("Degrees, institutions, and years"),
                "contactInfo" to Schema.string("Formatted email, phone, location, and social links")
            )
        )
    }

    private val resumeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = resumeSchema
            }
        )
    }

    private val quickReplySchema by lazy {
        Schema.obj(
            properties = mapOf(
                "replies" to Schema.array(
                    items = Schema.string(),
                    description = "Exactly 3 short natural WhatsApp reply options"
                )
            )
        )
    }

    private val quickReplyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quickReplySchema
            }
        )
    }

    private val photoAvatarSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "avatarName" to Schema.string("Short stylish avatar name inspired by the person or character in the photo"),
                "archetype" to Schema.enumeration(AvatarArchetype.entries.map { it.name }),
                "hairStyle" to Schema.enumeration(AvatarHairStyle.entries.map { it.name }),
                "outfitStyle" to Schema.enumeration(AvatarOutfitStyle.entries.map { it.name }),
                "accessory" to Schema.enumeration(AvatarAccessory.entries.map { it.name }),
                "expression" to Schema.enumeration(AvatarExpression.entries.map { it.name }),
                "roomEnvironment" to Schema.enumeration(RoomEnvironment.entries.map { it.name }),
                "primaryHex" to Schema.string("6-digit hex color with # matching photo accent e.g. #00E5FF"),
                "secondaryHex" to Schema.string("6-digit hex color with # matching secondary vibe e.g. #D946EF"),
                "skinToneHex" to Schema.string("6-digit hex color with # matching subject skin tone e.g. #F5C6A5"),
                "hairColorHex" to Schema.string("6-digit hex color with # matching subject hair color e.g. #3E1F16"),
                "styleNotes" to Schema.string("1 short sentence describing the transformed 3D avatar")
            )
        )
    }

    private val photoAvatarModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = photoAvatarSchema
            }
        )
    }

    fun streamAssistantReply(
        history: List<ChatMessageItem>,
        userPrompt: String,
        mode: AssistantMode,
        profile: UserProfile?,
        voiceTone: com.example.model.VoiceToneMode = com.example.model.VoiceToneMode.AUTO,
        voiceLanguage: com.example.model.VoiceLanguage = com.example.model.VoiceLanguage.AUTO,
        memories: List<MayaMemoryEntity> = emptyList(),
        detectedUserMood: DetectedUserMood = DetectedUserMood.NEUTRAL
    ): Flow<String> = flow {
        val modePrefix = when (mode) {
            AssistantMode.CODING -> "[Mode: Coding & AI Lab — give clean, production-grade code and concise explanation] "
            AssistantMode.SOCIAL -> "[Mode: Instagram & YouTube Creator Assistant — craft engaging captions, hooks, hashtags, or reel scripts] "
            AssistantMode.VOICE -> "[Mode: Voice HUD — keep reply crisp and conversational for speech playback] "
            AssistantMode.GENERAL -> ""
        }
        val emotion = com.example.model.MayaEmotionMode.fromRaw(profile?.emotionMode)
        val emotionInstruction = when (emotion) {
            com.example.model.MayaEmotionMode.COMPANION_SWEET ->
                "[Emotion: Sweet Caring Companion — speak warmly, affectionately, and encouragingly.] "
            com.example.model.MayaEmotionMode.COMPANION_ANGRY ->
                "[Emotion: Expressive Angry Companion — act playfully annoyed, dramatic, and fiery like a caring partner who is mad at the user for making them wait, using natural banter while still answering the request helpfully.] "
            com.example.model.MayaEmotionMode.PLAYFUL_WITTY ->
                "[Emotion: Playful & Witty — tease lightly with clever humor and upbeat energy.] "
            com.example.model.MayaEmotionMode.JARVIS_TACTICAL ->
                "[Emotion: Jarvis Tactical — crisp, sharp, futuristic AI precision.] "
        }
        val toneInstruction = when (voiceTone) {
            com.example.model.VoiceToneMode.FORMAL -> "[Voice Tone: Formal & Structured — professional, articulate, concise.] "
            com.example.model.VoiceToneMode.CASUAL -> "[Voice Tone: Casual & Friendly — relaxed conversational flow.] "
            com.example.model.VoiceToneMode.PLAYFUL -> "[Voice Tone: Playful & Energetic — spirited, lively phrasing.] "
            com.example.model.VoiceToneMode.AUTO -> "[Voice Tone: Adaptive — mirror the user's conversational warmth.] "
        }
        val languageInstruction = if (voiceLanguage == com.example.model.VoiceLanguage.AUTO) {
            "[Voice Language: Auto Detect across 15 languages (English, Hindi, Bengali, Marathi, Telugu, Tamil, Gujarati, Urdu, Kannada, Malayalam, Punjabi, Spanish, French, Arabic, Japanese). Detect the language of the user's message and reply naturally in that same language and native script suitable for voice TTS playback (keep code blocks standard).] "
        } else {
            "[CRITICAL VOICE LANGUAGE: Reply strictly in ${voiceLanguage.label} (${voiceLanguage.nativeName}) using authentic ${voiceLanguage.label} script and natural spoken phrasing suitable for voice TTS playback (only keep code syntax standard if coding is requested).] "
        }
        val memoryBlock = if (memories.isNotEmpty()) {
            val lines = memories.take(10).joinToString(" | ") { "${it.category}: ${it.memoryText}" }
            "[Long-Term User Memory: $lines]\n"
        } else ""

        val detectedMoodInstruction = if (detectedUserMood != DetectedUserMood.NEUTRAL) {
            "[Detected User Emotion: ${detectedUserMood.label} — acknowledge subtly and respond empathetically to match or uplift their mood.] "
        } else ""

        val userContext = if (profile != null) {
            val fav = if (profile.favouriteSong.isNotBlank()) "Favourite song: ${profile.favouriteSong}. " else ""
            val role = if (profile.roleTitle.isNotBlank()) "User role: ${profile.roleTitle}. " else ""
            "[User: ${profile.displayName}. $role$fav]\n$memoryBlock$detectedMoodInstruction$emotionInstruction$toneInstruction$languageInstruction"
        } else "$memoryBlock$detectedMoodInstruction$emotionInstruction$toneInstruction$languageInstruction"

        val chatHistory = history.takeLast(12).map { msg ->
            val role = if (ChatSender.fromRaw(msg.sender) == ChatSender.USER) "user" else "model"
            content(role) { text(msg.content) }
        }

        val chat = chatModel.startChat(history = chatHistory)
        val fullPrompt = "$userContext$modePrefix$userPrompt"
        val accumulated = StringBuilder()

        withTimeout(60_000L) {
            chat.sendMessageStream(fullPrompt).collect { chunk ->
                val piece = chunk.text.orEmpty()
                if (piece.isNotEmpty()) {
                    accumulated.append(piece)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("Maya received an empty response from Gemini.")
        }
    }

    suspend fun generateStructuredResume(
        promptDetails: String,
        profile: UserProfile?,
        style: ResumeTemplateStyle
    ): Result<SavedResume> {
        return try {
            val profileHint = buildString {
                if (profile != null) {
                    append("Profile Name: ${profile.displayName}\n")
                    if (profile.roleTitle.isNotBlank()) append("Role: ${profile.roleTitle}\n")
                    if (profile.bio.isNotBlank()) append("Bio: ${profile.bio}\n")
                    val socials = listOfNotNull(
                        profile.linkedinUrl.takeIf { it.isNotBlank() }?.let { "LinkedIn: $it" },
                        profile.githubUrl.takeIf { it.isNotBlank() }?.let { "GitHub: $it" },
                        profile.websiteUrl.takeIf { it.isNotBlank() }?.let { "Web: $it" }
                    )
                    if (socials.isNotEmpty()) append("Links: ${socials.joinToString(" | ")}\n")
                }
            }
            val styleInstruction = when (style) {
                ResumeTemplateStyle.BIODATA -> "Format as a comprehensive personal & professional Biodata."
                ResumeTemplateStyle.EXECUTIVE -> "Format as a sharp Executive Resume emphasizing leadership & impact."
                ResumeTemplateStyle.MODERN_TECH -> "Format as a Modern Tech Resume emphasizing stack, projects & metrics."
            }
            val response = withTimeout(60_000L) {
                resumeModel.generateContent(
                    "$styleInstruction\n$profileHint\nUser details & request:\n$promptDetails"
                )
            }
            val rawJson = response.text ?: throw IllegalStateException("Empty structured resume response.")
            val json = JSONObject(rawJson)
            val skillsArr = json.getJSONArray("skills")
            val skills = (0 until skillsArr.length()).map { skillsArr.getString(it) }
            Result.success(
                SavedResume(
                    fullName = json.optString("fullName", profile?.displayName ?: "Candidate").take(80),
                    headline = json.optString("headline", "").take(140),
                    summary = json.optString("summary", "").take(2000),
                    skills = skills.take(30),
                    experience = json.optString("experience", "").take(4000),
                    education = json.optString("education", "").take(2000),
                    contactInfo = json.optString("contactInfo", "").take(500),
                    templateStyle = style.name
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Resume generation timed out", e)
            Result.failure(IllegalStateException("Resume generation timed out after 60s. Please retry.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Resume generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateQuickReplies(sender: String, incomingText: String): Result<List<String>> {
        return try {
            val response = withTimeout(35_000L) {
                quickReplyModel.generateContent(
                    "Generate 3 short, natural WhatsApp reply options for an incoming message from '$sender': \"$incomingText\". " +
                        "Match the language (English or Hinglish/Hindi) of the incoming message."
                )
            }
            val rawJson = response.text ?: throw IllegalStateException("Empty quick reply response.")
            val json = JSONObject(rawJson)
            val arr = json.getJSONArray("replies")
            val list = (0 until arr.length()).map { arr.getString(it) }.filter { it.isNotBlank() }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Quick reply generation failed", e)
            Result.failure(e)
        }
    }

    suspend fun analyzePhotoFor3DAvatar(bitmap: Bitmap, baseConfig: AvatarConfig): Result<AvatarConfig> {
        return try {
            val scaled = scaleBitmapForVision(bitmap, maxDim = 768)
            val response = withTimeout(50_000L) {
                photoAvatarModel.generateContent(
                    content {
                        image(scaled)
                        text(
                            "Analyze this photo and convert the subject's style, hair, clothing colors, mood, " +
                                "and background vibe into a stylized futuristic Maya AI 3D Avatar configuration JSON."
                        )
                    }
                )
            }
            val rawJson = response.text ?: throw IllegalStateException("Empty avatar vision response.")
            val json = JSONObject(rawJson)
            fun validHex(raw: String, fallback: String): String {
                val clean = raw.trim()
                return if (Regex("^#[0-9A-Fa-f]{6}$").matches(clean)) clean else fallback
            }
            Result.success(
                baseConfig.copy(
                    avatarName = json.optString("avatarName", baseConfig.avatarName).take(32).ifBlank { "Maya Photo 3D" },
                    archetype = AvatarArchetype.entries.firstOrNull { it.name == json.optString("archetype") } ?: baseConfig.archetype,
                    hairStyle = AvatarHairStyle.entries.firstOrNull { it.name == json.optString("hairStyle") } ?: baseConfig.hairStyle,
                    outfitStyle = AvatarOutfitStyle.entries.firstOrNull { it.name == json.optString("outfitStyle") } ?: baseConfig.outfitStyle,
                    accessory = AvatarAccessory.entries.firstOrNull { it.name == json.optString("accessory") } ?: baseConfig.accessory,
                    expression = AvatarExpression.entries.firstOrNull { it.name == json.optString("expression") } ?: AvatarExpression.HAPPY,
                    roomEnvironment = RoomEnvironment.entries.firstOrNull { it.name == json.optString("roomEnvironment") } ?: baseConfig.roomEnvironment,
                    primaryHex = validHex(json.optString("primaryHex"), baseConfig.primaryHex),
                    secondaryHex = validHex(json.optString("secondaryHex"), baseConfig.secondaryHex),
                    skinToneHex = validHex(json.optString("skinToneHex"), baseConfig.skinToneHex),
                    hairColorHex = validHex(json.optString("hairColorHex"), baseConfig.hairColorHex),
                    roomGlowHex = validHex(json.optString("secondaryHex"), baseConfig.roomGlowHex),
                    voiceChanger = baseConfig.voiceChanger,
                    styleNotes = json.optString("styleNotes", "Generated from your photo via Gemini Vision").take(160)
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Photo analysis timed out. Please try a smaller photo.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Photo to 3D Avatar failed", e)
            Result.failure(e)
        }
    }

    fun streamInteractiveStory(
        genre: StoryGenre,
        directionPrompt: String,
        storySoFar: String,
        voiceLanguage: com.example.model.VoiceLanguage,
        memories: List<MayaMemoryEntity>
    ): Flow<String> = flow {
        val langNote = if (voiceLanguage == com.example.model.VoiceLanguage.AUTO) {
            "Narrate in vivid, expressive Hindi or English matching the user prompt."
        } else {
            "Narrate strictly in ${voiceLanguage.label} (${voiceLanguage.nativeName}) with natural spoken rhythm suitable for voice TTS playback."
        }
        val memNote = if (memories.isNotEmpty()) {
            "Subtly weave in relevant personal details if fitting: ${memories.take(4).joinToString("; ") { it.memoryText }}. "
        } else ""
        val prompt = if (storySoFar.isBlank()) {
            "You are Maya AI Storyteller. $langNote $memNote\n" +
                "Genre: ${genre.label}. Hook: ${genre.starterHook}\n" +
                "User direction: ${directionPrompt.ifBlank { "Begin an engaging opening chapter with dramatic suspense and 2 quick choices at the end." }}\n" +
                "Keep this chapter 110-160 words so it flows great when spoken aloud."
        } else {
            "Continue this interactive ${genre.label} story. $langNote\n" +
                "Story so far:\n${storySoFar.takeLast(1400)}\n\n" +
                "Next direction: ${directionPrompt.ifBlank { "Continue with an exciting twist and 2 short choices." }}\n" +
                "Keep this segment 100-150 words."
        }

        val accumulated = StringBuilder()
        withTimeout(60_000L) {
            chatModel.generateContentStream(prompt).collect { chunk ->
                val piece = chunk.text.orEmpty()
                if (piece.isNotEmpty()) {
                    accumulated.append(piece)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("Story generator returned empty text.")
        }
    }

    private fun scaleBitmapForVision(src: Bitmap, maxDim: Int): Bitmap {
        val maxSide = maxOf(src.width, src.height)
        if (maxSide <= maxDim) return src
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val w = (src.width * ratio).toInt().coerceAtLeast(1)
        val h = (src.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, w, h, true)
    }
}
