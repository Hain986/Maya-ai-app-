package com.example

import com.example.voice.OfflineCommandAction
import com.example.voice.OfflineKeywordDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class OfflineKeywordDetectorTest {

    @Test
    fun `detects exact offline commands`() {
        val torchOn = OfflineKeywordDetector.detect("torch on")
        assertNotNull(torchOn)
        assertEquals(OfflineCommandAction.TORCH_ON, torchOn?.action)

        val scrollDown = OfflineKeywordDetector.detect("scroll down")
        assertNotNull(scrollDown)
        assertEquals(OfflineCommandAction.SCROLL_DOWN, scrollDown?.action)

        val gps = OfflineKeywordDetector.detect("live location")
        assertNotNull(gps)
        assertEquals(OfflineCommandAction.CHECK_LOCATION, gps?.action)
    }

    @Test
    fun `detects misheard or fuzzy voice commands locally`() {
        val fuzzyFlash = OfflineKeywordDetector.detect("fleshlight on")
        assertNotNull(fuzzyFlash)
        assertEquals(OfflineCommandAction.TORCH_ON, fuzzyFlash?.action)

        val fuzzyWifi = OfflineKeywordDetector.detect("wify settings")
        assertNotNull(fuzzyWifi)
        assertEquals(OfflineCommandAction.OPEN_WIFI_SETTINGS, fuzzyWifi?.action)

        val fuzzyBluetooth = OfflineKeywordDetector.detect("open blutooth")
        assertNotNull(fuzzyBluetooth)
        assertEquals(OfflineCommandAction.OPEN_BLUETOOTH_SETTINGS, fuzzyBluetooth?.action)

        val fuzzyCamera = OfflineKeywordDetector.detect("open camra")
        assertNotNull(fuzzyCamera)
        assertEquals(OfflineCommandAction.OPEN_CAMERA, fuzzyCamera?.action)
    }

    @Test
    fun `extracts alarm timer and call parameters`() {
        val alarm = OfflineKeywordDetector.detect("set alarm 6:30 pm")
        assertNotNull(alarm)
        assertEquals(OfflineCommandAction.SET_ALARM, alarm?.action)
        assertEquals(18, alarm?.alarmHour)
        assertEquals(30, alarm?.alarmMinute)

        val timer = OfflineKeywordDetector.detect("set timer 10 minutes")
        assertNotNull(timer)
        assertEquals(OfflineCommandAction.SET_TIMER, timer?.action)
        assertEquals(600, timer?.timerSeconds)

        val dial = OfflineKeywordDetector.detect("call 9876543210")
        assertNotNull(dial)
        assertEquals(OfflineCommandAction.OPEN_DIALER, dial?.action)
        assertEquals("9876543210", dial?.dialPhone)
    }

    @Test
    fun `selects matching candidate from ASR alternatives`() {
        val match = OfflineKeywordDetector.detect(
            primaryInput = "tarch on",
            alternatives = listOf("torch on", "torches on")
        )
        assertNotNull(match)
        assertEquals(OfflineCommandAction.TORCH_ON, match?.action)
    }

    @Test
    fun `does not false trigger on long conversational AI prompts`() {
        val question = OfflineKeywordDetector.detect(
            "Can you write a detailed Kotlin Coroutines guide explaining structured concurrency and Flow operators?"
        )
        assertNull(question)
    }
}
