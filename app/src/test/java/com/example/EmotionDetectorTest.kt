package com.example

import com.example.model.DetectedUserMood
import com.example.system.EmotionDetector
import org.junit.Assert.assertEquals
import org.junit.Test

class EmotionDetectorTest {

    @Test
    fun detectsHappyAndExcitedMoodsAcrossEnglishAndHinglish() {
        assertEquals(DetectedUserMood.HAPPY, EmotionDetector.detectUserMood("Bahut khush hu aaj, amazing day!"))
        assertEquals(DetectedUserMood.EXCITED, EmotionDetector.detectUserMood("Awesome! Let's go woohoo!"))
    }

    @Test
    fun detectsSadStressedAngryAndAffectionateMoods() {
        assertEquals(DetectedUserMood.SAD, EmotionDetector.detectUserMood("Aaj bahut udaas aur lonely lag raha hai"))
        assertEquals(DetectedUserMood.STRESSED, EmotionDetector.detectUserMood("Bahut tension aur headache hai exam se"))
        assertEquals(DetectedUserMood.ANGRY, EmotionDetector.detectUserMood("Bahut gussa aa raha hai why is this broken"))
        assertEquals(DetectedUserMood.AFFECTIONATE, EmotionDetector.detectUserMood("Thank you so much Maya, love you!"))
    }

    @Test
    fun detectsCuriousAndNeutralMoods() {
        assertEquals(DetectedUserMood.CURIOUS, EmotionDetector.detectUserMood("How does quantum computing work?"))
        assertEquals(DetectedUserMood.NEUTRAL, EmotionDetector.detectUserMood("Open settings"))
    }
}
