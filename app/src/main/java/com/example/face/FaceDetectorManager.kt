package com.example.face

import android.graphics.Bitmap
import androidx.camera.core.ImageProxy
import com.example.vision.ZxBarcodeScanner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Pure face detection wrapper over Google ML Kit Face Detection & ZXing Barcode Scanning.
 * Never performs identity recognition: keeps detection strictly decoupled from matching.
 */
class FaceDetectorManager {

    private val liveOptions = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
        .setMinFaceSize(0.08f)
        .enableTracking()
        .build()

    private val accurateOptions = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
        .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
        .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
        .setMinFaceSize(0.10f)
        .build()

    val liveDetector: FaceDetector by lazy {
        FaceDetection.getClient(liveOptions)
    }

    val accurateDetector: FaceDetector by lazy {
        FaceDetection.getClient(accurateOptions)
    }

    fun decodeBarcode(imageProxy: ImageProxy): String? =
        ZxBarcodeScanner.decodeFromImageProxy(imageProxy)

    fun decodeBarcode(bitmap: Bitmap): String? =
        ZxBarcodeScanner.decodeFromBitmap(bitmap)

    suspend fun detectAccurate(image: InputImage): List<Face> =
        processWith(accurateDetector, image)

    suspend fun detectLive(image: InputImage): List<Face> =
        processWith(liveDetector, image)

    private suspend fun processWith(detector: FaceDetector, image: InputImage): List<Face> =
        suspendCancellableCoroutine { cont ->
            detector.process(image)
                .addOnSuccessListener { faces ->
                    if (cont.isActive) cont.resume(faces)
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(emptyList())
                }
        }

    fun close() {
        runCatching { liveDetector.close() }
        runCatching { accurateDetector.close() }
    }
}
