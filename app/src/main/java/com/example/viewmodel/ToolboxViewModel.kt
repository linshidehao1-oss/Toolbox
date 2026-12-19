package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BackgroundSyncSettings
import com.example.data.CachedRssDigest
import com.example.data.CachedWidgetWeather
import com.example.data.PreferencesRepository
import com.example.data.WidgetAppearanceSettings
import com.example.data.local.CalcHistoryEntity
import com.example.data.local.CounterItemEntity
import com.example.data.local.DayEventEntity
import com.example.data.local.DecisionPresetEntity
import com.example.data.local.LocalToolboxRepository
import com.example.data.local.PomodoroRecordEntity
import com.example.data.local.ScoreMatchEntity
import com.example.data.local.TeleprompterScriptEntity
import com.example.data.local.TodoItemEntity
import com.example.data.local.ToolboxDatabase
import com.example.model.ToolSpec
import com.example.model.ToolboxCatalog
import com.example.network.ExchangeRateSnapshot
import com.example.network.HnStoryItem
import com.example.network.NetworkMonitor
import com.example.network.OnlineAudioParsers
import com.example.network.OnlineAudioRepository
import com.example.network.OnlineExtraParsers
import com.example.network.OnlineExtraRepository
import com.example.network.OnlinePayloadParsers
import com.example.network.OnlinePhase2Parsers
import com.example.network.OnlinePhase2Repository
import com.example.network.OnlineToolkitRepository
import com.example.network.PodcastShowItem
import com.example.network.RadioStationItem
import com.example.network.RssFeedSource
import com.example.network.SafeUrlValidator
import com.example.network.SavedWeatherCity
import com.example.network.WeatherForecastBundle
import com.example.ui.theme.ThemeMode
import com.example.widget.ToolboxWidgetUpdater
import com.example.worker.BackgroundSyncScheduler
import com.example.worker.ToolboxSyncWorker
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ToolboxUiState(
    val searchQuery: String = "",
    val favoriteKeys: Set<String> = emptySet(),
    val favoriteOrder: List<String> = emptyList(),
    val recentKeys: List<String> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = false,
    val hapticEnabled: Boolean = true,
    val gameHighScores: Map<String, Int> = emptyMap()
) {
    val favoriteTools: List<ToolSpec>
        get() {
            val allFavs = ToolboxCatalog.allTools.filter { it.id.key in favoriteKeys }
            if (favoriteOrder.isEmpty()) return allFavs
            val orderIndex = favoriteOrder.withIndex().associate { (idx, key) -> key to idx }
            return allFavs.sortedBy { orderIndex[it.id.key] ?: Int.MAX_VALUE }
        }

    val recentTools: List<ToolSpec>
        get() = recentKeys.mapNotNull { ToolboxCatalog.findByKey(it) }
}

data class LocalDataSummary(
    val calcHistoryCount: Int = 0,
    val decisionPresetsCount: Int = 0,
    val scriptsCount: Int = 0,
    val scoreMatchesCount: Int = 0,
    val dayEventsCount: Int = 0,
    val countersCount: Int = 0,
    val pomodoroCount: Int = 0,
    val todosCount: Int = 0
)

class ToolboxViewModel(application: Application) : AndroidViewModel(application) {
    private val appCtx = application.applicationContext
    private val prefsRepository = PreferencesRepository(appCtx)
    private val localRepo = LocalToolboxRepository(
        ToolboxDatabase.getInstance(appCtx)
    )
    private val networkMonitor = NetworkMonitor(appCtx)
    val onlineRepo = OnlineToolkitRepository()
    val extraRepo = OnlineExtraRepository(onlineRepo)
    val phase2Repo = OnlinePhase2Repository(onlineRepo)
    val audioRepo = OnlineAudioRepository(onlineRepo)
    private val searchQueryFlow = MutableStateFlow("")

    val isOnline: StateFlow<Boolean> = networkMonitor.isOnline

    val cachedExchangeRates: StateFlow<ExchangeRateSnapshot?> =
        prefsRepository.cachedRatesSnapshot
            .map { (raw, _) ->
                raw?.let { OnlinePayloadParsers.decodeSnapshot(it) }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null
            )

    val rssFeeds: StateFlow<List<RssFeedSource>> =
        prefsRepository.rssFeedsJson
            .map { OnlinePhase2Parsers.decodeRssFeeds(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = OnlinePhase2Parsers.defaultRssFeeds
            )

    val savedWeatherCities: StateFlow<List<SavedWeatherCity>> =
        prefsRepository.savedCitiesJson
            .map { OnlinePhase2Parsers.decodeSavedCities(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    val backgroundSyncSettings: StateFlow<BackgroundSyncSettings> =
        prefsRepository.backgroundSyncSettings
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = BackgroundSyncSettings()
            )

    val cachedWidgetWeather: StateFlow<CachedWidgetWeather?> =
        prefsRepository.cachedWidgetWeather
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null
            )

    val cachedRssDigest: StateFlow<CachedRssDigest?> =
        prefsRepository.cachedRssDigest
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = null
            )

    val favoriteRadioStations: StateFlow<List<RadioStationItem>> =
        prefsRepository.favoriteRadioJson
            .map { OnlineAudioParsers.decodeRadioStations(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    val subscribedPodcasts: StateFlow<List<PodcastShowItem>> =
        prefsRepository.subscribedPodcastsJson
            .map { OnlineAudioParsers.decodePodcastShows(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    val vpnFakeIpCompat: StateFlow<Boolean> =
        prefsRepository.vpnFakeIpCompat
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = true
            )

    val widgetAppearance: StateFlow<WidgetAppearanceSettings> =
        prefsRepository.widgetAppearance
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = WidgetAppearanceSettings()
            )

    init {
        viewModelScope.launch {
            localRepo.ensureSeeded()
        }
        viewModelScope.launch {
            prefsRepository.vpnFakeIpCompat.collect { enabled ->
                SafeUrlValidator.allowVpnFakeIp = enabled
            }
        }
    }

    override fun onCleared() {
        networkMonitor.unregister()
        super.onCleared()
    }

    val hnBookmarks: StateFlow<List<HnStoryItem>> =
        prefsRepository.hnBookmarksJson
            .map { OnlinePhase2Parsers.decodeHnBookmarks(it) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    val hnReadIds: StateFlow<Set<Long>> =
        prefsRepository.hnReadIds
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptySet()
            )

    val uiState: StateFlow<ToolboxUiState> = combine(
        searchQueryFlow,
        prefsRepository.favoriteToolIds,
        prefsRepository.favoriteToolOrder,
        prefsRepository.recentToolIds,
        prefsRepository.themeMode,
        prefsRepository.dynamicColor,
        prefsRepository.hapticEnabled,
        prefsRepository.gameHighScores
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        ToolboxUiState(
            searchQuery = values[0] as String,
            favoriteKeys = values[1] as Set<String>,
            favoriteOrder = values[2] as List<String>,
            recentKeys = values[3] as List<String>,
            themeMode = values[4] as ThemeMode,
            dynamicColor = values[5] as Boolean,
            hapticEnabled = values[6] as Boolean,
            gameHighScores = values[7] as Map<String, Int>
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ToolboxUiState()
    )

    val calcHistory: StateFlow<List<CalcHistoryEntity>> = localRepo.calcHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val decisionPresets: StateFlow<List<DecisionPresetEntity>> = localRepo.decisionPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val teleprompterScripts: StateFlow<List<TeleprompterScriptEntity>> = localRepo.teleprompterScripts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val scoreMatches: StateFlow<List<ScoreMatchEntity>> = localRepo.scoreMatches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val dayEvents: StateFlow<List<DayEventEntity>> = localRepo.dayEvents
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val counters: StateFlow<List<CounterItemEntity>> = localRepo.counters
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val pomodoroRecords: StateFlow<List<PomodoroRecordEntity>> = localRepo.pomodoroRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val todoItems: StateFlow<List<TodoItemEntity>> = localRepo.todoItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val localSummary: StateFlow<LocalDataSummary> = combine(
        calcHistory,
        decisionPresets,
        teleprompterScripts,
        scoreMatches,
        dayEvents,
        counters,
        pomodoroRecords,
        todoItems
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        LocalDataSummary(
            calcHistoryCount = (values[0] as List<*>).size,
            decisionPresetsCount = (values[1] as List<*>).size,
            scriptsCount = (values[2] as List<*>).size,
            scoreMatchesCount = (values[3] as List<*>).size,
            dayEventsCount = (values[4] as List<*>).size,
            countersCount = (values[5] as List<*>).size,
            pomodoroCount = (values[6] as List<*>).size,
            todosCount = (values[7] as List<*>).size
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LocalDataSummary())

    // Preferences
    fun updateSearchQuery(query: String) {
        searchQueryFlow.value = query
    }

    fun toggleFavorite(toolKey: String) {
        viewModelScope.launch { prefsRepository.toggleFavorite(toolKey) }
    }

    fun pinFavoriteToTop(toolKey: String) {
        viewModelScope.launch { prefsRepository.pinFavoriteToTop(toolKey) }
    }

    fun moveFavorite(toolKey: String, delta: Int) {
        viewModelScope.launch { prefsRepository.moveFavorite(toolKey, delta) }
    }

    fun toggleHnBookmark(story: HnStoryItem) {
        viewModelScope.launch {
            val current = hnBookmarks.value
            val updated = if (current.any { it.id == story.id }) {
                current.filterNot { it.id == story.id }
            } else {
                (listOf(story) + current).take(100)
            }
            prefsRepository.saveHnBookmarksJson(OnlinePhase2Parsers.encodeHnBookmarks(updated))
        }
    }

    fun markHnRead(storyId: Long) {
        viewModelScope.launch { prefsRepository.markHnStoryRead(storyId) }
    }

    fun onToolOpened(toolKey: String) {
        viewModelScope.launch { prefsRepository.recordRecent(toolKey) }
    }

    fun clearRecents() {
        viewModelScope.launch { prefsRepository.clearRecents() }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setDynamicColor(enabled) }
    }

    fun setHapticEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setHapticEnabled(enabled) }
    }

    fun setVpnFakeIpCompat(enabled: Boolean) {
        SafeUrlValidator.allowVpnFakeIp = enabled
        viewModelScope.launch { prefsRepository.setVpnFakeIpCompat(enabled) }
    }

    fun updateWidgetAppearance(transform: (WidgetAppearanceSettings) -> WidgetAppearanceSettings) {
        viewModelScope.launch {
            val updated = transform(prefsRepository.getWidgetAppearanceSnapshot())
            prefsRepository.saveWidgetAppearance(updated)
            ToolboxWidgetUpdater.updateAll(appCtx)
        }
    }

    // Background Sync Settings
    fun updateBackgroundSyncSettings(transform: (BackgroundSyncSettings) -> BackgroundSyncSettings) {
        viewModelScope.launch {
            prefsRepository.updateBackgroundSyncSettings(transform)
            val updated = prefsRepository.getBackgroundSyncSettingsSnapshot()
            BackgroundSyncScheduler.applySettings(appCtx, updated)
        }
    }

    fun triggerImmediateBackgroundSync() {
        BackgroundSyncScheduler.triggerImmediateSync(appCtx, ToolboxSyncWorker.TARGET_MANUAL)
    }

    // Calculator
    fun addCalcStep(expression: String, result: String) {
        viewModelScope.launch { localRepo.addCalcStep(expression, result) }
    }

    fun deleteCalcStep(id: Long) {
        viewModelScope.launch { localRepo.deleteCalcStep(id) }
    }

    fun clearCalcHistory() {
        viewModelScope.launch { localRepo.clearCalcHistory() }
    }

    // Decision Wheel
    fun parsePresetOptions(json: String): List<String> = localRepo.parseOptions(json)

    fun saveDecisionPreset(title: String, options: List<String>, existingId: Long? = null) {
        viewModelScope.launch { localRepo.saveDecisionPreset(title, options, existingId) }
    }

    fun deleteDecisionPreset(id: Long) {
        viewModelScope.launch { localRepo.deleteDecisionPreset(id) }
    }

    // Teleprompter
    fun saveScript(title: String, content: String, existingId: Long? = null) {
        viewModelScope.launch { localRepo.saveScript(title, content, existingId) }
    }

    fun deleteScript(id: Long) {
        viewModelScope.launch { localRepo.deleteScript(id) }
    }

    // Scoreboard
    fun saveScoreMatch(teamA: String, teamB: String, scoreA: Int, scoreB: Int) {
        viewModelScope.launch { localRepo.addScoreMatch(teamA, teamB, scoreA, scoreB) }
    }

    fun deleteScoreMatch(id: Long) {
        viewModelScope.launch { localRepo.deleteScoreMatch(id) }
    }

    fun clearScoreMatches() {
        viewModelScope.launch { localRepo.clearScoreMatches() }
    }

    // Days Counter
    fun saveDayEvent(
        title: String,
        targetUtcMillis: Long,
        categoryTag: String,
        isPinned: Boolean,
        existingId: Long? = null
    ) {
        viewModelScope.launch {
            localRepo.saveDayEvent(title, targetUtcMillis, categoryTag, isPinned, existingId)
            ToolboxWidgetUpdater.updateDays(appCtx)
        }
    }

    fun toggleDayPin(event: DayEventEntity) {
        viewModelScope.launch {
            localRepo.toggleDayPin(event)
            ToolboxWidgetUpdater.updateDays(appCtx)
        }
    }

    fun deleteDayEvent(id: Long) {
        viewModelScope.launch {
            localRepo.deleteDayEvent(id)
            ToolboxWidgetUpdater.updateDays(appCtx)
        }
    }

    // Counters
    fun addCounter(title: String, step: Int, target: Int) {
        viewModelScope.launch {
            localRepo.addCounter(title, step, target)
            ToolboxWidgetUpdater.updateCounter(appCtx)
        }
    }

    fun updateCounter(item: CounterItemEntity) {
        viewModelScope.launch {
            localRepo.updateCounter(item)
            ToolboxWidgetUpdater.updateCounter(appCtx)
        }
    }

    fun deleteCounter(id: Long) {
        viewModelScope.launch {
            localRepo.deleteCounter(id)
            ToolboxWidgetUpdater.updateCounter(appCtx)
        }
    }

    // Pomodoro
    fun recordPomodoroSession(minutes: Int) {
        viewModelScope.launch {
            localRepo.recordPomodoroSession(minutes)
            ToolboxWidgetUpdater.updatePomodoro(appCtx)
        }
    }

    fun clearPomodoroRecords() {
        viewModelScope.launch {
            localRepo.clearPomodoroRecords()
            ToolboxWidgetUpdater.updatePomodoro(appCtx)
        }
    }

    // Todos
    fun addTodo(title: String, categoryTag: String) {
        viewModelScope.launch {
            localRepo.addTodo(title, categoryTag)
            ToolboxWidgetUpdater.updateTodo(appCtx)
        }
    }

    fun toggleTodo(item: TodoItemEntity) {
        viewModelScope.launch {
            localRepo.toggleTodo(item)
            ToolboxWidgetUpdater.updateTodo(appCtx)
        }
    }

    fun deleteTodo(id: Long) {
        viewModelScope.launch {
            localRepo.deleteTodo(id)
            ToolboxWidgetUpdater.updateTodo(appCtx)
        }
    }

    fun clearCompletedTodos() {
        viewModelScope.launch {
            localRepo.clearCompletedTodos()
            ToolboxWidgetUpdater.updateTodo(appCtx)
        }
    }

    fun recordGameScore(gameKey: String, score: Int, lowerIsBetter: Boolean = false) {
        viewModelScope.launch {
            prefsRepository.updateGameHighScore(gameKey, score, lowerIsBetter)
        }
    }

    fun refreshConnectivity() {
        networkMonitor.refresh()
    }

    fun saveCachedExchangeRates(snapshot: ExchangeRateSnapshot) {
        viewModelScope.launch {
            val encoded = OnlinePayloadParsers.encodeSnapshot(snapshot)
            prefsRepository.saveCachedRates(encoded, snapshot.fetchedAtMillis)
            ToolboxWidgetUpdater.updateCurrency(appCtx)
        }
    }

    fun saveWeatherForecastForWidget(bundle: WeatherForecastBundle) {
        viewModelScope.launch {
            prefsRepository.saveCachedWidgetWeather(
                CachedWidgetWeather(
                    cityName = bundle.city.name,
                    country = bundle.city.country,
                    currentTemp = bundle.currentTemp,
                    tempUnit = bundle.tempUnit,
                    weatherCode = bundle.weatherCode,
                    weatherDesc = OnlineExtraParsers.weatherCodeToZh(bundle.weatherCode),
                    euAqi = bundle.euAqi,
                    updatedAtMillis = System.currentTimeMillis()
                )
            )
            ToolboxWidgetUpdater.updateWeather(appCtx)
        }
    }

    fun addRssFeed(title: String, url: String) {
        viewModelScope.launch {
            val current = rssFeeds.value
            val cleanUrl = url.trim()
            if (current.any { it.url == cleanUrl }) return@launch
            val item = RssFeedSource(
                id = "rss_${System.currentTimeMillis()}",
                title = title.trim().ifBlank { cleanUrl.removePrefix("https://").removePrefix("http://").substringBefore('/') },
                url = cleanUrl
            )
            prefsRepository.saveRssFeedsJson(OnlinePhase2Parsers.encodeRssFeeds(listOf(item) + current))
        }
    }

    fun removeRssFeed(id: String) {
        viewModelScope.launch {
            val updated = rssFeeds.value.filterNot { it.id == id }
            prefsRepository.saveRssFeedsJson(OnlinePhase2Parsers.encodeRssFeeds(updated))
        }
    }

    fun toggleSavedWeatherCity(city: SavedWeatherCity) {
        viewModelScope.launch {
            val current = savedWeatherCities.value
            val exists = current.any {
                it.name == city.name && kotlin.math.abs(it.latitude - city.latitude) < 0.05
            }
            val updated = if (exists) {
                current.filterNot { it.name == city.name && kotlin.math.abs(it.latitude - city.latitude) < 0.05 }
            } else {
                (listOf(city) + current).take(8)
            }
            prefsRepository.saveWeatherCitiesJson(OnlinePhase2Parsers.encodeSavedCities(updated))
        }
    }

    fun toggleFavoriteRadio(station: RadioStationItem) {
        viewModelScope.launch {
            val current = favoriteRadioStations.value
            val exists = current.any { it.id == station.id || it.streamUrl == station.streamUrl }
            val updated = if (exists) {
                current.filterNot { it.id == station.id || it.streamUrl == station.streamUrl }
            } else {
                (listOf(station) + current).take(50)
            }
            prefsRepository.saveFavoriteRadioJson(OnlineAudioParsers.encodeRadioStations(updated))
        }
    }

    fun toggleSubscribedPodcast(show: PodcastShowItem) {
        viewModelScope.launch {
            val current = subscribedPodcasts.value
            val exists = current.any { it.feedUrl == show.feedUrl }
            val updated = if (exists) {
                current.filterNot { it.feedUrl == show.feedUrl }
            } else {
                (listOf(show) + current).take(40)
            }
            prefsRepository.saveSubscribedPodcastsJson(OnlineAudioParsers.encodePodcastShows(updated))
        }
    }

    // Clear all local database records
    fun resetAllLocalData() {
        viewModelScope.launch {
            localRepo.resetAllLocalData()
            prefsRepository.clearRecents()
            prefsRepository.clearGameScores()
            prefsRepository.clearCachedRates()
            ToolboxWidgetUpdater.updateAll(appCtx)
        }
    }
}
