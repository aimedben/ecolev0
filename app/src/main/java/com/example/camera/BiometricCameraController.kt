package com.example.camera

import android.content.Context
import android.util.Size as AndroidSize
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.example.metrics.LatencyStage
import com.example.metrics.PerformanceMetricsTracker
import java.util.concurrent.Executor
import java.util.concurrent.atomic.AtomicLong

data class BoundCameraHandles(
    val provider: ProcessCameraProvider,
    val imageCapture: ImageCapture,
    val usingFrontCamera: Boolean,
    val bindToken: Long
)

/**
 * Manages CameraX Preview + ImageAnalysis (+ optional ImageCapture) binding and records camera init latency.
 * Uses a monotonic [bindToken] so stale disposals (e.g. toggling fullscreen) never unbind a newer session.
 */
object BiometricCameraController {

    private val nextBindToken = AtomicLong(0L)
    private val activeBindToken = AtomicLong(0L)

    fun bind(
        context: Context,
        lifecycleOwner: LifecycleOwner,
        previewView: PreviewView,
        executor: Executor,
        analyzer: ImageAnalysis.Analyzer,
        preferFrontCamera: Boolean,
        highResolution: Boolean,
        metricsTracker: PerformanceMetricsTracker,
        includeImageCapture: Boolean = true,
        isCancelled: () -> Boolean = { false },
        onBound: (BoundCameraHandles) -> Unit,
        onNoCamera: () -> Unit,
        onError: (Throwable) -> Unit
    ) {
        val bindStartMs = System.currentTimeMillis()
        val myToken = nextBindToken.incrementAndGet()
        activeBindToken.set(myToken)

        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            if (isCancelled() || activeBindToken.get() != myToken) {
                return@addListener
            }
            try {
                val cameraProvider = future.get()
                val preview = Preview.Builder().build().also {
                    it.surfaceProvider = previewView.surfaceProvider
                }

                val targetSize = if (highResolution) AndroidSize(960, 540) else AndroidSize(640, 360)
                val resolutionSelector = ResolutionSelector.Builder()
                    .setAspectRatioStrategy(AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY)
                    .setResolutionStrategy(
                        ResolutionStrategy(
                            targetSize,
                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                        )
                    )
                    .build()

                val imageAnalysis = ImageAnalysis.Builder()
                    .setResolutionSelector(resolutionSelector)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .apply { setAnalyzer(executor, analyzer) }

                val imageCapture = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setResolutionSelector(resolutionSelector)
                    .build()

                val useFront = preferFrontCamera &&
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_FRONT_CAMERA)
                val selector = when {
                    useFront -> CameraSelector.DEFAULT_FRONT_CAMERA
                    cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA) ->
                        CameraSelector.DEFAULT_BACK_CAMERA
                    else -> null
                }

                if (selector == null) {
                    onNoCamera()
                    return@addListener
                }

                if (isCancelled() || activeBindToken.get() != myToken) {
                    return@addListener
                }

                cameraProvider.unbindAll()
                if (includeImageCapture) {
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        imageAnalysis,
                        imageCapture
                    )
                } else {
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        selector,
                        preview,
                        imageAnalysis
                    )
                }

                val initMs = (System.currentTimeMillis() - bindStartMs).coerceAtLeast(1L)
                metricsTracker.recordDuration(LatencyStage.CAMERA_INIT, initMs)

                onBound(
                    BoundCameraHandles(
                        provider = cameraProvider,
                        imageCapture = imageCapture,
                        usingFrontCamera = useFront,
                        bindToken = myToken
                    )
                )
            } catch (t: Throwable) {
                if (!isCancelled() && activeBindToken.get() == myToken) {
                    onError(t)
                }
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun unbindIfCurrent(handles: BoundCameraHandles?) {
        if (handles == null) return
        if (activeBindToken.get() == handles.bindToken) {
            runCatching { handles.provider.unbindAll() }
        }
    }
}
