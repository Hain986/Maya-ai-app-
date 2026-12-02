package com.example.system

import com.example.model.DetectedUserMood

/**
 * Local zero-latency emotion detector across English, Hindi, and Hinglish.
 * Analyzes user text/voice transcripts to adapt Maya AI's reply style and 3D avatar expression.
 */
object EmotionDetector {

    private val happyKeywords = listOf(
        "happy", "awesome", "great", "amazing", "fantastic", "nice", "yay", "haha", "lol",
        "khush", "mast", "badiya", "badhiya", "shandar", "maza", "khushi", "super", "cool", "best"
    )
    private val excitedKeywords = listOf(
        "excited", "wow", "omg", "incredible", "insane", "let's go", "lets go", "party",
        "boom", "fire", "epic", "kamaal", "dhamaka", "zabardast"
    )
    private val affectionateKeywords = listOf(
        "love", "miss you", "cute", "sweet", "dear", "heart", "pyaar", "pyar", "jaan",
        "shona", "dost", "friend", "thank you", "thanks", "shukriya", "dhanyawad", "dil"
    )
    private val sadKeywords = listOf(
        "sad", "lonely", "depressed", "hurt", "cry", "upset", "down", "broken", "tired",
        "udaas", "udas", "dukh", "dukhi", "akela", "ro raha", "bura lag", "miss"
    )
    private val stressedKeywords = listOf(
        "stress", "stressed", "anxious", "worried", "panic", "overwhelmed", "tension",
        "busy", "deadline", "pareshan", "dar", "ghabra", "thak gaya", "thak gayi", "pressure"
    )
    private val angryKeywords = listOf(
        "angry", "mad", "furious", "hate", "annoying", "stupid", "worst", "broken",
        "gussa", "bakwas", "pagal", "irritate", "frustrated", "fed up", "naraaz"
    )
    private val curiousKeywords = listOf(
        "how", "why", "what", "when", "explain", "teach", "story", "code", "kotlin", "python",
        "kaise", "kyu", "kyun", "kya", "batao", "samjhao"
    )

    fun detectUserMood(rawText: String): DetectedUserMood {
        val text = " ${rawText.lowercase().replace(Regex("[^\\p{L}\\p{N}\\s']"), " ")} "
        if (text.isBlank()) return DetectedUserMood.NEUTRAL

        fun score(words: List<String>): Int = words.count { kw -> text.contains(" $kw ") || text.contains(kw) }

        val scores = mapOf(
            DetectedUserMood.ANGRY to score(angryKeywords) * 2,
            DetectedUserMood.SAD to score(sadKeywords) * 2,
            DetectedUserMood.STRESSED to score(stressedKeywords) * 2,
            DetectedUserMood.AFFECTIONATE to score(affectionateKeywords) * 2,
            DetectedUserMood.EXCITED to score(excitedKeywords) * 2 + if (rawText.count { it == '!' } >= 2) 1 else 0,
            DetectedUserMood.HAPPY to score(happyKeywords),
            DetectedUserMood.CURIOUS to score(curiousKeywords) + if (rawText.contains("?")) 1 else 0
        )

        val top = scores.maxByOrNull { it.value }
        return if (top != null && top.value > 0) top.key else DetectedUserMood.NEUTRAL
    }
}
