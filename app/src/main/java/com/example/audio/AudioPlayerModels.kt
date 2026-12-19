package com.example.audio

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

data class LrcLine(
    val timeMs: Long,
    val text: String
)

enum class EqPreset(
    val key: String,
    val label: String,
    val description: String,
    /** 5-band target offsets in [-1.0f..1.0f] mapped to device equalizer range. */
    val bandGains: List<Float>,
    val bassBoost: Float,
    val virtualizer: Float
) {
    FLAT(
        key = "flat",
        label = "原声",
        description = "均衡无染",
        bandGains = listOf(0f, 0f, 0f, 0f, 0f),
        bassBoost = 0f,
        virtualizer = 0f
    ),
    BASS_BOOST(
        key = "bass",
        label = "重低音",
        description = "澎湃低频",
        bandGains = listOf(0.75f, 0.45f, 0.05f, 0.1f, 0.2f),
        bassBoost = 0.65f,
        virtualizer = 0.2f
    ),
    VOCAL(
        key = "vocal",
        label = "人声增强",
        description = "播客/流行清晰",
        bandGains = listOf(-0.2f, 0.1f, 0.65f, 0.5f, 0.15f),
        bassBoost = 0.05f,
        virtualizer = 0.15f
    ),
    POP(
        key = "pop",
        label = "流行",
        description = "明亮动感",
        bandGains = listOf(0.35f, 0.2f, 0.0f, 0.35f, 0.45f),
        bassBoost = 0.3f,
        virtualizer = 0.35f
    ),
    CLASSICAL(
        key = "classical",
        label = "古典",
        description = "宽广声场",
        bandGains = listOf(0.25f, 0.05f, -0.1f, 0.25f, 0.5f),
        bassBoost = 0.1f,
        virtualizer = 0.65f
    ),
    LATE_NIGHT(
        key = "night",
        label = "深夜柔和",
        description = "温润不刺耳",
        bandGains = listOf(0.2f, 0.1f, -0.05f, -0.25f, -0.45f),
        bassBoost = 0.2f,
        virtualizer = 0.3f
    ),
    CUSTOM(
        key = "custom",
        label = "自定义",
        description = "手动调音",
        bandGains = listOf(0f, 0f, 0f, 0f, 0f),
        bassBoost = 0f,
        virtualizer = 0f
    );

    companion object {
        val selectablePresets: List<EqPreset> = listOf(
            FLAT, BASS_BOOST, VOCAL, POP, CLASSICAL, LATE_NIGHT
        )

        fun fromKey(key: String?): EqPreset =
            entries.firstOrNull { it.key == key } ?: FLAT
    }
}

data class AudioEffectState(
    val enabled: Boolean = false,
    val available: Boolean = false,
    val preset: EqPreset = EqPreset.FLAT,
    /** Normalized gains in -1.0f..1.0f for each displayed band. */
    val bandLevels: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val bandLabels: List<String> = listOf("60Hz", "230Hz", "910Hz", "3.6kHz", "14kHz"),
    val bassBoost: Float = 0f,
    val virtualizer: Float = 0f
)

@Serializable
data class SavedImportedTrack(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val folderName: String,
    val uriString: String,
    val durationMs: Long = 0L
)

object AudioParsers {
    private val lrcTimeTagRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?]""")

    /**
     * Parses standard LRC lyrics (including multi-timestamp lines like `[00:12.30][01:05.00]Hello`).
     */
    fun parseLrcLyrics(raw: String): List<LrcLine> {
        if (raw.isBlank()) return emptyList()
        val result = mutableListOf<LrcLine>()
        raw.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty()) return@forEach
            val matches = lrcTimeTagRegex.findAll(trimmed).toList()
            if (matches.isEmpty()) {
                // Skip metadata tags like [ar:Artist] or [ti:Title]
                if (!trimmed.startsWith("[")) {
                    return@forEach
                }
                return@forEach
            }
            val lyricText = trimmed.replace(lrcTimeTagRegex, "").trim()
            if (lyricText.isBlank()) return@forEach
            matches.forEach { m ->
                val min = m.groupValues[1].toLongOrNull() ?: return@forEach
                val sec = m.groupValues[2].toLongOrNull() ?: return@forEach
                val fracRaw = m.groupValues[3]
                val fracMs = when (fracRaw.length) {
                    0 -> 0L
                    1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                    2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                    else -> fracRaw.take(3).toLongOrNull() ?: 0L
                }
                result.add(LrcLine(timeMs = min * 60_000L + sec * 1_000L + fracMs, text = lyricText))
            }
        }
        return result.sortedBy { it.timeMs }
    }

    /**
     * Returns index of the active LRC lyric line for the given playback position, or -1 if before first line.
     */
    fun findActiveLyricIndex(lines: List<LrcLine>, positionMs: Long): Int {
        if (lines.isEmpty()) return -1
        var low = 0
        var high = lines.lastIndex
        var ans = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (lines[mid].timeMs <= positionMs + 120L) {
                ans = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        return ans
    }

    fun formatAudioFormatLabel(
        mimeType: String?,
        bitrateBps: Int,
        sampleRateHz: Int,
        channelCount: Int,
        isLive: Boolean
    ): String {
        val codec = when {
            mimeType == null -> ""
            mimeType.contains("flac", true) -> "FLAC"
            mimeType.contains("opus", true) -> "OPUS"
            mimeType.contains("vorbis", true) -> "OGG"
            mimeType.contains("mpeg", true) || mimeType.contains("mp3", true) -> "MP3"
            mimeType.contains("mp4a", true) || mimeType.contains("aac", true) -> "AAC"
            mimeType.contains("alac", true) -> "ALAC"
            mimeType.contains("wav", true) || mimeType.contains("raw", true) -> "PCM"
            else -> mimeType.substringAfter('/').uppercase().take(6)
        }
        val parts = mutableListOf<String>()
        if (codec.isNotBlank()) parts.add(codec)
        if (bitrateBps > 0) {
            val kbps = (bitrateBps / 1000f).roundToInt()
            if (kbps in 16..5000) parts.add("${kbps}k")
        }
        if (sampleRateHz >= 8000) {
            val khz = if (sampleRateHz % 1000 == 0) {
                "${sampleRateHz / 1000}kHz"
            } else {
                String.format("%.1fkHz", sampleRateHz / 1000f)
            }
            parts.add(khz)
        }
        if (channelCount > 2) {
            parts.add("${channelCount}ch")
        }
        if (isLive) parts.add("LIVE")
        return parts.joinToString(" · ")
    }
}

object AudioLibraryPrefs {
    private const val PREF_NAME = "lighttoolbox_audio_library"
    private const val KEY_LIKED_IDS = "liked_track_ids"
    private const val KEY_RECENT_IDS = "recent_track_ids"
    private const val KEY_IMPORTED_TRACKS = "imported_tracks_json"
    private const val KEY_EQ_ENABLED = "eq_enabled"
    private const val KEY_EQ_PRESET = "eq_preset"
    private const val KEY_EQ_BANDS = "eq_bands"
    private const val KEY_BASS_BOOST = "eq_bass_boost"
    private const val KEY_VIRTUALIZER = "eq_virtualizer"
    private const val KEY_LYRICS_PREFIX = "lrc_"

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun loadLikedIds(context: Context): Set<String> =
        prefs(context).getStringSet(KEY_LIKED_IDS, emptySet())?.toSet().orEmpty()

    fun toggleLiked(context: Context, trackId: String): Set<String> {
        val current = loadLikedIds(context).toMutableSet()
        if (!current.add(trackId)) current.remove(trackId)
        prefs(context).edit().putStringSet(KEY_LIKED_IDS, current).apply()
        return current
    }

    fun loadRecentIds(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_RECENT_IDS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split('\n').filter { it.isNotBlank() }
    }

    fun recordRecent(context: Context, trackId: String): List<String> {
        val updated = (listOf(trackId) + loadRecentIds(context).filterNot { it == trackId }).take(30)
        prefs(context).edit().putString(KEY_RECENT_IDS, updated.joinToString("\n")).apply()
        return updated
    }

    fun loadImportedTracks(context: Context): List<SavedImportedTrack> {
        val raw = prefs(context).getString(KEY_IMPORTED_TRACKS, null) ?: return emptyList()
        return runCatching {
            json.decodeFromString(ListSerializer(SavedImportedTrack.serializer()), raw)
        }.getOrDefault(emptyList())
    }

    fun saveImportedTracks(context: Context, tracks: List<SavedImportedTrack>) {
        val encoded = runCatching {
            json.encodeToString(ListSerializer(SavedImportedTrack.serializer()), tracks.take(200))
        }.getOrNull() ?: return
        prefs(context).edit().putString(KEY_IMPORTED_TRACKS, encoded).apply()
    }

    fun saveCustomLyrics(context: Context, trackId: String, rawLrc: String) {
        prefs(context).edit().putString(KEY_LYRICS_PREFIX + trackId.hashCode(), rawLrc.take(64_000)).apply()
    }

    fun loadCustomLyrics(context: Context, trackId: String): String? =
        prefs(context).getString(KEY_LYRICS_PREFIX + trackId.hashCode(), null)?.takeIf { it.isNotBlank() }

    fun saveEqState(context: Context, state: AudioEffectState) {
        prefs(context).edit()
            .putBoolean(KEY_EQ_ENABLED, state.enabled)
            .putString(KEY_EQ_PRESET, state.preset.key)
            .putString(KEY_EQ_BANDS, state.bandLevels.joinToString(","))
            .putFloat(KEY_BASS_BOOST, state.bassBoost)
            .putFloat(KEY_VIRTUALIZER, state.virtualizer)
            .apply()
    }

    fun loadEqState(context: Context): AudioEffectState {
        val p = prefs(context)
        val preset = EqPreset.fromKey(p.getString(KEY_EQ_PRESET, EqPreset.FLAT.key))
        val bandsRaw = p.getString(KEY_EQ_BANDS, null)
        val bands = bandsRaw?.split(',')?.mapNotNull { it.toFloatOrNull() }
            ?.takeIf { it.isNotEmpty() } ?: preset.bandGains
        return AudioEffectState(
            enabled = p.getBoolean(KEY_EQ_ENABLED, false),
            preset = preset,
            bandLevels = bands,
            bassBoost = p.getFloat(KEY_BASS_BOOST, preset.bassBoost),
            virtualizer = p.getFloat(KEY_VIRTUALIZER, preset.virtualizer)
        )
    }
}
