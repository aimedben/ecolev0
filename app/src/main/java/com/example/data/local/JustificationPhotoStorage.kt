package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Stores compressed local JPEG copies of medical certificates or parent notes
 * selected via the zero-permission Android Photo Picker so justifications persist
 * reliably without holding expiring content:// URI grants.
 */
object JustificationPhotoStorage {

    private const val DIR_NAME = "justifications"
    private const val MAX_DIMENSION_PX = 1280
    private const val JPEG_QUALITY = 82

    suspend fun saveJustificationPhoto(
        context: Context,
        sourceUri: Uri,
        studentId: Int,
        recordId: Int
    ): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: return@withContext null
            if (bytes.isEmpty()) return@withContext null

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sampleSize = 1
            while (max(bounds.outWidth / sampleSize, bounds.outHeight / sampleSize) > MAX_DIMENSION_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                ?: return@withContext null

            val finalBitmap = scaleDownIfNeeded(decoded, MAX_DIMENSION_PX)
            val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
            val outFile = File(dir, "just_${studentId}_${recordId}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                finalBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
            }
            if (finalBitmap !== decoded) finalBitmap.recycle()
            decoded.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    fun isLocalPhotoPath(ref: String): Boolean {
        if (ref.isBlank()) return false
        val lower = ref.lowercase()
        val looksLikeImage = lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp")
        if (!looksLikeImage) return false
        val file = File(ref.removePrefix("file://"))
        return file.exists() && file.isFile
    }

    fun loadBitmap(ref: String): Bitmap? {
        if (!isLocalPhotoPath(ref)) return null
        return runCatching {
            val path = ref.removePrefix("file://")
            BitmapFactory.decodeFile(path)
        }.getOrNull()
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val largest = max(src.width, src.height)
        if (largest <= maxDim || largest <= 0) return src
        val ratio = maxDim.toFloat() / largest.toFloat()
        val newW = (src.width * ratio).roundToInt().coerceAtLeast(1)
        val newH = (src.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, newW, newH, true)
    }
}
