package com.example.widget

import com.example.network.ExchangeRateSnapshot
import com.example.network.OnlinePayloadParsers
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object WidgetFormatters {

    fun formatDayEventHeadline(targetUtcMillis: Long, todayUtcMillis: Long): String {
        val diffDays = TimeUnit.MILLISECONDS.toDays(targetUtcMillis - todayUtcMillis)
        return when {
            diffDays > 0L -> "还有 $diffDays 天"
            diffDays == 0L -> "就是今天"
            else -> "已过 ${abs(diffDays)} 天"
        }
    }

    fun formatCurrencyWidgetPrimary(snapshot: ExchangeRateSnapshot?, targetCode: String = "CNY"): String {
        if (snapshot == null) return "暂无缓存汇率"
        val fromCode = snapshot.base.ifBlank { "USD" }
        val effectiveTarget = if (fromCode == targetCode) {
            if (fromCode == "USD") "CNY" else "USD"
        } else {
            targetCode
        }
        val converted = OnlinePayloadParsers.computeCrossRate(100.0, fromCode, effectiveTarget, snapshot)
            ?: return "100 $fromCode"
        return "100 $fromCode ≈ ${String.format(Locale.US, "%.2f", converted)} $effectiveTarget"
    }

    fun formatShortSyncTime(updatedAtMillis: Long): String {
        if (updatedAtMillis <= 0L) return "未同步"
        val fmt = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA)
        return "${fmt.format(Date(updatedAtMillis))} 更新"
    }
}
