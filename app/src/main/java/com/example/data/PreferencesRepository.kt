package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.ToolId
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.toolboxDataStore: DataStore<Preferences> by preferencesDataStore(name = "toolbox_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val FAVORITES = stringSetPreferencesKey("favorite_tools")
        val RECENTS = stringPreferencesKey("recent_tools")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val GAME_SCORES = stringPreferencesKey("game_high_scores")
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

    suspend fun toggleFavorite(toolKey: String) {
        context.toolboxDataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITES] ?: defaultFavorites
            prefs[Keys.FAVORITES] = if (toolKey in current) current - toolKey else current + toolKey
        }
    }

    suspend fun recordRecent(toolKey: String) {
        context.toolboxDataStore.edit { prefs ->
            val current = prefs[Keys.RECENTS].orEmpty()
                .split(",")
                .filter { it.isNotBlank() && it != toolKey }
            val updated = (listOf(toolKey) + current).take(6)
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
