package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

private object LocalImageBitmapCache {
    val lru = LruCache<String, ImageBitmap>(48)
}

@Composable
fun LocalUriImage(
    uriString: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    maxDimensionPx: Int = 512
) {
    val context = LocalContext.current
    val imageBitmap by produceState<ImageBitmap?>(
        initialValue = LocalImageBitmapCache.lru.get(uriString),
        key1 = uriString
    ) {
        if (value == null) {
            val loaded = withContext(Dispatchers.IO) {
                decodeUriBitmap(context.applicationContext, uriString, maxDimensionPx)
                    ?.asImageBitmap()
            }
            if (loaded != null) {
                LocalImageBitmapCache.lru.put(uriString, loaded)
                value = loaded
            }
        }
    }

    imageBitmap?.let { bmp ->
        Image(
            bitmap = bmp,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

private fun decodeUriBitmap(
    context: Context,
    rawUri: String,
    maxDimensionPx: Int
): Bitmap? {
    return runCatching {
        fun openStream(): InputStream? {
            val trimmed = rawUri.trim()
            if (trimmed.isEmpty()) return null
            if (trimmed.startsWith("/")) {
                val file = File(trimmed)
                return if (file.exists()) file.inputStream() else null
            }
            val parsed = Uri.parse(trimmed)
            return when (parsed.scheme) {
                "file" -> parsed.path?.let(::File)?.takeIf { it.exists() }?.inputStream()
                null -> File(trimmed).takeIf { it.exists() }?.inputStream()
                else -> context.contentResolver.openInputStream(parsed)
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        openStream()?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sample = 1
        while (bounds.outWidth / sample > maxDimensionPx || bounds.outHeight / sample > maxDimensionPx) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        openStream()?.use { BitmapFactory.decodeStream(it, null, opts) }
    }.getOrNull()
}
