package com.example.audio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.math.abs

data class ArtworkVisual(
    val bitmap: Bitmap?,
    val primaryArgb: Int,
    val accentArgb: Int
)

/**
 * Loads embedded album artwork from local audio URIs on IO threads, extracts a lush
 * Apple Music-style ambient color palette, and caches results in memory with zero external deps.
 */
object LocalArtworkCache {
    private val bitmapCache = object : LruCache<String, Bitmap>(16 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.byteCount / 1024).coerceAtLeast(1)
    }
    private val paletteCache = LruCache<String, Pair<Int, Int>>(80)

    private val fallbackPalettes = listOf(
        0xFF3A4F9A.toInt() to 0xFF7B61FF.toInt(),
        0xFF1F6E7A.toInt() to 0xFF32C5B8.toInt(),
        0xFF7A2F5E.toInt() to 0xFFFF6B9D.toInt(),
        0xFF8C4A27.toInt() to 0xFFFF9F43.toInt(),
        0xFF2B5876.toInt() to 0xFF4E4376.toInt(),
        0xFF1A6B4F.toInt() to 0xFF38C98F.toInt(),
        0xFF5C3A8C.toInt() to 0xFFB06AB3.toInt()
    )

    fun paletteForSeed(seed: String): Pair<Int, Int> {
        paletteCache.get(seed)?.let { return it }
        val idx = abs(seed.hashCode()) % fallbackPalettes.size
        return fallbackPalettes[idx]
    }

    fun getCachedBitmap(uriString: String): Bitmap? = bitmapCache.get(uriString)

    suspend fun loadVisual(context: Context, uriString: String, fallbackSeed: String): ArtworkVisual =
        withContext(Dispatchers.IO) {
            val isLocal = uriString.startsWith("content://", true) || uriString.startsWith("file://", true)
            if (!isLocal) {
                val (p, a) = paletteForSeed(fallbackSeed)
                return@withContext ArtworkVisual(null, p, a)
            }
            bitmapCache.get(uriString)?.let { cached ->
                val (p, a) = paletteCache.get(uriString) ?: extractAmbientColors(cached, fallbackSeed)
                    .also { paletteCache.put(uriString, it) }
                return@withContext ArtworkVisual(cached, p, a)
            }
            val loaded = runCatching {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context.applicationContext, Uri.parse(uriString))
                    val raw = retriever.embeddedPicture ?: return@runCatching null
                    decodeScaled(raw, 480)
                } finally {
                    runCatching { retriever.release() }
                }
            }.getOrNull()

            if (loaded != null) {
                bitmapCache.put(uriString, loaded)
                val colors = extractAmbientColors(loaded, fallbackSeed)
                paletteCache.put(uriString, colors)
                ArtworkVisual(loaded, colors.first, colors.second)
            } else {
                val (p, a) = paletteForSeed(fallbackSeed)
                ArtworkVisual(null, p, a)
            }
        }

    suspend fun loadEmbeddedLyrics(context: Context, uriString: String): String? =
        withContext(Dispatchers.IO) {
            if (!uriString.startsWith("content://", true) && !uriString.startsWith("file://", true)) {
                return@withContext null
            }
            // Try matching .lrc file alongside file:// URIs if accessible
            if (uriString.startsWith("file://", true)) {
                val path = runCatching { Uri.parse(uriString).path }.getOrNull()
                if (!path.isNullOrBlank()) {
                    val lrcFile = java.io.File(path.substringBeforeLast('.') + ".lrc")
                    if (lrcFile.exists() && lrcFile.canRead() && lrcFile.length() in 1..200_000L) {
                        val txt = runCatching { lrcFile.readText(Charsets.UTF_8) }.getOrNull()
                        if (!txt.isNullOrBlank()) return@withContext txt
                    }
                }
            }
            null
        }

    suspend fun readTextFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText().take(64_000)
            }
        }.getOrNull()
    }

    private fun decodeScaled(bytes: ByteArray, targetPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
        while (maxDim / (sample * 2) >= targetPx) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    private fun extractAmbientColors(bitmap: Bitmap, fallbackSeed: String): Pair<Int, Int> {
        return runCatching {
            val scaled = Bitmap.createScaledBitmap(bitmap, 16, 16, true)
            val hsv = FloatArray(3)
            var bestPrimary = 0
            var bestPrimaryScore = -1f
            var bestAccent = 0
            var bestAccentScore = -1f
            var tr = 0L
            var tg = 0L
            var tb = 0L
            var count = 0

            for (y in 0 until scaled.height) {
                for (x in 0 until scaled.width) {
                    val px = scaled.getPixel(x, y)
                    tr += AndroidColor.red(px)
                    tg += AndroidColor.green(px)
                    tb += AndroidColor.blue(px)
                    count++
                    AndroidColor.colorToHSV(px, hsv)
                    val sat = hsv[1]
                    val valB = hsv[2]
                    if (valB > 0.18f && valB < 0.96f) {
                        val primaryScore = sat * 1.6f + (1f - abs(valB - 0.52f))
                        if (primaryScore > bestPrimaryScore) {
                            bestPrimaryScore = primaryScore
                            bestPrimary = px
                        }
                        val accentScore = sat * 1.8f + valB * 0.9f
                        if (accentScore > bestAccentScore && abs(hsv[0] - hueOf(bestPrimary)) > 18f) {
                            bestAccentScore = accentScore
                            bestAccent = px
                        }
                    }
                }
            }
            if (scaled != bitmap) scaled.recycle()

            val avgColor = if (count > 0) {
                AndroidColor.rgb((tr / count).toInt(), (tg / count).toInt(), (tb / count).toInt())
            } else {
                paletteForSeed(fallbackSeed).first
            }
            val primary = darkenForAmbient(if (bestPrimary != 0) bestPrimary else avgColor, 0.72f)
            val accent = brightenForAccent(if (bestAccent != 0) bestAccent else primary)
            primary to accent
        }.getOrElse { paletteForSeed(fallbackSeed) }
    }

    private fun hueOf(color: Int): Float {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(color, hsv)
        return hsv[0]
    }

    private fun darkenForAmbient(color: Int, factor: Float): Int {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(color, hsv)
        hsv[1] = (hsv[1] * 1.15f).coerceIn(0.28f, 0.85f)
        hsv[2] = (hsv[2] * factor).coerceIn(0.18f, 0.58f)
        return AndroidColor.HSVToColor(hsv)
    }

    private fun brightenForAccent(color: Int): Int {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(color, hsv)
        hsv[1] = (hsv[1] * 1.1f).coerceIn(0.35f, 0.9f)
        hsv[2] = hsv[2].coerceIn(0.55f, 0.92f)
        return AndroidColor.HSVToColor(hsv)
    }
}
