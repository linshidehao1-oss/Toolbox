package com.example.widget

import android.content.Context
import androidx.glance.appwidget.updateAll

object ToolboxWidgetUpdater {
    suspend fun updateTodo(context: Context) {
        runCatching { TodoGlanceWidget().updateAll(context.applicationContext) }
    }

    suspend fun updateDays(context: Context) {
        runCatching { DaysCounterGlanceWidget().updateAll(context.applicationContext) }
    }

    suspend fun updateCounter(context: Context) {
        runCatching { CounterGlanceWidget().updateAll(context.applicationContext) }
    }

    suspend fun updatePomodoro(context: Context) {
        runCatching { PomodoroGlanceWidget().updateAll(context.applicationContext) }
    }

    suspend fun updateWeather(context: Context) {
        runCatching { WeatherGlanceWidget().updateAll(context.applicationContext) }
    }

    suspend fun updateCurrency(context: Context) {
        runCatching { CurrencyGlanceWidget().updateAll(context.applicationContext) }
    }

    suspend fun updateAll(context: Context) {
        updateTodo(context)
        updateDays(context)
        updateCounter(context)
        updatePomodoro(context)
        updateWeather(context)
        updateCurrency(context)
    }
}
