package com.example.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Maya3DModelPresetTest {

    @Test
    fun allTenMayaPresetsHaveUniqueNumbersAndDistinctConfigs() {
        val presets = Maya3DModelPreset.entries
        assertEquals(10, presets.size)

        val numbers = presets.map { it.number }
        assertEquals((1..10).toList(), numbers)

        val titles = presets.map { it.title }.toSet()
        assertEquals(10, titles.size)

        presets.forEach { preset ->
            val config = preset.toAvatarConfig()
            assertTrue(config.avatarName.contains(preset.title))
            assertEquals(preset.outfitStyle, config.outfitStyle)
            assertEquals(preset.accessory, config.accessory)
            assertEquals(preset.voiceChanger, config.voiceChanger)
            assertEquals(preset.roomEnvironment, config.roomEnvironment)
        }
    }
}
