package com.example.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Rect
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Stores explicit student profile photos selected via Android's zero-permission Photo Picker
 * inside app-private storage (`filesDir/profile_photos`).
 *
 * Strictly separated from live camera biometric recognition (which stores 0 camera photos).
 */
object ProfilePhotoStorage {
    const val DIRECTORY_NAME = "profile_photos"
    private const val MAX_DIMENSION_PX = 512

    suspend fun savePickedPhoto(context: Context, sourceUri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeScaledBitmap(context, sourceUri) ?: return@runCatching null
            val dir = File(context.filesDir, DIRECTORY_NAME).apply { mkdirs() }
            val targetFile = File(dir, "profile_${UUID.randomUUID()}.jpg")
            FileOutputStream(targetFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
            targetFile.toURI().toString()
        }.getOrNull()
    }

    suspend fun saveProfilePhotoJpeg(context: Context, jpegBytes: ByteArray): String? = withContext(Dispatchers.IO) {
        if (jpegBytes.isEmpty()) return@withContext null
        runCatching {
            val dir = File(context.filesDir, DIRECTORY_NAME).apply { mkdirs() }
            val targetFile = File(dir, "profile_${UUID.randomUUID()}.jpg")
            FileOutputStream(targetFile).use { out ->
                out.write(jpegBytes)
                out.flush()
            }
            targetFile.toURI().toString()
        }.getOrNull()
    }

    /**
     * Crops a clean centered square portrait around the detected face from an upright camera bitmap,
     * optionally mirrors it horizontally for front-camera consistency, scales to [MAX_DIMENSION_PX],
     * and encodes it as JPEG bytes. Caller retains ownership of [uprightBitmap].
     */
    fun encodeSquarePortraitJpeg(
        uprightBitmap: Bitmap,
        faceBoundingBox: Rect,
        mirrorHorizontally: Boolean = false
    ): ByteArray? = runCatching {
        if (uprightBitmap.isRecycled || uprightBitmap.width <= 0 || uprightBitmap.height <= 0) {
            return@runCatching null
        }
        val imgW = uprightBitmap.width
        val imgH = uprightBitmap.height

        val faceW = faceBoundingBox.width().coerceAtLeast(1)
        val faceH = faceBoundingBox.height().coerceAtLeast(1)
        val side = (maxOf(faceW, faceH) * 1.9f).toInt().coerceIn(1, minOf(imgW, imgH))

        val centerX = faceBoundingBox.exactCenterX()
        // Shift slightly upward to frame hair + head nicely with a touch of shoulder context
        val centerY = faceBoundingBox.exactCenterY() - (faceH * 0.08f)

        val left = (centerX - side / 2f).toInt().coerceIn(0, (imgW - side).coerceAtLeast(0))
        val top = (centerY - side / 2f).toInt().coerceIn(0, (imgH - side).coerceAtLeast(0))

        var working: Bitmap = Bitmap.createBitmap(uprightBitmap, left, top, side, side)
        val needsScale = side > MAX_DIMENSION_PX
        if (needsScale || mirrorHorizontally) {
            val scale = if (needsScale) MAX_DIMENSION_PX.toFloat() / side.toFloat() else 1f
            val matrix = Matrix().apply {
                postScale(if (mirrorHorizontally) -scale else scale, scale)
            }
            val transformed = Bitmap.createBitmap(working, 0, 0, working.width, working.height, matrix, true)
            if (transformed !== working) {
                working.recycle()
                working = transformed
            }
        }
        try {
            ByteArrayOutputStream().use { out ->
                working.compress(Bitmap.CompressFormat.JPEG, 90, out)
                out.toByteArray()
            }
        } finally {
            if (working !== uprightBitmap && !working.isRecycled) {
                working.recycle()
            }
        }
    }.getOrNull()

    fun deletePhotoIfManaged(context: Context, photoUri: String?) {
        if (photoUri.isNullOrBlank()) return
        runCatching {
            val dir = File(context.filesDir, DIRECTORY_NAME).canonicalFile
            val path = if (photoUri.startsWith("file:")) {
                Uri.parse(photoUri).path
            } else {
                photoUri
            } ?: return@runCatching
            val target = File(path).canonicalFile
            if (target.path.startsWith(dir.path + File.separator) && target.exists()) {
                target.delete()
            }
        }
    }

    fun clearAllManagedPhotos(context: Context) {
        runCatching {
            File(context.filesDir, DIRECTORY_NAME).deleteRecursively()
        }
    }

    private fun decodeScaledBitmap(context: Context, uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val width = info.size.width
                val height = info.size.height
                if (width > MAX_DIMENSION_PX || height > MAX_DIMENSION_PX) {
                    val scale = MAX_DIMENSION_PX.toFloat() / maxOf(width, height).toFloat()
                    decoder.setTargetSize(
                        (width * scale).toInt().coerceAtLeast(1),
                        (height * scale).toInt().coerceAtLeast(1)
                    )
                }
            }
        }

        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        val origW = boundsOptions.outWidth
        val origH = boundsOptions.outHeight
        if (origW <= 0 || origH <= 0) return null

        var sampleSize = 1
        while (origW / sampleSize > MAX_DIMENSION_PX * 2 || origH / sampleSize > MAX_DIMENSION_PX * 2) {
            sampleSize *= 2
        }

        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val maxSide = maxOf(decoded.width, decoded.height)
        return if (maxSide > MAX_DIMENSION_PX) {
            val scale = MAX_DIMENSION_PX.toFloat() / maxSide.toFloat()
            val scaled = Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).toInt().coerceAtLeast(1),
                (decoded.height * scale).toInt().coerceAtLeast(1),
                true
            )
            if (scaled !== decoded) decoded.recycle()
            scaled
        } else {
            decoded
        }
    }
}
