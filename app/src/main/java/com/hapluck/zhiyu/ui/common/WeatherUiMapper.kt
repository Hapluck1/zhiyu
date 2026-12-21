package com.hapluck.zhiyu.ui.common

import com.hapluck.zhiyu.domain.AlertEvaluator
import com.hapluck.zhiyu.domain.TravelTips
import com.hapluck.zhiyu.domain.WeatherCode
import com.hapluck.zhiyu.domain.model.WeatherReport
import com.hapluck.zhiyu.util.Formatters
import java.time.ZoneId

/**
 * 领域模型 -> 展示模型。
 * 所有「15°」「18时」「今天」「降水 60%」这类展示文案都在这里一次算好，Fragment 直接拿来用。
 */
fun WeatherReport.toContentUi(
    cityName: String,
    offline: Boolean,
    refreshing: Boolean,
    zone: ZoneId = ZoneId.systemDefault(),
): WeatherContentUi {
    val today = daily.firstOrNull()
    return WeatherContentUi(
        cityName = cityName,
        tempLabel = Formatters.temp(current.tempC),
        condition = WeatherCode.describe(current.weatherCode),
        emoji = WeatherCode.emoji(current.weatherCode),
        feelsLikeLabel = Formatters.feelsLike(current.feelsLikeC),
        humidityLabel = Formatters.humidity(current.humidity),
        windLabel = Formatters.wind(current.windKmh),
        feelsLikeValue = Formatters.tempValue(current.feelsLikeC),
        humidityValue = Formatters.humidityValue(current.humidity),
        windValue = Formatters.windValue(current.windKmh),
        rangeLabel = if (today != null) {
            "今日 ${Formatters.temp(today.minC)} ~ ${Formatters.temp(today.maxC)}"
        } else {
            "今日 —"
        },
        updatedLabel = "更新于 ${Formatters.updatedAt(fetchedAt, zone)}",
        offline = offline,
        refreshing = refreshing,
        alerts = AlertEvaluator.evaluate(this),
        tips = TravelTips.evaluate(this),
        hourly = hourly.mapIndexed { index, item ->
            HourlyUi(
                // 第一条就是当前小时：首页横滑条和详情页都显示成「现在」并高亮
                timeLabel = if (index == 0) "现在" else Formatters.hourShort(item.time),
                emoji = WeatherCode.emoji(item.weatherCode),
                condition = WeatherCode.describe(item.weatherCode),
                tempLabel = Formatters.temp(item.tempC),
                probLabel = "${item.precipProb}%",
                isNow = index == 0,
            )
        },
        daily = daily.mapIndexed { index, item ->
            DailyUi(
                dayLabel = Formatters.dayLabel(item.date, index),
                emoji = WeatherCode.emoji(item.weatherCode),
                condition = WeatherCode.describe(item.weatherCode),
                rangeLabel = "${Formatters.temp(item.maxC)} / ${Formatters.temp(item.minC)}",
                probLabel = "降水 ${item.precipProbMax}%",
            )
        },
        sunriseLabel = today?.sunrise?.takeIf { it.isNotBlank() }?.let(Formatters::clock) ?: "—",
        sunsetLabel = today?.sunset?.takeIf { it.isNotBlank() }?.let(Formatters::clock) ?: "—",
    )
}
