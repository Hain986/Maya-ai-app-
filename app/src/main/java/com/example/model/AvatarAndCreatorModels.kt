package com.example.model

enum class AvatarArchetype(val label: String) {
    CYBER_MAYA("Cyber Maya"),
    ANIME_STAR("Anime Star"),
    MECHA_GUARDIAN("Mecha Core"),
    ROYAL_SIREN("Royal Empress")
}

enum class AvatarHairStyle(val label: String) {
    LONG_FLOWING("Long Flowing"),
    CYBER_BOB("Cyber Bob"),
    CROWN_UPDO("Crown Updo"),
    SPIKY_NEON("Spiky Neon")
}

enum class AvatarOutfitStyle(val label: String) {
    HOLO_SUIT("Holo Suit"),
    TECH_ARMOR("Tech Armor"),
    ROYAL_CLOAK("Royal Neon"),
    CASUAL_STREET("Street Denim"),
    COLLEGE_PREPPY("College Chic"),
    EVENING_GOWN("Evening Gown"),
    TRADITIONAL_ROYAL("Traditional"),
    SUMMER_RESORT("Coastal Dress"),
    EXECUTIVE_SUIT("Office Blazer"),
    YOGA_WELLNESS("Yoga Active"),
    PARTY_SPARKLE("Party Sparkle"),
    FAIRY_WINGS("Fairy Wings"),
    CYBER_GAMER("Cyber Gamer")
}

enum class AvatarAccessory(val label: String) {
    CROWN("Royal Crown"),
    VISOR("Cyber Visor"),
    HALO("Neon Halo"),
    HEART_GEMS("Heart Gems"),
    GLASSES("Smart Glasses"),
    FLOWER_CROWN("Flower Crown"),
    HEADPHONES("RGB Headset"),
    NONE("None")
}

enum class AvatarExpression(val label: String) {
    NEUTRAL("Calm"),
    HAPPY("Happy"),
    LAUGHING("Laughing"),
    CRYING("Crying"),
    ANGRY("Angry"),
    LOVE("Love"),
    SURPRISE("Surprise"),
    SHY("Shy"),
    THINKING("Thinking"),
    WINK("Wink"),
    SLEEPY("Sleepy"),
    EXCITED("Excited"),
    SAD("Sad"),
    CARING("Caring"),
    STORYTELLER("Storyteller")
}

enum class AvatarAnimation(val label: String) {
    IDLE_BREATHING("Idle"),
    WAVE_GREETING("Wave"),
    DANCE_GROOVE("Dance"),
    HERO_POWER("Power Float"),
    THINKING_POSE("Think"),
    STORY_TELLER("Story Pose")
}

enum class RoomEnvironment(val label: String, val tagline: String) {
    CYBER_LOUNGE("Cyber Lounge", "Neon grid & holographic loft"),
    STARSHIP_BRIDGE("Starship Deck", "Deep-space orbital viewport"),
    COZY_BEDROOM("Cozy Purple", "Warm lamp glow & night sky"),
    ZEN_TEMPLE("Zen Temple", "Floating lanterns & twilight"),
    CODING_LAB("Coding Lab", "Triple holo terminals")
}

enum class VoiceChangerPreset(
    val label: String,
    val pitchMultiplier: Float,
    val speedMultiplier: Float
) {
    NATURAL_MAYA("Natural Maya", 1.0f, 1.0f),
    CYBER_ROBOT("Cyber Droid", 0.74f, 0.93f),
    ANIME_CHIBI("Anime Spark", 1.32f, 1.10f),
    DEEP_GUARDIAN("Deep Guardian", 0.66f, 0.88f),
    WHISPER_ASMR("Soft Story", 1.08f, 0.84f),
    CHIPMUNK_HYPER("Hyper Pitch", 1.48f, 1.22f);

    companion object {
        fun fromRaw(raw: String?): VoiceChangerPreset =
            entries.firstOrNull { it.name == raw } ?: NATURAL_MAYA
    }
}

enum class DetectedUserMood(
    val label: String,
    val emoji: String,
    val avatarExpression: AvatarExpression
) {
    NEUTRAL("Neutral", "✨", AvatarExpression.NEUTRAL),
    HAPPY("Happy", "😊", AvatarExpression.HAPPY),
    EXCITED("Excited", "🤩", AvatarExpression.EXCITED),
    AFFECTIONATE("Warm", "💜", AvatarExpression.CARING),
    CURIOUS("Curious", "🤔", AvatarExpression.THINKING),
    SAD("Low / Sad", "🫂", AvatarExpression.CARING),
    STRESSED("Stressed", "😮‍💨", AvatarExpression.CARING),
    ANGRY("Frustrated", "😤", AvatarExpression.ANGRY)
}

enum class StoryGenre(val label: String, val starterHook: String) {
    SCI_FI("Sci-Fi", "A lone cyber-pilot discovers a sentient AI star-map beneath Neo-Mumbai."),
    FANTASY("Fantasy", "An enchanted mirror opens a doorway to a floating crystal kingdom."),
    ROMANCE("Romance", "Two midnight coders keep leaving secret poems inside shared pull requests."),
    MYSTERY("Mystery", "Every clock in the neon tower stopped at 03:17 except Maya's core."),
    COZY_BEDTIME("Bedtime", "Under silver monsoon clouds, a quiet rooftop garden comes alive with fireflies."),
    CYBERPUNK("Cyberpunk", "Rain reflects magenta billboards as a rogue hologram escapes the mainframe.")
}

data class FaceTrackingPose(
    val yawDegrees: Float = 0f,
    val pitchDegrees: Float = 0f,
    val rollDegrees: Float = 0f,
    val leftEyeOpen: Float = 1f,
    val rightEyeOpen: Float = 1f,
    val smileProbability: Float = 0f,
    val expressionEnergy: Float = 0f,
    val landmarkCount: Int = 0,
    val trackingId: Int? = null,
    val faceDetected: Boolean = false
)

data class AvatarConfig(
    val id: String = "default_maya",
    val avatarName: String = "Maya Prime",
    val archetype: AvatarArchetype = AvatarArchetype.CYBER_MAYA,
    val hairStyle: AvatarHairStyle = AvatarHairStyle.LONG_FLOWING,
    val outfitStyle: AvatarOutfitStyle = AvatarOutfitStyle.HOLO_SUIT,
    val accessory: AvatarAccessory = AvatarAccessory.CROWN,
    val animation: AvatarAnimation = AvatarAnimation.IDLE_BREATHING,
    val expression: AvatarExpression = AvatarExpression.HAPPY,
    val roomEnvironment: RoomEnvironment = RoomEnvironment.COZY_BEDROOM,
    val primaryHex: String = "#00E5FF",
    val secondaryHex: String = "#D946EF",
    val skinToneHex: String = "#F5C6A5",
    val hairColorHex: String = "#4A2518",
    val roomGlowHex: String = "#7C3AED",
    val voiceChanger: VoiceChangerPreset = VoiceChangerPreset.NATURAL_MAYA,
    val styleNotes: String = "Signature holographic AI companion"
)

enum class Maya3DModelPreset(
    val number: Int,
    val title: String,
    val subtitle: String,
    val archetype: AvatarArchetype,
    val hairStyle: AvatarHairStyle,
    val outfitStyle: AvatarOutfitStyle,
    val accessory: AvatarAccessory,
    val animation: AvatarAnimation,
    val expression: AvatarExpression,
    val roomEnvironment: RoomEnvironment,
    val primaryHex: String,
    val secondaryHex: String,
    val skinToneHex: String,
    val hairColorHex: String,
    val roomGlowHex: String,
    val voiceChanger: VoiceChangerPreset
) {
    COLLEGE_CHIC(
        number = 1,
        title = "College Girl",
        subtitle = "Preppy blazer & plaid skirt",
        archetype = AvatarArchetype.ANIME_STAR,
        hairStyle = AvatarHairStyle.LONG_FLOWING,
        outfitStyle = AvatarOutfitStyle.COLLEGE_PREPPY,
        accessory = AvatarAccessory.NONE,
        animation = AvatarAnimation.WAVE_GREETING,
        expression = AvatarExpression.HAPPY,
        roomEnvironment = RoomEnvironment.CODING_LAB,
        primaryHex = "#F43F5E",
        secondaryHex = "#38BDF8",
        skinToneHex = "#F6C9AE",
        hairColorHex = "#3A2016",
        roomGlowHex = "#6366F1",
        voiceChanger = VoiceChangerPreset.ANIME_CHIBI
    ),
    EVENING_GLAM(
        number = 2,
        title = "Evening Glam",
        subtitle = "Crimson velvet night gown",
        archetype = AvatarArchetype.ROYAL_SIREN,
        hairStyle = AvatarHairStyle.LONG_FLOWING,
        outfitStyle = AvatarOutfitStyle.EVENING_GOWN,
        accessory = AvatarAccessory.HEART_GEMS,
        animation = AvatarAnimation.IDLE_BREATHING,
        expression = AvatarExpression.CARING,
        roomEnvironment = RoomEnvironment.COZY_BEDROOM,
        primaryHex = "#E11D48",
        secondaryHex = "#F472B6",
        skinToneHex = "#F5C6A5",
        hairColorHex = "#2E1710",
        roomGlowHex = "#9333EA",
        voiceChanger = VoiceChangerPreset.WHISPER_ASMR
    ),
    TRADITIONAL_ROYAL(
        number = 3,
        title = "Traditional Girl",
        subtitle = "Red & gold embroidered lehenga",
        archetype = AvatarArchetype.ROYAL_SIREN,
        hairStyle = AvatarHairStyle.CROWN_UPDO,
        outfitStyle = AvatarOutfitStyle.TRADITIONAL_ROYAL,
        accessory = AvatarAccessory.CROWN,
        animation = AvatarAnimation.WAVE_GREETING,
        expression = AvatarExpression.HAPPY,
        roomEnvironment = RoomEnvironment.ZEN_TEMPLE,
        primaryHex = "#F59E0B",
        secondaryHex = "#DC2626",
        skinToneHex = "#E8B088",
        hairColorHex = "#1E120C",
        roomGlowHex = "#D97706",
        voiceChanger = VoiceChangerPreset.NATURAL_MAYA
    ),
    COASTAL_BREEZE(
        number = 4,
        title = "Beach Resort",
        subtitle = "Azure coastal summer dress",
        archetype = AvatarArchetype.CYBER_MAYA,
        hairStyle = AvatarHairStyle.LONG_FLOWING,
        outfitStyle = AvatarOutfitStyle.SUMMER_RESORT,
        accessory = AvatarAccessory.NONE,
        animation = AvatarAnimation.HERO_POWER,
        expression = AvatarExpression.EXCITED,
        roomEnvironment = RoomEnvironment.STARSHIP_BRIDGE,
        primaryHex = "#0EA5E9",
        secondaryHex = "#38BDF8",
        skinToneHex = "#F3C19D",
        hairColorHex = "#4A2518",
        roomGlowHex = "#0284C7",
        voiceChanger = VoiceChangerPreset.NATURAL_MAYA
    ),
    OFFICE_PRO(
        number = 5,
        title = "Office Girl",
        subtitle = "Tailored blazer & smart glasses",
        archetype = AvatarArchetype.CYBER_MAYA,
        hairStyle = AvatarHairStyle.CYBER_BOB,
        outfitStyle = AvatarOutfitStyle.EXECUTIVE_SUIT,
        accessory = AvatarAccessory.GLASSES,
        animation = AvatarAnimation.THINKING_POSE,
        expression = AvatarExpression.THINKING,
        roomEnvironment = RoomEnvironment.CODING_LAB,
        primaryHex = "#38BDF8",
        secondaryHex = "#818CF8",
        skinToneHex = "#F5C6A5",
        hairColorHex = "#241612",
        roomGlowHex = "#1D4ED8",
        voiceChanger = VoiceChangerPreset.NATURAL_MAYA
    ),
    YOGA_WELLNESS(
        number = 6,
        title = "Yoga Girl",
        subtitle = "Pastel activewear & calm aura",
        archetype = AvatarArchetype.ANIME_STAR,
        hairStyle = AvatarHairStyle.CROWN_UPDO,
        outfitStyle = AvatarOutfitStyle.YOGA_WELLNESS,
        accessory = AvatarAccessory.HALO,
        animation = AvatarAnimation.HERO_POWER,
        expression = AvatarExpression.CARING,
        roomEnvironment = RoomEnvironment.ZEN_TEMPLE,
        primaryHex = "#F472B6",
        secondaryHex = "#C084FC",
        skinToneHex = "#F5C6A5",
        hairColorHex = "#3B2219",
        roomGlowHex = "#A855F7",
        voiceChanger = VoiceChangerPreset.WHISPER_ASMR
    ),
    PARTY_STAR(
        number = 7,
        title = "Party Girl",
        subtitle = "Sparkling violet neon gown",
        archetype = AvatarArchetype.ROYAL_SIREN,
        hairStyle = AvatarHairStyle.LONG_FLOWING,
        outfitStyle = AvatarOutfitStyle.PARTY_SPARKLE,
        accessory = AvatarAccessory.HEART_GEMS,
        animation = AvatarAnimation.DANCE_GROOVE,
        expression = AvatarExpression.EXCITED,
        roomEnvironment = RoomEnvironment.CYBER_LOUNGE,
        primaryHex = "#D946EF",
        secondaryHex = "#A855F7",
        skinToneHex = "#F6C9AE",
        hairColorHex = "#28140F",
        roomGlowHex = "#7E22CE",
        voiceChanger = VoiceChangerPreset.NATURAL_MAYA
    ),
    URBAN_CASUAL(
        number = 8,
        title = "Urban Casual",
        subtitle = "Street hoodie & denim style",
        archetype = AvatarArchetype.CYBER_MAYA,
        hairStyle = AvatarHairStyle.LONG_FLOWING,
        outfitStyle = AvatarOutfitStyle.CASUAL_STREET,
        accessory = AvatarAccessory.NONE,
        animation = AvatarAnimation.IDLE_BREATHING,
        expression = AvatarExpression.HAPPY,
        roomEnvironment = RoomEnvironment.COZY_BEDROOM,
        primaryHex = "#60A5FA",
        secondaryHex = "#EC4899",
        skinToneHex = "#F5C6A5",
        hairColorHex = "#3E1F16",
        roomGlowHex = "#6D28D9",
        voiceChanger = VoiceChangerPreset.NATURAL_MAYA
    ),
    FAIRY_FANTASY(
        number = 9,
        title = "Fairy Girl",
        subtitle = "Crystal wings & flower crown",
        archetype = AvatarArchetype.ANIME_STAR,
        hairStyle = AvatarHairStyle.LONG_FLOWING,
        outfitStyle = AvatarOutfitStyle.FAIRY_WINGS,
        accessory = AvatarAccessory.FLOWER_CROWN,
        animation = AvatarAnimation.HERO_POWER,
        expression = AvatarExpression.EXCITED,
        roomEnvironment = RoomEnvironment.ZEN_TEMPLE,
        primaryHex = "#C084FC",
        secondaryHex = "#F0ABFC",
        skinToneHex = "#FDE0CE",
        hairColorHex = "#4C2820",
        roomGlowHex = "#9333EA",
        voiceChanger = VoiceChangerPreset.ANIME_CHIBI
    ),
    GAMING_PRO(
        number = 10,
        title = "Gaming Girl",
        subtitle = "Cyber RGB gear & headset",
        archetype = AvatarArchetype.MECHA_GUARDIAN,
        hairStyle = AvatarHairStyle.SPIKY_NEON,
        outfitStyle = AvatarOutfitStyle.CYBER_GAMER,
        accessory = AvatarAccessory.HEADPHONES,
        animation = AvatarAnimation.DANCE_GROOVE,
        expression = AvatarExpression.EXCITED,
        roomEnvironment = RoomEnvironment.CODING_LAB,
        primaryHex = "#00E5FF",
        secondaryHex = "#EC4899",
        skinToneHex = "#F5C6A5",
        hairColorHex = "#1E1B4B",
        roomGlowHex = "#DB2777",
        voiceChanger = VoiceChangerPreset.ANIME_CHIBI
    );

    fun toAvatarConfig(): AvatarConfig = AvatarConfig(
        id = "preset_${name.lowercase()}",
        avatarName = "Maya • $title",
        archetype = archetype,
        hairStyle = hairStyle,
        outfitStyle = outfitStyle,
        accessory = accessory,
        animation = animation,
        expression = expression,
        roomEnvironment = roomEnvironment,
        primaryHex = primaryHex,
        secondaryHex = secondaryHex,
        skinToneHex = skinToneHex,
        hairColorHex = hairColorHex,
        roomGlowHex = roomGlowHex,
        voiceChanger = voiceChanger,
        styleNotes = subtitle
    )
}

enum class StudioSectionTab(val label: String) {
    AVATAR_CREATOR("3D Avatar"),
    STORY_MODE("AI Story"),
    MEMORY_BRAIN("Memory"),
    RESUME_STUDIO("Resume & Social")
}
