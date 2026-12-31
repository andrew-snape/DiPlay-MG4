package com.shilapi.xcertplay.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.ByteArrayOutputStream

/** Shrinks album art to a JPEG small enough to pass to another app in one binder call. */
internal object ArtworkImage {
    private const val MAX_PIXELS = 512
    const val MAX_BYTES = 200 * 1024

    /** Null when [bytes] isn't a picture Android can read. */
    fun shrink(bytes: ByteArray): ByteArray? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val options = BitmapFactory.Options().apply { inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight) }
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return null
        val (width, height) = fit(decoded.width, decoded.height)
        val scaled = if (width == decoded.width && height == decoded.height) decoded
        else Bitmap.createScaledBitmap(decoded, width, height, true)
        listOf(85, 70, 50, 30).firstNotNullOfOrNull { quality ->
            ByteArrayOutputStream().also { scaled.compress(Bitmap.CompressFormat.JPEG, quality, it) }
                .toByteArray().takeIf { it.isNotEmpty() && it.size <= MAX_BYTES }
        }
    }.getOrNull()

    /** Power of two that keeps the longer side at or above [MAX_PIXELS]. */
    internal fun sampleSize(width: Int, height: Int): Int {
        var sample = 1
        while (maxOf(width, height) / (sample * 2) >= MAX_PIXELS) sample *= 2
        return sample
    }

    /** The size to draw at: no longer than [MAX_PIXELS] either way, same shape. */
    internal fun fit(width: Int, height: Int): Pair<Int, Int> {
        val longest = maxOf(width, height)
        if (longest <= MAX_PIXELS) return width to height
        return maxOf(1, width * MAX_PIXELS / longest) to maxOf(1, height * MAX_PIXELS / longest)
    }
}
