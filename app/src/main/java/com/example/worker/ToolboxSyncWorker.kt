package com.example.worker

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.data.BackgroundSyncSettings
import com.example.data.CachedRssDigest
import com.example.data.CachedWidgetWeather
import com.example.data.PreferencesRepository
import com.example.network.CityGeoItem
import com.example.network.EarthquakeEvent
import com.example.network.OnlineExtraParsers
import com.example.network.OnlineExtraRepository
import com.example.network.OnlinePayloadParsers
import com.example.network.OnlinePhase2Parsers
import com.example.network.OnlinePhase2Repository
import com.example.network.OnlineToolkitRepository
import com.example.service.ToolboxNotificationHelper
import com.example.widget.CurrencyGlanceWidget
import com.example.widget.WeatherGlanceWidget
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object BackgroundSyncLogic {
    fun selectNewEarthquakeAlert(
        events: List<EarthquakeEvent>,
        minMagnitude: Double,
        lastAlertedId: String,
        nowMillis: Long = System.currentTimeMillis(),
        maxAgeMillis: Long = 24 * 3_600_000L
    ): EarthquakeEvent? {
        return events
            .asSequence()
            .filter { it.magnitude >= minMagnitude }
            .filter { it.timeMillis <= 0L || (nowMillis - it.timeMillis) <= maxAgeMillis }
            .sortedByDescending { it.magnitude }
            .firstOrNull { it.id != lastAlertedId }
    }
}

object BackgroundSyncScheduler {
    private const val PERIODIC_WORK_NAME = "toolbox_periodic_sync"
    private const val IMMEDIATE_WORK_PREFIX = "toolbox_immediate_sync_"

    fun applySettings(context: Context, settings: BackgroundSyncSettings) {
        val wm = WorkManager.getInstance(context.applicationContext)
        val wantsAnyPeriodic = settings.syncEnabled &&
            (settings.syncRatesAndWeather || settings.earthquakeAlertEnabled || settings.rssDigestEnabled)

        if (!wantsAnyPeriodic) {
            wm.cancelUniqueWork(PERIODIC_WORK_NAME)
            return
        }

        val networkType = if (settings.wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(networkType)
            .setRequiresBatteryNotLow(true)
            .build()

        val hours = settings.intervalHours.coerceIn(1, 24).toLong()
        val request = PeriodicWorkRequestBuilder<ToolboxSyncWorker>(hours, TimeUnit.HOURS)
            .setConstraints(constraints)
            .setInputData(workDataOf(ToolboxSyncWorker.KEY_TARGET to ToolboxSyncWorker.TARGET_PERIODIC))
            .build()

        wm.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun triggerImmediateSync(context: Context, target: String = ToolboxSyncWorker.TARGET_MANUAL) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<ToolboxSyncWorker>()
            .setConstraints(constraints)
            .setInputData(workDataOf(ToolboxSyncWorker.KEY_TARGET to target))
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            "$IMMEDIATE_WORK_PREFIX$target",
            ExistingWorkPolicy.REPLACE,
            request
        )
    }
}

class ToolboxSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefs = PreferencesRepository(applicationContext)
        val settings = prefs.getBackgroundSyncSettingsSnapshot()
        val target = inputData.getString(KEY_TARGET) ?: TARGET_MANUAL
        val isManualOrWidget = target != TARGET_PERIODIC

        if (!isManualOrWidget && !settings.syncEnabled) {
            return Result.success()
        }

        val baseRepo = OnlineToolkitRepository()
        val extraRepo = OnlineExtraRepository(baseRepo)
        val phase2Repo = OnlinePhase2Repository(baseRepo)

        val completedTasks = mutableListOf<String>()
        var updatedAlertedQuakeId = settings.lastAlertedQuakeId

        val shouldSyncRates = when (target) {
            TARGET_CURRENCY, TARGET_MANUAL -> true
            TARGET_WEATHER -> false
            else -> settings.syncRatesAndWeather
        }
        val shouldSyncWeather = when (target) {
            TARGET_WEATHER, TARGET_MANUAL -> true
            TARGET_CURRENCY -> false
            else -> settings.syncRatesAndWeather
        }
        val shouldCheckQuakes = target == TARGET_PERIODIC && settings.earthquakeAlertEnabled
        val shouldCheckRss = (target == TARGET_PERIODIC || target == TARGET_MANUAL) && settings.rssDigestEnabled

        if (shouldSyncRates) {
            val cachedBase = prefs.getCachedRatesRawSnapshot().first
                ?.let { OnlinePayloadParsers.decodeSnapshot(it)?.base }
                ?: "USD"
            baseRepo.fetchExchangeRates(cachedBase).onSuccess { snap ->
                prefs.saveCachedRates(OnlinePayloadParsers.encodeSnapshot(snap), snap.fetchedAtMillis)
                completedTasks.add("汇率(${snap.base})")
            }
        }

        if (shouldSyncWeather) {
            val cities = OnlinePhase2Parsers.decodeSavedCities(prefs.getSavedCitiesJsonSnapshot())
            val primaryCity = cities.firstOrNull()?.toGeoItem() ?: CityGeoItem(
                name = "北京",
                country = "中国",
                admin1 = "北京",
                latitude = 39.9042,
                longitude = 116.4074,
                timezone = "Asia/Shanghai"
            )
            extraRepo.fetchWeather(primaryCity, useFahrenheit = false).onSuccess { bundle ->
                prefs.saveCachedWidgetWeather(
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
                completedTasks.add("天气(${bundle.city.name})")
            }
        }

        if (shouldCheckQuakes) {
            extraRepo.fetchEarthquakes(minMagnitude = settings.earthquakeMinMagnitude, daysBack = 1)
                .onSuccess { list ->
                    completedTasks.add("地震监测")
                    val alert = BackgroundSyncLogic.selectNewEarthquakeAlert(
                        events = list,
                        minMagnitude = settings.earthquakeMinMagnitude,
                        lastAlertedId = settings.lastAlertedQuakeId
                    )
                    if (alert != null) {
                        updatedAlertedQuakeId = alert.id
                        val tsunamiTag = if (alert.tsunamiAlert) " · 含海啸预警" else ""
                        ToolboxNotificationHelper.postEarthquakeAlertNotification(
                            applicationContext,
                            title = "M${String.format(Locale.US, "%.1f", alert.magnitude)} 地震速报$tsunamiTag",
                            detail = "${alert.place} · 震源深度 ${String.format(Locale.US, "%.1f", alert.depthKm)} km"
                        )
                    }
                }
        }

        if (shouldCheckRss) {
            val feeds = OnlinePhase2Parsers.decodeRssFeeds(prefs.getRssFeedsJsonSnapshot())
            val firstFeed = feeds.firstOrNull()
            if (firstFeed != null) {
                phase2Repo.fetchRssFeed(firstFeed.url).onSuccess { articles ->
                    val topTitle = articles.firstOrNull()?.title.orEmpty()
                    val previousDigest = prefs.getCachedRssDigestSnapshot()
                    prefs.saveCachedRssDigest(
                        CachedRssDigest(
                            feedTitle = firstFeed.title,
                            latestHeadline = topTitle,
                            articleCount = articles.size,
                            updatedAtMillis = System.currentTimeMillis()
                        )
                    )
                    completedTasks.add("RSS(${firstFeed.title})")
                    if (target == TARGET_PERIODIC &&
                        topTitle.isNotBlank() &&
                        previousDigest != null &&
                        previousDigest.latestHeadline != topTitle
                    ) {
                        ToolboxNotificationHelper.postRssDigestNotification(
                            applicationContext,
                            feedTitle = firstFeed.title,
                            headline = topTitle
                        )
                    }
                }
            }
        }

        val timeFmt = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA)
        val now = System.currentTimeMillis()
        val summaryText = if (completedTasks.isNotEmpty()) {
            "${timeFmt.format(Date(now))} 已更新：${completedTasks.joinToString("、")}"
        } else {
            "${timeFmt.format(Date(now))} 同步未能连接公共节点"
        }

        prefs.updateBackgroundSyncSettings { cur ->
            cur.copy(
                lastSyncAtMillis = now,
                lastSyncSummary = summaryText,
                lastAlertedQuakeId = updatedAlertedQuakeId
            )
        }

        runCatching { WeatherGlanceWidget().updateAll(applicationContext) }
        runCatching { CurrencyGlanceWidget().updateAll(applicationContext) }

        return Result.success()
    }

    companion object {
        const val KEY_TARGET = "target"
        const val TARGET_PERIODIC = "periodic"
        const val TARGET_MANUAL = "manual"
        const val TARGET_WEATHER = "weather"
        const val TARGET_CURRENCY = "currency"
    }
}
