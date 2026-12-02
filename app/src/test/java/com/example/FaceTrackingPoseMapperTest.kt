package com.example

import com.example.model.FaceTrackingPose
import com.example.system.FaceLandmarkPoseMapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FaceTrackingPoseMapperTest {

    @Test
    fun mapsEulerAnglesAndFacialLandmarksWithFrontCameraMirroring() {
        val initial = FaceTrackingPose()
        val updated = FaceLandmarkPoseMapper.mapDetectedFace(
            previous = initial,
            eulerX = -15f,
            eulerY = 20f,
            eulerZ = 10f,
            leftEyeOpenProb = 0.95f,
            rightEyeOpenProb = 0.10f,
            smileProb = 0.85f,
            noseNormalizedOffsetX = 0.25f,
            landmarkCount = 8,
            trackingId = 42,
            isFrontCamera = true
        )

        assertTrue(updated.faceDetected)
        assertEquals(8, updated.landmarkCount)
        assertEquals(42, updated.trackingId)
        assertTrue("Front camera yaw should mirror negatively", updated.yawDegrees < 0f)
        assertTrue("Looking down (-eulerX) yields positive screen pitch", updated.pitchDegrees > 0f)
        assertTrue("Front camera roll mirrors tilt", updated.rollDegrees < 0f)
        // Right anatomical eye (0.10) maps to mirrored left eye (< right eye)
        assertTrue("Mirrored wink should close left eye more than right eye", updated.leftEyeOpen < updated.rightEyeOpen)
        assertTrue("Smile classification should raise smile probability", updated.smileProbability > 0.2f)
    }

    @Test
    fun clampsExtremeEulerAnglesAndDecaysCleanlyWhenFaceLost() {
        val mapped = FaceLandmarkPoseMapper.mapDetectedFace(
            previous = FaceTrackingPose(yawDegrees = -25f, pitchDegrees = 20f, rollDegrees = -20f),
            eulerX = 80f,
            eulerY = 85f,
            eulerZ = 75f,
            leftEyeOpenProb = null,
            rightEyeOpenProb = null,
            smileProb = null,
            noseNormalizedOffsetX = null,
            landmarkCount = 5,
            trackingId = null,
            isFrontCamera = true
        )

        assertTrue(mapped.yawDegrees in -35f..35f)
        assertTrue(mapped.pitchDegrees in -25f..25f)
        assertTrue(mapped.rollDegrees in -28f..28f)

        val decayed = FaceLandmarkPoseMapper.decayWhenNoFace(mapped)
        assertFalse(decayed.faceDetected)
        assertEquals(0, decayed.landmarkCount)
        assertTrue(kotlin.math.abs(decayed.yawDegrees) < kotlin.math.abs(mapped.yawDegrees))
    }
}
