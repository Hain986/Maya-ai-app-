package com.example.system

import android.content.Context
import android.util.Log
import androidx.annotation.OptIn
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.model.FaceTrackingPose
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import java.util.concurrent.Executors
import kotlin.math.abs

private const val TAG = "FaceTrackingAnalyzer"

/**
 * Pure Kotlin pose smoothing & landmark-to-avatar mapper so ML Kit angles and
 * landmark geometry can be unit-tested deterministically on JVM.
 */
object FaceLandmarkPoseMapper {

    fun mapDetectedFace(
        previous: FaceTrackingPose,
        eulerX: Float,
        eulerY: Float,
        eulerZ: Float,
        leftEyeOpenProb: Float?,
        rightEyeOpenProb: Float?,
        smileProb: Float?,
        noseNormalizedOffsetX: Float?,
        landmarkCount: Int,
        trackingId: Int?,
        isFrontCamera: Boolean = true
    ): FaceTrackingPose {
        val yawSign = if (isFrontCamera) -1f else 1f
        val rollSign = if (isFrontCamera) -1f else 1f

        val baseYaw = (eulerY * yawSign).coerceIn(-35f, 35f)
        // Fuse nose-bridge horizontal asymmetry from ML Kit facial landmarks when available
        val targetYaw = if (noseNormalizedOffsetX != null) {
            val landmarkYaw = (noseNormalizedOffsetX * yawSign * 40f).coerceIn(-35f, 35f)
            (baseYaw * 0.78f + landmarkYaw * 0.22f).coerceIn(-35f, 35f)
        } else {
            baseYaw
        }

        // Positive headEulerAngleX means tilting chin up; invert to align with Compose Y-down pitch
        val targetPitch = (-eulerX).coerceIn(-25f, 25f)
        val targetRoll = (eulerZ * rollSign).coerceIn(-28f, 28f)

        // Mirror left/right eyes when facing the front camera so winks match mirror view
        val rawMirrorLeftEye = (if (isFrontCamera) rightEyeOpenProb else leftEyeOpenProb)?.coerceIn(0f, 1f) ?: 1f
        val rawMirrorRightEye = (if (isFrontCamera) leftEyeOpenProb else rightEyeOpenProb)?.coerceIn(0f, 1f) ?: 1f
        val targetSmile = smileProb?.coerceIn(0f, 1f) ?: 0f

        val alphaPose = 0.36f
        val alphaExpr = 0.42f

        val smoothedYaw = lerp(previous.yawDegrees, targetYaw, alphaPose)
        val smoothedPitch = lerp(previous.pitchDegrees, targetPitch, alphaPose)
        val smoothedRoll = lerp(previous.rollDegrees, targetRoll, alphaPose)
        val smoothedLeftEye = lerp(previous.leftEyeOpen, rawMirrorLeftEye, 0.55f)
        val smoothedRightEye = lerp(previous.rightEyeOpen, rawMirrorRightEye, 0.55f)
        val smoothedSmile = lerp(previous.smileProbability, targetSmile, alphaExpr)

        val angleDelta = abs(targetYaw - previous.yawDegrees) +
            abs(targetPitch - previous.pitchDegrees) +
            abs(targetRoll - previous.rollDegrees)
        val targetEnergy = ((angleDelta / 18f) + smoothedSmile * 0.45f).coerceIn(0f, 1f)
        val smoothedEnergy = lerp(previous.expressionEnergy, targetEnergy, alphaExpr)

        return FaceTrackingPose(
            yawDegrees = smoothedYaw,
            pitchDegrees = smoothedPitch,
            rollDegrees = smoothedRoll,
            leftEyeOpen = smoothedLeftEye,
            rightEyeOpen = smoothedRightEye,
            smileProbability = smoothedSmile,
            expressionEnergy = smoothedEnergy,
            landmarkCount = landmarkCount,
            trackingId = trackingId,
            faceDetected = true
        )
    }

    fun decayWhenNoFace(previous: FaceTrackingPose): FaceTrackingPose {
        return FaceTrackingPose(
            yawDegrees = previous.yawDegrees * 0.85f,
            pitchDegrees = previous.pitchDegrees * 0.85f,
            rollDegrees = previous.rollDegrees * 0.85f,
            leftEyeOpen = lerp(previous.leftEyeOpen, 1f, 0.25f),
            rightEyeOpen = lerp(previous.rightEyeOpen, 1f, 0.25f),
            smileProbability = previous.smileProbability * 0.82f,
            expressionEnergy = previous.expressionEnergy * 0.78f,
            landmarkCount = 0,
            trackingId = null,
            faceDetected = false
        )
    }

    private fun lerp(start: Float, target: Float, fraction: Float): Float =
        start + (target - start) * fraction
}

/**
 * Real-time CameraX + Google ML Kit Face Detection analyzer.
 * Tracks 3D head Euler angles (Yaw/Pitch/Roll), facial landmarks (eyes, nose, cheeks, ears, mouth),
 * independent eye openness, and smile classification to drive the 3D Avatar in real time.
 */
class FaceTrackingAnalyzer(
    private val context: Context,
    private val onPoseUpdated: (FaceTrackingPose) -> Unit,
    private val onError: (String) -> Unit
) {
    private val executor = Executors.newSingleThreadExecutor()
    private var cameraProvider: ProcessCameraProvider? = null
    private var detector: FaceDetector? = null
    private var currentPose = FaceTrackingPose()
    private var usingFrontCamera = true
    @Volatile
    private var released = false

    fun start(lifecycleOwner: LifecycleOwner) {
        released = false
        val options = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.18f)
            .enableTracking()
            .build()

        detector = FaceDetection.getClient(options)

        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            if (released) return@addListener
            try {
                val provider = providerFuture.get()
                cameraProvider = provider
                val hasFront = provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                usingFrontCamera = hasFront
                val selector = if (hasFront) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { useCase ->
                        useCase.setAnalyzer(executor) { imageProxy ->
                            analyzeFaceFrame(imageProxy)
                        }
                    }

                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, analysis)
                Log.d(TAG, "ML Kit 3D Face Landmark Tracking active (frontCamera=$usingFrontCamera).")
            } catch (e: Exception) {
                Log.e(TAG, "Unable to start ML Kit face tracking", e)
                onError(e.localizedMessage ?: "Camera unavailable for ML Kit face tracking.")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun stop() {
        try {
            cameraProvider?.unbindAll()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping face tracking", e)
        }
    }

    fun release() {
        released = true
        stop()
        try {
            detector?.close()
        } catch (e: Exception) {
            Log.w(TAG, "Error closing ML Kit FaceDetector", e)
        }
        detector = null
        executor.shutdown()
    }

    @OptIn(ExperimentalGetImage::class)
    private fun analyzeFaceFrame(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image
        val activeDetector = detector
        if (released || mediaImage == null || activeDetector == null) {
            imageProxy.close()
            return
        }

        val inputImage = try {
            InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        } catch (e: Exception) {
            Log.w(TAG, "Failed creating ML Kit InputImage", e)
            imageProxy.close()
            return
        }

        activeDetector.process(inputImage)
            .addOnSuccessListener { faces ->
                if (released) return@addOnSuccessListener
                val primaryFace = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                if (primaryFace != null) {
                    currentPose = mapMlKitFace(primaryFace)
                } else {
                    currentPose = FaceLandmarkPoseMapper.decayWhenNoFace(currentPose)
                }
                onPoseUpdated(currentPose)
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "ML Kit face detection frame failed", e)
            }
            .addOnCompleteListener {
                imageProxy.close()
            }
    }

    private fun mapMlKitFace(face: Face): FaceTrackingPose {
        val leftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position
        val rightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position
        val nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position

        val noseOffsetNorm = if (leftEye != null && rightEye != null && nose != null) {
            val eyeMidX = (leftEye.x + rightEye.x) * 0.5f
            val eyeSpan = abs(rightEye.x - leftEye.x).coerceAtLeast(12f)
            ((nose.x - eyeMidX) / eyeSpan).coerceIn(-1f, 1f)
        } else {
            null
        }

        return FaceLandmarkPoseMapper.mapDetectedFace(
            previous = currentPose,
            eulerX = face.headEulerAngleX,
            eulerY = face.headEulerAngleY,
            eulerZ = face.headEulerAngleZ,
            leftEyeOpenProb = face.leftEyeOpenProbability,
            rightEyeOpenProb = face.rightEyeOpenProbability,
            smileProb = face.smilingProbability,
            noseNormalizedOffsetX = noseOffsetNorm,
            landmarkCount = face.allLandmarks.size,
            trackingId = face.trackingId,
            isFrontCamera = usingFrontCamera
        )
    }
}
