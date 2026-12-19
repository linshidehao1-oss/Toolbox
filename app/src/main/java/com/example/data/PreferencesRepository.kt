package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ToolId
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private val Context.toolboxDataStore: DataStore<Preferences> by preferencesDataStore(name = "toolbox_prefs")

@Serializable
data class BackgroundSyncSettings(
    val syncEnabled: Boolean = false,
    val wifiOnly: Boolean = true,
    val intervalHours: Int = 6,
    val syncRatesAndWeather: Boolean = true,
    val earthquakeAlertEnabled: Boolean = false,
    val earthquakeMinMagnitude: Double = 6.0,
    val rssDigestEnabled: Boolean = false,
    val lastSyncAtMillis: Long = 0L,
    val lastSyncSummary: String = "",
    val lastAlertedQuakeId: String = ""
)

@Serializable
data class CachedWidgetWeather(
    val cityName: String,
    val country: String = "",
    val currentTemp: Double,
    val tempUnit: String = "°C",
    val weatherCode: Int = 0,
    val weatherDesc: String = "晴朗",
    val euAqi: Int? = null,
    val updatedAtMillis: Long = 0L
)

@Serializable
data class CachedRssDigest(
    val feedTitle: String,
    val latestHeadline: String,
    val articleCount: Int,
    val updatedAtMillis: Long = 0L
)

@Serializable
data class WidgetAppearanceSettings(
    val opacityPercent: Int = 25,
    val textMode: String = "AUTO" // AUTO, LIGHT, DARK
)

class PreferencesRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private object Keys {
        val FAVORITES = stringSetPreferencesKey("favorite_tools")
        val FAVORITE_ORDER = stringPreferencesKey("favorite_tools_order")
        val RECENTS = stringPreferencesKey("recent_tools")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val GAME_SCORES = stringPreferencesKey("game_high_scores")
        val CACHED_RATES_JSON = stringPreferencesKey("cached_rates_json")
        val CACHED_RATES_TIME = longPreferencesKey("cached_rates_time")
        val RSS_FEEDS_JSON = stringPreferencesKey("rss_feeds_json")
        val SAVED_CITIES_JSON = stringPreferencesKey("saved_weather_cities_json")
        val BG_SYNC_SETTINGS_JSON = stringPreferencesKey("bg_sync_settings_json")
        val CACHED_WIDGET_WEATHER_JSON = stringPreferencesKey("cached_widget_weather_json")
        val CACHED_RSS_DIGEST_JSON = stringPreferencesKey("cached_rss_digest_json")
        val FAVORITE_RADIO_JSON = stringPreferencesKey("favorite_radio_stations_json")
        val SUBSCRIBED_PODCASTS_JSON = stringPreferencesKey("subscribed_podcasts_json")
        val VPN_FAKE_IP_COMPAT = booleanPreferencesKey("vpn_fake_ip_compat")
        val TTS_PREFERRED_VOICE = stringPreferencesKey("tts_preferred_voice")
        val WIDGET_APPEARANCE_JSON = stringPreferencesKey("widget_appearance_json")
        val HN_BOOKMARKS_JSON = stringPreferencesKey("hn_bookmarks_json")
        val HN_READ_IDS = stringPreferencesKey("hn_read_ids")
    }

    private val defaultFavorites = setOf(
        ToolId.CALCULATOR.key,
        ToolId.UNIT_CONVERTER.key,
        ToolId.DECISION_WHEEL.key,
        ToolId.QR_GENERATOR.key
    )

    val favoriteToolIds: Flow<Set<String>> = context.toolboxDataStore.data.map { prefs ->
        prefs[Keys.FAVORITES] ?: defaultFavorites
    }

    val favoriteToolOrder: Flow<List<String>> = context.toolboxDataStore.data.map { prefs ->
        val raw = prefs[Keys.FAVORITE_ORDER].orEmpty()
        if (raw.isBlank()) emptyList() else raw.split(",").filter { it.isNotBlank() }
    }

    val hnBookmarksJson: Flow<String?> = context.toolboxDataStore.data.map { prefs ->
        prefs[Keys.HN_BOOKMARKS_JSON]
    }

    val hnReadIds: Flow<Set<Long>> = context.toolboxDataStore.data.map { prefs ->
        val raw = prefs[Keys.HN_READ_IDS].orEmpty()
        if (raw.isBlank()) emptySet()
        else raw.split(",").mapNotNull { it.toLongOrNull() }.toSet()
    }

    val recentToolIds: Flow<List<String>> = context.toolboxDataStore.data.map { prefs ->
        val raw = prefs[Keys.RECENTS].orEmpty()
        if (raw.isBlank()) emptyList() else raw.split(",").filter { it.isNotBlank() }
    }

    val themeMode: Flow<ThemeMode> = context.toolboxDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.name
        runCatching { ThemeMode.valueOf(raw) }.getOrDefault(ThemeMode.SYSTEM)
    }

    val dynamicColor: Flow<Boolean> = context.toolboxDataStore.data.map { prefs ->
        prefs[Keys.DYNAMIC_COLOR] ?: false
    }

    val hapticEnabled: Flow<Boolean> = context.toolboxDataStore.data.map { prefs ->
        prefs[Keys.HAPTIC_ENABLED] ?: true
    }

    val gameHighScores: Flow<Map<String, Int>> = context.toolboxDataStore.data.map { prefs ->
        parseScoresMap(prefs[Keys.GAME_SCORES].orEmpty())
    }

    val cachedRatesSnapshot: Flow<Pair<String?, Long>> = context.toolboxDataStore.data.map { prefs ->
        prefs[Keys.CACHED_RATES_JSON] to (prefs[Keys.CACHED_RATES_TIME] ?: 0L)
    }

    val rssFeedsJson: Flow<String?> = context.toolboxDataStore.data.map { prefs ->
        prefs[Keys.RSS_FEEDS_JSON]
    }

    val savedCitiesJson: Flow<String?> = context.toolboxDataStore.data.map { prefs ->
        prefs[Keys.SAVED_CITIES_JSON]
    }

    val backgroundSyncSettings: Flow<BackgroundSyncSettings> = context.toolboxDataStore.data.map { prefs ->
        decodeSyncSettings(prefs[Keys.BG_SYNC_SETTINGS_JSON])
    }

    val cachedWidgetWeather: Flow<CachedWidgetWeather?> = context.toolboxDataStore.data.map { prefs ->
        decodeWidgetWeather(prefs[Keys.CACHED_WIDGET_WEATHER_JSON])
    }

    val cachedRssDigest: Flow<CachedRssDigest?> = context.toolboxDataStore.data.map { prefs ->
        decodeRssDigest(prefs[Keys.CACHED_RSS_DIGEST_JSON])
    }

    val favoriteRadioJson: Flow<String?> = context.toolboxDataStore.data.map { prefs ->
        prefs[Keys.FAVORITE_RADIO_JSON]
    }

    val subscribedPodcastsJson: Flow<String?> = context.toolboxDataStore.data.map { prefs ->
        prefs[Keys.SUBSCRIBED_PODCASTS_JSON]
    }

    val vpnFakeIpCompat: Flow<Boolean> = context.toolboxDataStore.data.map { prefs ->
        prefs[Keys.VPN_FAKE_IP_COMPAT] ?: true
    }

    val ttsPreferredVoice: Flow<String> = context.toolboxDataStore.data.map { prefs ->
        prefs[Keys.TTS_PREFERRED_VOICE].orEmpty()
    }

    val widgetAppearance: Flow<WidgetAppearanceSettings> = context.toolboxDataStore.data.map { prefs ->
        decodeWidgetAppearance(prefs[Keys.WIDGET_APPEARANCE_JSON])
    }

    suspend fun getWidgetAppearanceSnapshot(): WidgetAppearanceSettings =
        widgetAppearance.first()

    suspend fun getBackgroundSyncSettingsSnapshot(): BackgroundSyncSettings =
        backgroundSyncSettings.first()

    suspend fun getCachedRatesRawSnapshot(): Pair<String?, Long> =
        cachedRatesSnapshot.first()

    suspend fun getSavedCitiesJsonSnapshot(): String? =
        savedCitiesJson.first()

    suspend fun getRssFeedsJsonSnapshot(): String? =
        rssFeedsJson.first()

    suspend fun getCachedWidgetWeatherSnapshot(): CachedWidgetWeather? =
        cachedWidgetWeather.first()

    suspend fun getCachedRssDigestSnapshot(): CachedRssDigest? =
        cachedRssDigest.first()

    suspend fun toggleFavorite(toolKey: String) {
        context.toolboxDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES] ?: defaultFavorites
            val order = prefs[Keys.FAVORITE_ORDER].orEmpty()
                .split(",")
                .filter { it.isNotBlank() && it in current }
                .toMutableList()
            current.forEach { if (it !in order) order.add(it) }

            if (toolKey in current) {
                prefs[Keys.FAVORITES] = current - toolKey
                order.remove(toolKey)
            } else {
                prefs[Keys.FAVORITES] = current + toolKey
                order.add(toolKey)
            }
            prefs[Keys.FAVORITE_ORDER] = order.joinToString(",")
        }
    }

    suspend fun pinFavoriteToTop(toolKey: String) {
        context.toolboxDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES] ?: defaultFavorites
            if (toolKey !in current) return@edit
            val order = prefs[Keys.FAVORITE_ORDER].orEmpty()
                .split(",")
                .filter { it.isNotBlank() && it in current }
                .toMutableList()
            current.forEach { if (it !in order) order.add(it) }
            order.remove(toolKey)
            order.add(0, toolKey)
            prefs[Keys.FAVORITE_ORDER] = order.joinToString(",")
        }
    }

    suspend fun moveFavorite(toolKey: String, delta: Int) {
        context.toolboxDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES] ?: defaultFavorites
            if (toolKey !in current) return@edit
            val order = prefs[Keys.FAVORITE_ORDER].orEmpty()
                .split(",")
                .filter { it.isNotBlank() && it in current }
                .toMutableList()
            current.forEach { if (it !in order) order.add(it) }
            val idx = order.indexOf(toolKey)
            if (idx < 0) return@edit
            val newIdx = (idx + delta).coerceIn(0, order.lastIndex)
            if (newIdx != idx) {
                order.removeAt(idx)
                order.add(newIdx, toolKey)
                prefs[Keys.FAVORITE_ORDER] = order.joinToString(",")
            }
        }
    }

    suspend fun saveHnBookmarksJson(rawJson: String) {
        context.toolboxDataStore.edit { prefs ->
            prefs[Keys.HN_BOOKMARKS_JSON] = rawJson
        }
    }

    suspend fun markHnStoryRead(storyId: Long) {
        context.toolboxDataStore.edit { prefs ->
            val list = prefs[Keys.HN_READ_IDS].orEmpty()
                .split(",")
                .filter { it.isNotBlank() }
                .toMutableList()
            val idStr = storyId.toString()
            list.remove(idStr)
            list.add(0, idStr)
            prefs[Keys.HN_READ_IDS] = list.take(200).joinToString(",")
        }
    }

    suspend fun recordRecent(toolKey: String) {
        context.toolboxDataStore.edit { prefs ->
            val current = prefs[Keys.RECENTS].orEmpty()
                .split(",")
                .filter { it.isNotBlank() && it != toolKey }
            val updated = (listOf(toolKey) + current).take(12)
            prefs[Keys.RECENTS] = updated.joinToString(",")
        }
    }

    suspend fun clearRecents() {
        context.toolboxDataStore.edit { prefs ->
            prefs[Keys.RECENTS] = ""
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.toolboxDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = mode.name
        }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.toolboxDataStore.edit { prefs ->
            prefs[Keys.DYNAMIC_COLOR] = enabled
        }
    }

    suspend fun setHapticEnabled(enabled: Boolean) {
        context.toolboxDataStore.edit { prefs ->
            prefs[Keys.HAPTIC_ENABLED] = enabled
        }
    }

    suspend fun updateGameHighScore(gameKey: String, score: Int, lowerIsBetter: Boolean = false) {
        if (score <= 0) return
        context.toolboxDataStore.edit { prefs ->
            val map = parseScoresMap(prefs[Keys.GAME_SCORES].orEmpty()).toMutableMap()
            val prev = map[gameKey]
            val shouldUpdate = if (prev == null) {
                true
            } else if (lowerIsBetter) {
                score < prev
            } else {
                score > prev
            }
            if (shouldUpdate) {
                map[gameKey] = score
                prefs[Keys.GAME_SCORES] = map.entries.joinToString(";") { "${it.key}=${it.value}" }
            }
        }
    }

    suspend fun clearGameScores() {
        context.toolboxDataStore.edit { prefs ->
            prefs.remove(Keys.GAME_SCORES)
        }
    }

    suspend fun saveCachedRates(json: String, updatedAtMillis: Long) {
        context.toolboxDataStore.edit { prefs ->
            prefs[Keys.CACHED_RATES_JSON] = json
            prefs[Keys.CACHED_RATES_TIME] = updatedAtMillis
        }
    }

    suspend fun clearCachedRates() {
        context.toolboxDataStore.edit { prefs ->
            prefs.remove(Keys.CACHED_RATES_JSON)
            prefs.remove(Keys.CACHED_RATES_TIME)
            prefs.remove(Keys.CACHED_WIDGET_WEATHER_JSON)
            prefs.remove(Keys.CACHED_RSS_DIGEST_JSON)
        }
    }

    suspend fun saveRssFeedsJson(rawJson: String) {
        context.toolboxDataStore.edit { prefs ->
            prefs[Keys.RSS_FEEDS_JSON] = rawJson
        }
    }

    suspend fun saveWeatherCitiesJson(rawJson: String) {
        context.toolboxDataStore.edit { prefs ->
            prefs[Keys.SAVED_CITIES_JSON] = rawJson
        }
    }

    suspend fun updateBackgroundSyncSettings(transform: (BackgroundSyncSettings) -> BackgroundSyncSettings) {
        context.toolboxDataStore.edit { prefs ->
            val current = decodeSyncSettings(prefs[Keys.BG_SYNC_SETTINGS_JSON])
            val next = transform(current)
            prefs[Keys.BG_SYNC_SETTINGS_JSON] = json.encodeToString(BackgroundSyncSettings.serializer(), next)
        }
    }

    suspend fun saveCachedWidgetWeather(weather: CachedWidgetWeather) {
        context.toolboxDataStore.edit { prefs ->
            prefs[Keys.CACHED_WIDGET_WEATHER_JSON] = json.encodeToString(CachedWidgetWeather.serializer(), weather)
        }
    }

    suspend fun saveCachedRssDigest(digest: CachedRssDigest) {
        context.toolboxDataStore.edit { prefs ->
            prefs[Keys.CACHED_RSS_DIGEST_JSON] = json.encodeToString(CachedRssDigest.serializer(), digest)
        }
    }

    suspend fun saveFavoriteRadioJson(rawJson: String) {
        context.toolboxDataStore.edit { prefs ->
            prefs[Keys.FAVORITE_RADIO_JSON] = rawJson
        }
    }

    suspend fun saveSubscribedPodcastsJson(rawJson: String) {
        context.toolboxDataStore.edit { prefs ->
            prefs[Keys.SUBSCRIBED_PODCASTS_JSON] = rawJson
        }
    }

    suspend fun setVpnFakeIpCompat(enabled: Boolean) {
        context.toolboxDataStore.edit { prefs ->
            prefs[Keys.VPN_FAKE_IP_COMPAT] = enabled
        }
    }

    suspend fun setTtsPreferredVoice(voiceName: String) {
        context.toolboxDataStore.edit { prefs ->
            prefs[Keys.TTS_PREFERRED_VOICE] = voiceName
        }
    }

    suspend fun saveWidgetAppearance(settings: WidgetAppearanceSettings) {
        context.toolboxDataStore.edit { prefs ->
            prefs[Keys.WIDGET_APPEARANCE_JSON] =
                json.encodeToString(WidgetAppearanceSettings.serializer(), settings)
        }
    }

    private fun decodeSyncSettings(raw: String?): BackgroundSyncSettings {
        if (raw.isNullOrBlank()) return BackgroundSyncSettings()
        return runCatching {
            json.decodeFromString(BackgroundSyncSettings.serializer(), raw)
        }.getOrDefault(BackgroundSyncSettings())
    }

    private fun decodeWidgetWeather(raw: String?): CachedWidgetWeather? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            json.decodeFromString(CachedWidgetWeather.serializer(), raw)
        }.getOrNull()
    }

    private fun decodeRssDigest(raw: String?): CachedRssDigest? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            json.decodeFromString(CachedRssDigest.serializer(), raw)
        }.getOrNull()
    }

    private fun decodeWidgetAppearance(raw: String?): WidgetAppearanceSettings {
        if (raw.isNullOrBlank()) return WidgetAppearanceSettings()
        return runCatching {
            json.decodeFromString(WidgetAppearanceSettings.serializer(), raw)
        }.getOrDefault(WidgetAppearanceSettings())
    }

    private fun parseScoresMap(raw: String): Map<String, Int> {
        if (raw.isBlank()) return emptyMap()
        return raw.split(";")
            .mapNotNull { entry ->
                val parts = entry.split("=", limit = 2)
                val key = parts.getOrNull(0)?.trim().orEmpty()
                val value = parts.getOrNull(1)?.trim()?.toIntOrNull()
                if (key.isNotEmpty() && value != null) key to value else null
            }
            .toMap()
    }
}
