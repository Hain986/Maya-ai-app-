package com.example.ui.theme

import androidx.compose.ui.graphics.Color

data class MayaThemePreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val background: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val onBackground: Color,
    val onSurfaceVariant: Color,
    val glow: Color,
    val isLight: Boolean = false
)

object MayaThemeRegistry {
    const val CUSTOM_THEME_ID = "custom_theme"

    // 16 Premium Jarvis & Holographic Themes
    val presets: List<MayaThemePreset> = listOf(
        MayaThemePreset(
            id = "arc_reactor",
            name = "Arc Reactor",
            subtitle = "Iconic Jarvis Cyan",
            primary = Color(0xFF00E5FF),
            secondary = Color(0xFF7C4DFF),
            tertiary = Color(0xFF00FFA3),
            background = Color(0xFF050A14),
            surface = Color(0xFF0B1324),
            surfaceElevated = Color(0xFF111C33),
            onBackground = Color(0xFFEAF6FF),
            onSurfaceVariant = Color(0xFF8AA8C7),
            glow = Color(0xFF00E5FF)
        ),
        MayaThemePreset(
            id = "stark_gold",
            name = "Stark Mark",
            subtitle = "Crimson & Gold HUD",
            primary = Color(0xFFFFB300),
            secondary = Color(0xFFFF3D57),
            tertiary = Color(0xFFFFE082),
            background = Color(0xFF120709),
            surface = Color(0xFF1C0C10),
            surfaceElevated = Color(0xFF281217),
            onBackground = Color(0xFFFFF4E6),
            onSurfaceVariant = Color(0xFFD1A49D),
            glow = Color(0xFFFFB300)
        ),
        MayaThemePreset(
            id = "ultron_crimson",
            name = "Ultron Core",
            subtitle = "Neural Red Matrix",
            primary = Color(0xFFFF2E4D),
            secondary = Color(0xFFFF6D00),
            tertiary = Color(0xFFFF8A80),
            background = Color(0xFF0B0406),
            surface = Color(0xFF17090D),
            surfaceElevated = Color(0xFF230E15),
            onBackground = Color(0xFFFFEBEE),
            onSurfaceVariant = Color(0xFFC98A95),
            glow = Color(0xFFFF2E4D)
        ),
        MayaThemePreset(
            id = "nebula_violet",
            name = "Nebula AI",
            subtitle = "Deep Violet Hologram",
            primary = Color(0xFFB388FF),
            secondary = Color(0xFF00E5FF),
            tertiary = Color(0xFFFF4081),
            background = Color(0xFF090614),
            surface = Color(0xFF120C26),
            surfaceElevated = Color(0xFF1C1438),
            onBackground = Color(0xFFF3EBFF),
            onSurfaceVariant = Color(0xFFA799C7),
            glow = Color(0xFFB388FF)
        ),
        MayaThemePreset(
            id = "emerald_matrix",
            name = "Matrix Pulse",
            subtitle = "Cyber Emerald Grid",
            primary = Color(0xFF00E676),
            secondary = Color(0xFF00BFA5),
            tertiary = Color(0xFF69F0AE),
            background = Color(0xFF030D08),
            surface = Color(0xFF081A11),
            surfaceElevated = Color(0xFF0E291B),
            onBackground = Color(0xFFE5FFF2),
            onSurfaceVariant = Color(0xFF7CB89B),
            glow = Color(0xFF00E676)
        ),
        MayaThemePreset(
            id = "cyberpunk_neon",
            name = "Night City",
            subtitle = "Neon Magenta & Volt",
            primary = Color(0xFFFF00A8),
            secondary = Color(0xFF00F0FF),
            tertiary = Color(0xFFFFEA00),
            background = Color(0xFF0B0516),
            surface = Color(0xFF150B29),
            surfaceElevated = Color(0xFF20123D),
            onBackground = Color(0xFFFBEBFF),
            onSurfaceVariant = Color(0xFFB692CC),
            glow = Color(0xFFFF00A8)
        ),
        MayaThemePreset(
            id = "solar_flare",
            name = "Solar Flare",
            subtitle = "Orbital Amber Glow",
            primary = Color(0xFFFF9100),
            secondary = Color(0xFFFFD600),
            tertiary = Color(0xFFFF5252),
            background = Color(0xFF110A03),
            surface = Color(0xFF1D1206),
            surfaceElevated = Color(0xFF2B1B0A),
            onBackground = Color(0xFFFFF5E8),
            onSurfaceVariant = Color(0xFFC9A67D),
            glow = Color(0xFFFF9100)
        ),
        MayaThemePreset(
            id = "arctic_frost",
            name = "Arctic Glass",
            subtitle = "Crisp Daylight HUD",
            primary = Color(0xFF0077CC),
            secondary = Color(0xFF00A896),
            tertiary = Color(0xFF5E60CE),
            background = Color(0xFFF2F7FC),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFE3EEF8),
            onBackground = Color(0xFF0E1B2B),
            onSurfaceVariant = Color(0xFF516A85),
            glow = Color(0xFF0096FF),
            isLight = true
        ),
        MayaThemePreset(
            id = "cobalt_stealth",
            name = "Stealth Ops",
            subtitle = "Tactical Navy Blue",
            primary = Color(0xFF448AFF),
            secondary = Color(0xFF40C4FF),
            tertiary = Color(0xFF64FFDA),
            background = Color(0xFF050811),
            surface = Color(0xFF0B1122),
            surfaceElevated = Color(0xFF121C36),
            onBackground = Color(0xFFE8F0FF),
            onSurfaceVariant = Color(0xFF8498C2),
            glow = Color(0xFF448AFF)
        ),
        MayaThemePreset(
            id = "quantum_rose",
            name = "Quantum Rose",
            subtitle = "Iridescent Blush AI",
            primary = Color(0xFFFF5E8E),
            secondary = Color(0xFF9D4EDD),
            tertiary = Color(0xFFFFB5C2),
            background = Color(0xFF12060D),
            surface = Color(0xFF1E0B16),
            surfaceElevated = Color(0xFF2C1121),
            onBackground = Color(0xFFFFEEF4),
            onSurfaceVariant = Color(0xFFC98FA5),
            glow = Color(0xFFFF5E8E)
        ),
        MayaThemePreset(
            id = "hologram_mint",
            name = "Holo Mint",
            subtitle = "Bio-Luminescent Teal",
            primary = Color(0xFF2DE2E6),
            secondary = Color(0xFF00F5D4),
            tertiary = Color(0xFF3A86FF),
            background = Color(0xFF041012),
            surface = Color(0xFF091C20),
            surfaceElevated = Color(0xFF0E2B30),
            onBackground = Color(0xFFE6FFFF),
            onSurfaceVariant = Color(0xFF7CB7BE),
            glow = Color(0xFF2DE2E6)
        ),
        MayaThemePreset(
            id = "royal_amethyst",
            name = "Amethyst",
            subtitle = "Regal Indigo Core",
            primary = Color(0xFFD580FF),
            secondary = Color(0xFF7B2CBF),
            tertiary = Color(0xFF4CC9F0),
            background = Color(0xFF0D0514),
            surface = Color(0xFF170B24),
            surfaceElevated = Color(0xFF231136),
            onBackground = Color(0xFFF6EBFF),
            onSurfaceVariant = Color(0xFFB090C9),
            glow = Color(0xFFD580FF)
        ),
        MayaThemePreset(
            id = "titanium_silver",
            name = "Titanium",
            subtitle = "Monochrome Chrome",
            primary = Color(0xFFDCE4EC),
            secondary = Color(0xFF78909C),
            tertiary = Color(0xFF80D8FF),
            background = Color(0xFF0A0C0E),
            surface = Color(0xFF14181D),
            surfaceElevated = Color(0xFF1E242B),
            onBackground = Color(0xFFF4F7FA),
            onSurfaceVariant = Color(0xFF93A0AD),
            glow = Color(0xFFB0BEC5)
        ),
        MayaThemePreset(
            id = "sunset_synth",
            name = "Synthwave",
            subtitle = "Vapor Horizon Glow",
            primary = Color(0xFFFF6B6B),
            secondary = Color(0xFFFFD93D),
            tertiary = Color(0xFFC77DFF),
            background = Color(0xFF120816),
            surface = Color(0xFF1E0E24),
            surfaceElevated = Color(0xFF2B1533),
            onBackground = Color(0xFFFFF0F3),
            onSurfaceVariant = Color(0xFFC492A8),
            glow = Color(0xFFFF6B6B)
        ),
        MayaThemePreset(
            id = "obsidian_lime",
            name = "Volt Lime",
            subtitle = "High-Energy Acid",
            primary = Color(0xFFC6FF00),
            secondary = Color(0xFF00E5FF),
            tertiary = Color(0xFF76FF03),
            background = Color(0xFF080B04),
            surface = Color(0xFF101708),
            surfaceElevated = Color(0xFF19240D),
            onBackground = Color(0xFFF4FFE6),
            onSurfaceVariant = Color(0xFF9AB57A),
            glow = Color(0xFFC6FF00)
        ),
        MayaThemePreset(
            id = "pearl_aura",
            name = "Pearl Aura",
            subtitle = "Warm Studio Light",
            primary = Color(0xFF5B4BFF),
            secondary = Color(0xFFFF5E7E),
            tertiary = Color(0xFF00B4D8),
            background = Color(0xFFF8F7FC),
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0xFFEDEAF8),
            onBackground = Color(0xFF18152B),
            onSurfaceVariant = Color(0xFF635E80),
            glow = Color(0xFF5B4BFF),
            isLight = true
        )
    )

    fun resolve(
        themeId: String,
        customPrimaryHex: String = "#00E5FF",
        customSecondaryHex: String = "#7C4DFF",
        customBackgroundHex: String = "#060B18"
    ): MayaThemePreset {
        if (themeId == CUSTOM_THEME_ID) {
            val p = parseHexColor(customPrimaryHex, Color(0xFF00E5FF))
            val s = parseHexColor(customSecondaryHex, Color(0xFF7C4DFF))
            val bg = parseHexColor(customBackgroundHex, Color(0xFF060B18))
            val lum = (0.299f * bg.red + 0.587f * bg.green + 0.114f * bg.blue)
            val isLightBg = lum > 0.55f
            val surf = if (isLightBg) Color.White else blendColors(bg, Color.White, 0.06f)
            val elev = if (isLightBg) blendColors(bg, Color.Black, 0.06f) else blendColors(bg, Color.White, 0.12f)
            return MayaThemePreset(
                id = CUSTOM_THEME_ID,
                name = "Custom HUD",
                subtitle = "User Neural Matrix",
                primary = p,
                secondary = s,
                tertiary = blendColors(p, s, 0.5f),
                background = bg,
                surface = surf,
                surfaceElevated = elev,
                onBackground = if (isLightBg) Color(0xFF101828) else Color(0xFFF2F7FF),
                onSurfaceVariant = if (isLightBg) Color(0xFF4B5565) else Color(0xFF94A8C4),
                glow = p,
                isLight = isLightBg
            )
        }
        return presets.firstOrNull { it.id == themeId } ?: presets.first()
    }

    fun parseHexColor(hex: String, fallback: Color): Color {
        return try {
            val clean = hex.trim().removePrefix("#")
            if (clean.length == 6) {
                Color(("FF$clean").toLong(16))
            } else if (clean.length == 8) {
                Color(clean.toLong(16))
            } else {
                fallback
            }
        } catch (_: Exception) {
            fallback
        }
    }

    fun colorToHex(color: Color): String {
        val r = (color.red * 255).toInt().coerceIn(0, 255)
        val g = (color.green * 255).toInt().coerceIn(0, 255)
        val b = (color.blue * 255).toInt().coerceIn(0, 255)
        return String.format("#%02X%02X%02X", r, g, b)
    }

    private fun blendColors(a: Color, b: Color, ratio: Float): Color {
        val inv = 1f - ratio
        return Color(
            red = a.red * inv + b.red * ratio,
            green = a.green * inv + b.green * ratio,
            blue = a.blue * inv + b.blue * ratio,
            alpha = 1f
        )
    }
}
