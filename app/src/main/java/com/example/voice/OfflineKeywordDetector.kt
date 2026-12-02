package com.example.voice

import org.apache.commons.codec.language.DoubleMetaphone
import org.apache.commons.text.similarity.JaroWinklerSimilarity
import org.apache.commons.text.similarity.LevenshteinDistance
import kotlin.math.max

enum class OfflineCommandCategory(val label: String) {
    HARDWARE("Hardware & Sensors"),
    NAVIGATION("Touchless & Lock"),
    SYSTEM("Alarms & System Apps"),
    PERSONA("Persona & Voice")
}

enum class OfflineCommandAction {
    TORCH_ON,
    TORCH_OFF,
    SCROLL_UP,
    SCROLL_DOWN,
    CHECK_LOCATION,
    CHECK_NETWORK_IP,
    CHECK_BATTERY,
    ENABLE_POWER_SAVER,
    SET_ALARM,
    SET_TIMER,
    OPEN_CAMERA,
    OPEN_DIALER,
    OPEN_WIFI_SETTINGS,
    OPEN_BLUETOOTH_SETTINGS,
    OPEN_BATTERY_SETTINGS,
    OPEN_ACCESSIBILITY_SETTINGS,
    MOOD_ANGRY,
    MOOD_SWEET,
    MOOD_TACTICAL,
    MOOD_PLAYFUL,
    SWITCH_LANGUAGE,
    STOP_SPEAKING,
    LOCK_FACE_GATE,
    PIN_HOME_SHORTCUT,
    SHOW_OFFLINE_COMMANDS
}

data class OfflineCommandSpec(
    val action: OfflineCommandAction,
    val title: String,
    val samplePhrase: String,
    val category: OfflineCommandCategory,
    val triggers: List<String>
)

data class OfflineKeywordMatch(
    val action: OfflineCommandAction,
    val title: String,
    val matchedInput: String,
    val matchedTrigger: String,
    val confidence: Float,
    val matchType: String,
    val engineLabel: String = "Commons-Text + DoubleMetaphone",
    val alarmHour: Int? = null,
    val alarmMinute: Int? = null,
    val timerSeconds: Int? = null,
    val dialPhone: String? = null,
    val languageHint: String? = null
)

/**
 * Local, zero-network keyword detection engine powered by Apache Commons Text
 * (JaroWinklerSimilarity + LevenshteinDistance) and Apache Commons Codec (DoubleMetaphone)
 * to match exact, misspelled, accented, and phonetically misheard offline voice commands.
 */
object OfflineKeywordDetector {

    private val jaroWinkler = JaroWinklerSimilarity()
    private val levenshtein = LevenshteinDistance.getDefaultInstance()
    private val metaphone = DoubleMetaphone().apply { maxCodeLen = 6 }

    private const val FUZZY_THRESHOLD = 0.78f

    val commandCatalog: List<OfflineCommandSpec> = listOf(
        OfflineCommandSpec(
            action = OfflineCommandAction.TORCH_ON,
            title = "Flashlight ON",
            samplePhrase = "Torch on",
            category = OfflineCommandCategory.HARDWARE,
            triggers = listOf("torch on", "flashlight on", "flash on", "turn on flashlight", "light jala", "batti jala")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.TORCH_OFF,
            title = "Flashlight OFF",
            samplePhrase = "Torch off",
            category = OfflineCommandCategory.HARDWARE,
            triggers = listOf("torch off", "flashlight off", "flash off", "turn off flashlight", "light band", "batti band")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.CHECK_LOCATION,
            title = "Live GPS Location",
            samplePhrase = "Live location",
            category = OfflineCommandCategory.HARDWARE,
            triggers = listOf("live location", "my location", "gps location", "where am i", "meri location", "check gps")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.CHECK_NETWORK_IP,
            title = "Network & Local IP",
            samplePhrase = "Show my IP",
            category = OfflineCommandCategory.HARDWARE,
            triggers = listOf("show my ip", "ip address", "network status", "check network", "wifi status", "mera ip")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.CHECK_BATTERY,
            title = "Battery & Thermal Status",
            samplePhrase = "Battery status",
            category = OfflineCommandCategory.HARDWARE,
            triggers = listOf("battery status", "battery level", "check battery", "battery percentage", "kitni battery")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.ENABLE_POWER_SAVER,
            title = "Maya Power Saver",
            samplePhrase = "Enable power saver",
            category = OfflineCommandCategory.HARDWARE,
            triggers = listOf("power saver", "enable power saver", "maya saver", "save battery", "battery saver on")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.SCROLL_DOWN,
            title = "Scroll Down",
            samplePhrase = "Scroll down",
            category = OfflineCommandCategory.NAVIGATION,
            triggers = listOf("scroll down", "neeche scroll", "niche scroll", "page down")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.SCROLL_UP,
            title = "Scroll Up",
            samplePhrase = "Scroll up",
            category = OfflineCommandCategory.NAVIGATION,
            triggers = listOf("scroll up", "upar scroll", "page up")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.LOCK_FACE_GATE,
            title = "Lock Maya Face Gate",
            samplePhrase = "Lock Maya",
            category = OfflineCommandCategory.NAVIGATION,
            triggers = listOf("lock maya", "face lock", "lock screen", "lock app")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.PIN_HOME_SHORTCUT,
            title = "Pin Home Shortcut",
            samplePhrase = "Install shortcut",
            category = OfflineCommandCategory.NAVIGATION,
            triggers = listOf("install shortcut", "add shortcut", "pin shortcut", "home shortcut")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.SET_ALARM,
            title = "Set Offline Alarm",
            samplePhrase = "Set alarm 7:00",
            category = OfflineCommandCategory.SYSTEM,
            triggers = listOf("set alarm", "alarm set", "alarm laga", "wake me up")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.SET_TIMER,
            title = "Set Offline Timer",
            samplePhrase = "Set timer 5 minutes",
            category = OfflineCommandCategory.SYSTEM,
            triggers = listOf("set timer", "start timer", "timer set", "timer laga", "countdown")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.OPEN_CAMERA,
            title = "Open Camera",
            samplePhrase = "Open camera",
            category = OfflineCommandCategory.SYSTEM,
            triggers = listOf("open camera", "launch camera", "camera kholo", "start camera")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.OPEN_DIALER,
            title = "Open Phone Dialer",
            samplePhrase = "Open dialer",
            category = OfflineCommandCategory.SYSTEM,
            triggers = listOf("open dialer", "open phone", "phone dialer", "dial number")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.OPEN_WIFI_SETTINGS,
            title = "Wi-Fi Settings",
            samplePhrase = "Open Wi-Fi settings",
            category = OfflineCommandCategory.SYSTEM,
            triggers = listOf("open wifi", "wifi settings", "wi fi settings", "wifi kholo")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.OPEN_BLUETOOTH_SETTINGS,
            title = "Bluetooth Settings",
            samplePhrase = "Open Bluetooth settings",
            category = OfflineCommandCategory.SYSTEM,
            triggers = listOf("open bluetooth", "bluetooth settings", "bluetooth kholo")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.OPEN_BATTERY_SETTINGS,
            title = "OS Battery Saver",
            samplePhrase = "Battery settings",
            category = OfflineCommandCategory.SYSTEM,
            triggers = listOf("battery settings", "os battery saver", "android battery settings")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.OPEN_ACCESSIBILITY_SETTINGS,
            title = "Accessibility Scroll Settings",
            samplePhrase = "Accessibility settings",
            category = OfflineCommandCategory.SYSTEM,
            triggers = listOf("accessibility settings", "touchless settings", "scroll settings")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.MOOD_ANGRY,
            title = "Angry Mood",
            samplePhrase = "Angry mode",
            category = OfflineCommandCategory.PERSONA,
            triggers = listOf("angry mode", "angry mood")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.MOOD_SWEET,
            title = "Sweet Mood",
            samplePhrase = "Sweet mode",
            category = OfflineCommandCategory.PERSONA,
            triggers = listOf("sweet mode", "sweet mood")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.MOOD_TACTICAL,
            title = "Tactical Jarvis Mood",
            samplePhrase = "Tactical mode",
            category = OfflineCommandCategory.PERSONA,
            triggers = listOf("tactical mode", "jarvis mode", "jarvis mood")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.MOOD_PLAYFUL,
            title = "Playful Mood",
            samplePhrase = "Playful mode",
            category = OfflineCommandCategory.PERSONA,
            triggers = listOf("playful mode", "witty mode", "playful mood")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.STOP_SPEAKING,
            title = "Stop Speaking",
            samplePhrase = "Stop speaking",
            category = OfflineCommandCategory.PERSONA,
            triggers = listOf("stop speaking", "stop voice", "stop talking", "chup ho ja", "mute voice", "be quiet")
        ),
        OfflineCommandSpec(
            action = OfflineCommandAction.SHOW_OFFLINE_COMMANDS,
            title = "Offline Commands Help",
            samplePhrase = "Offline commands",
            category = OfflineCommandCategory.PERSONA,
            triggers = listOf("offline commands", "offline help", "what works offline", "offline mode help")
        )
    )

    fun detect(
        primaryInput: String,
        alternatives: List<String> = emptyList()
    ): OfflineKeywordMatch? {
        val candidates = (listOf(primaryInput) + alternatives)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        if (candidates.isEmpty()) return null

        var bestMatch: OfflineKeywordMatch? = null

        for (raw in candidates) {
            val normalized = normalize(raw)
            if (normalized.isBlank()) continue
            val tokens = normalized.split(' ').filter { it.isNotBlank() }

            // Check parameterized phone call shortcut like "call 9876543210"
            if ((tokens.firstOrNull() == "call" || tokens.firstOrNull() == "dial") && tokens.size <= 4) {
                val digits = raw.filter { it.isDigit() || it == '+' }
                if (digits.length >= 3) {
                    return enrichParameters(
                        OfflineKeywordMatch(
                            action = OfflineCommandAction.OPEN_DIALER,
                            title = "Open Phone Dialer",
                            matchedInput = raw,
                            matchedTrigger = "call <number>",
                            confidence = 0.98f,
                            matchType = "Exact Parameter"
                        ),
                        raw = raw,
                        normalized = normalized
                    )
                }
            }

            // Check explicit language switch rule first
            if (tokens.size <= 7 && (
                    normalized.contains("language") ||
                        normalized.contains("speak in") ||
                        normalized.contains("reply in") ||
                        normalized.contains("me bolo") ||
                        normalized.contains("mein bolo")
                    )
            ) {
                return enrichParameters(
                    OfflineKeywordMatch(
                        action = OfflineCommandAction.SWITCH_LANGUAGE,
                        title = "Switch Voice Language",
                        matchedInput = raw,
                        matchedTrigger = "switch language",
                        confidence = 0.96f,
                        matchType = "Keyword"
                    ),
                    raw = raw,
                    normalized = normalized
                )
            }

            for (spec in commandCatalog) {
                for (trigger in spec.triggers) {
                    val scoreResult = scoreAgainstTrigger(normalized, tokens, trigger)
                    if (scoreResult != null) {
                        val (score, kind) = scoreResult
                        if (score >= FUZZY_THRESHOLD && (bestMatch == null || score > bestMatch.confidence)) {
                            bestMatch = OfflineKeywordMatch(
                                action = spec.action,
                                title = spec.title,
                                matchedInput = raw,
                                matchedTrigger = trigger,
                                confidence = score,
                                matchType = kind
                            )
                        }
                    }
                }
            }
        }

        return bestMatch?.let { match ->
            enrichParameters(match, raw = match.matchedInput, normalized = normalize(match.matchedInput))
        }
    }

    private fun scoreAgainstTrigger(
        normalizedInput: String,
        inputTokens: List<String>,
        trigger: String
    ): Pair<Float, String>? {
        if (normalizedInput == trigger) {
            return 1.0f to "Exact"
        }
        if (containsWholePhrase(normalizedInput, trigger)) {
            return 0.96f to "Exact Phrase"
        }

        val triggerTokens = trigger.split(' ').filter { it.isNotBlank() }
        if (triggerTokens.isEmpty() || inputTokens.isEmpty()) return null

        // Guard against firing fuzzy keyword detection on long conversational AI prompts
        if (inputTokens.size > triggerTokens.size + 4) {
            return null
        }

        var bestWindowScore = 0f
        val minW = max(1, triggerTokens.size - 1)
        val maxW = (triggerTokens.size + 1).coerceAtMost(inputTokens.size)

        for (windowSize in minW..maxW) {
            for (start in 0..(inputTokens.size - windowSize)) {
                val windowTokens = inputTokens.subList(start, start + windowSize)
                val windowPhrase = windowTokens.joinToString(" ")

                val jw = jaroWinkler.apply(windowPhrase, trigger).toFloat()
                val maxLen = max(windowPhrase.length, trigger.length).coerceAtLeast(1)
                val levDist = levenshtein.apply(windowPhrase, trigger)
                val levSim = (1f - (levDist.toFloat() / maxLen.toFloat())).coerceIn(0f, 1f)

                val tokenPhoneticSim = computeTokenPhoneticSimilarity(windowTokens, triggerTokens)
                val combined = (0.42f * jw) + (0.28f * levSim) + (0.30f * tokenPhoneticSim)
                if (combined > bestWindowScore) {
                    bestWindowScore = combined
                }
            }
        }

        if (bestWindowScore >= FUZZY_THRESHOLD) {
            val label = if (bestWindowScore >= 0.90f) "High-Confidence Fuzzy" else "Phonetic/Fuzzy"
            return bestWindowScore.coerceIn(0f, 0.95f) to label
        }
        return null
    }

    private fun computeTokenPhoneticSimilarity(
        windowTokens: List<String>,
        triggerTokens: List<String>
    ): Float {
        var total = 0f
        for (target in triggerTokens) {
            var bestToken = 0f
            for (candidate in windowTokens) {
                val jw = jaroWinkler.apply(candidate, target).toFloat()
                val phoneticBonus = if (
                    candidate.length >= 3 &&
                    target.length >= 3 &&
                    metaphone.isDoubleMetaphoneEqual(candidate, target)
                ) {
                    0.22f
                } else {
                    0f
                }
                val tokenScore = (jw + phoneticBonus).coerceAtMost(1.0f)
                if (tokenScore > bestToken) bestToken = tokenScore
            }
            total += bestToken
        }
        return (total / triggerTokens.size.toFloat()).coerceIn(0f, 1f)
    }

    private fun containsWholePhrase(haystack: String, phrase: String): Boolean {
        val paddedHaystack = " $haystack "
        val paddedPhrase = " $phrase "
        return paddedHaystack.contains(paddedPhrase)
    }

    private fun enrichParameters(
        match: OfflineKeywordMatch,
        raw: String,
        normalized: String
    ): OfflineKeywordMatch {
        return when (match.action) {
            OfflineCommandAction.SET_ALARM -> {
                val numbers = Regex("\\d{1,2}").findAll(raw).mapNotNull { it.value.toIntOrNull() }.toList()
                val rawHour = numbers.getOrNull(0)
                val minute = numbers.getOrNull(1)?.coerceIn(0, 59) ?: 0
                val isPm = normalized.contains("pm") || normalized.contains("evening") || normalized.contains("night")
                val hour = when {
                    rawHour == null -> 7
                    isPm && rawHour in 1..11 -> rawHour + 12
                    else -> rawHour.coerceIn(0, 23)
                }
                match.copy(alarmHour = hour, alarmMinute = minute)
            }

            OfflineCommandAction.SET_TIMER -> {
                val num = Regex("\\d+").find(raw)?.value?.toIntOrNull()
                val seconds = when {
                    num == null -> 300
                    normalized.contains("hour") || normalized.contains("ghant") -> (num * 3600).coerceAtLeast(10)
                    normalized.contains("sec") -> num.coerceAtLeast(5)
                    else -> (num * 60).coerceAtLeast(10)
                }
                match.copy(timerSeconds = seconds)
            }

            OfflineCommandAction.OPEN_DIALER -> {
                val digits = raw.filter { it.isDigit() || it == '+' }
                match.copy(dialPhone = digits.takeIf { it.length >= 3 })
            }

            OfflineCommandAction.SWITCH_LANGUAGE -> {
                match.copy(languageHint = normalized)
            }

            else -> match
        }
    }

    private fun normalize(text: String): String {
        return text
            .lowercase()
            .replace('-', ' ')
            .replace(':', ' ')
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
