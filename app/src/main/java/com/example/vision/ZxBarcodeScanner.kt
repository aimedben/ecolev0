package com.example.vision

import android.graphics.Bitmap
import androidx.camera.core.ImageProxy
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.LuminanceSource
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure-Java offline QR & Barcode decoder built on ZXing Core.
 * Eliminates ~20 MB of native ML Kit barcode binaries while supporting live CameraX YUV frames
 * and bitmap stills in all orientations.
 */
object ZxBarcodeScanner {

    private val decodeHints: Map<DecodeHintType, Any> = mapOf(
        DecodeHintType.POSSIBLE_FORMATS to listOf(
            BarcodeFormat.QR_CODE,
            BarcodeFormat.CODE_128,
            BarcodeFormat.CODE_39,
            BarcodeFormat.EAN_13,
            BarcodeFormat.DATA_MATRIX,
            BarcodeFormat.AZTEC
        ),
        DecodeHintType.TRY_HARDER to true,
        DecodeHintType.CHARACTER_SET to "UTF-8"
    )

    private val threadLocalReader = ThreadLocal.withInitial {
        MultiFormatReader().apply { setHints(decodeHints) }
    }

    fun decodeFromImageProxy(imageProxy: ImageProxy): String? {
        val plane = runCatching { imageProxy.planes.firstOrNull() }.getOrNull() ?: return null
        val width = imageProxy.width
        val height = imageProxy.height
        if (width <= 0 || height <= 0) return null

        val yBytes = extractLuminanceBytes(
            buffer = plane.buffer,
            width = width,
            height = height,
            rowStride = plane.rowStride,
            pixelStride = plane.pixelStride
        ) ?: return null

        val source = PlanarYUVLuminanceSource(
            yBytes,
            width,
            height,
            0,
            0,
            width,
            height,
            false
        )
        return decodeSource(source, tryRotated = true)
    }

    fun decodeFromBitmap(bitmap: Bitmap): String? {
        if (bitmap.isRecycled || bitmap.width <= 0 || bitmap.height <= 0) return null
        val maxSide = max(bitmap.width, bitmap.height)
        val working = if (maxSide > 1080) {
            val scale = 1080f / maxSide
            val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        } else {
            bitmap
        }

        return try {
            val w = working.width
            val h = working.height
            val pixels = IntArray(w * h)
            working.getPixels(pixels, 0, w, 0, 0, w, h)
            val source = RGBLuminanceSource(w, h, pixels)
            decodeSource(source, tryRotated = false)
        } finally {
            if (working !== bitmap && !working.isRecycled) {
                working.recycle()
            }
        }
    }

    private fun decodeSource(source: LuminanceSource, tryRotated: Boolean): String? {
        val reader = threadLocalReader.get() ?: return null

        tryDecode(reader, BinaryBitmap(HybridBinarizer(source)))?.let { return it }
        tryDecode(reader, BinaryBitmap(GlobalHistogramBinarizer(source)))?.let { return it }

        if (tryRotated && source.isRotateSupported) {
            val rotated = source.rotateCounterClockwise()
            tryDecode(reader, BinaryBitmap(HybridBinarizer(rotated)))?.let { return it }
        }
        return null
    }

    private fun tryDecode(reader: MultiFormatReader, bitmap: BinaryBitmap): String? {
        return try {
            val result = reader.decodeWithState(bitmap)
            result.text?.trim()?.takeIf { it.isNotEmpty() }
        } catch (_: Throwable) {
            null
        } finally {
            reader.reset()
        }
    }

    private fun extractLuminanceBytes(
        buffer: java.nio.ByteBuffer,
        width: Int,
        height: Int,
        rowStride: Int,
        pixelStride: Int
    ): ByteArray? {
        return runCatching {
            val dup = buffer.duplicate()
            dup.rewind()
            val out = ByteArray(width * height)
            if (pixelStride == 1 && rowStride == width) {
                dup.get(out, 0, out.size.coerceAtMost(dup.remaining()))
                return out
            }
            val rowBuffer = ByteArray(rowStride)
            var outOffset = 0
            for (y in 0 until height) {
                val remaining = dup.remaining()
                if (remaining <= 0) break
                val toRead = if (y == height - 1) {
                    minOf(rowStride, remaining)
                } else {
                    rowStride.coerceAtMost(remaining)
                }
                dup.get(rowBuffer, 0, toRead)
                if (pixelStride == 1) {
                    val copyLen = width.coerceAtMost(toRead)
                    System.arraycopy(rowBuffer, 0, out, outOffset, copyLen)
                } else {
                    var x = 0
                    var src = 0
                    while (x < width && src < toRead) {
                        out[outOffset + x] = rowBuffer[src]
                        x++
                        src += pixelStride
                    }
                }
                outOffset += width
            }
            out
        }.getOrNull()
    }
}
