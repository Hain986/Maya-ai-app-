package com.example.system

import android.content.Context
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.Executors
import kotlin.math.abs

enum class GestureScrollDirection {
    UP,
    DOWN
}

private const val TAG = "CameraGestureScroll"

class CameraGestureScrollListener(
    private val context: Context,
    private val onGestureDetected: (GestureScrollDirection) -> Unit,
    private val onError: (String) -> Unit
) {
    private val executor = Executors.newSingleThreadExecutor()
    private var cameraProvider: ProcessCameraProvider? = null
    private var previousCentroidY: Float? = null
    private var smoothedVelocityY: Float = 0f
    private var lastTriggerMs: Long = 0L

    fun start(lifecycleOwner: LifecycleOwner) {
        val providerFuture = ProcessCameraProvider.getInstance(context)
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                cameraProvider = provider
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { useCase ->
                        useCase.setAnalyzer(executor) { image ->
                            analyzeFrame(image)
                        }
                    }

                val selector = if (provider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)) {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                } else {
                    CameraSelector.DEFAULT_BACK_CAMERA
                }

                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, analysis)
                Log.d(TAG, "Camera hand-gesture scroll listener started.")
            } catch (e: Exception) {
                Log.e(TAG, "Failed to bind CameraX gesture analyzer", e)
                onError(e.localizedMessage ?: "Camera gesture listener unavailable on this device.")
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun stop() {
        try {
            cameraProvider?.unbindAll()
        } catch (e: Exception) {
            Log.w(TAG, "Error stopping CameraX provider", e)
        }
        previousCentroidY = null
        smoothedVelocityY = 0f
    }

    fun release() {
        stop()
        executor.shutdown()
    }

    private fun analyzeFrame(image: ImageProxy) {
        try {
            val yPlane = image.planes[0]
            val buffer = yPlane.buffer
            val rowStride = yPlane.rowStride
            val width = image.width
            val height = image.height

            // Sample a sparse grid to compute the bright foreground centroid Y (0f..1f)
            var weightedY = 0.0
            var totalWeight = 0.0
            val stepX = (width / 24).coerceAtLeast(4)
            val stepY = (height / 24).coerceAtLeast(4)

            var row = 0
            while (row < height) {
                val rowOffset = row * rowStride
                var col = 0
                while (col < width) {
                    val idx = rowOffset + col
                    if (idx < buffer.limit()) {
                        val luma = buffer.get(idx).toInt() and 0xFF
                        // Emphasize hand/foreground luminance regions
                        if (luma > 95) {
                            val weight = (luma - 95).toDouble()
                            weightedY += (row.toDouble() / height.toDouble()) * weight
                            totalWeight += weight
                        }
                    }
                    col += stepX
                }
                row += stepY
            }

            if (totalWeight > 500.0) {
                val centroidY = (weightedY / totalWeight).toFloat()
                val prev = previousCentroidY
                if (prev != null) {
                    val delta = centroidY - prev
                    smoothedVelocityY = smoothedVelocityY * 0.55f + delta * 0.45f
                    val now = System.currentTimeMillis()
                    if (now - lastTriggerMs > 850L && abs(smoothedVelocityY) > 0.032f) {
                        lastTriggerMs = now
                        // Hand sweeps up (negative delta) -> scroll content DOWN; sweeps down -> scroll content UP
                        val dir = if (smoothedVelocityY < 0f) {
                            GestureScrollDirection.DOWN
                        } else {
                            GestureScrollDirection.UP
                        }
                        smoothedVelocityY = 0f
                        onGestureDetected(dir)
                    }
                }
                previousCentroidY = centroidY
            }
        } catch (e: Exception) {
            Log.w(TAG, "Frame gesture analysis skipped", e)
        } finally {
            image.close()
        }
    }
}
