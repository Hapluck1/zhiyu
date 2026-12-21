package com.hapluck.zhiyu.ui.common

import com.hapluck.zhiyu.domain.AlertEvaluator
import com.hapluck.zhiyu.domain.TravelTips
import com.hapluck.zhiyu.domain.WeatherCode
import com.hapluck.zhiyu.domain.model.WeatherReport
import com.hapluck.zhiyu.util.Formatters
import java.time.ZoneId
import kotlin.math.roundToInt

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
    val skyTheme = resolveSkyTheme()
    val dailyUi = buildDailyUi()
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
        skyTheme = skyTheme,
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
                probWeight = item.precipProb.coerceIn(0, 100),
            )
        },
        daily = dailyUi,
        sunriseLabel = today?.sunrise?.takeIf { it.isNotBlank() }?.let(Formatters::clock) ?: "—",
        sunsetLabel = today?.sunset?.takeIf { it.isNotBlank() }?.let(Formatters::clock) ?: "—",
    )
}

/**
 * 7 天列表 + 温度区间条。
 * 拿整周（最多 7 天）的最低温 ~ 最高温当总跨度，每天的 [minC, maxC] 映射成 0..100 的三段权重：
 * 前面留空 barStart、当天的区间 barLen、后面留空 barEnd，三段相加正好 100。
 */
private fun WeatherReport.buildDailyUi(): List<DailyUi> {
    if (daily.isEmpty()) return emptyList()
    val weekMin = daily.minOf { minOf(it.minC, it.maxC) }
    val weekMax = daily.maxOf { maxOf(it.minC, it.maxC) }
    val span = (weekMax - weekMin).coerceAtLeast(0.1)
    return daily.mapIndexed { index, item ->
        val len = (((item.maxC - item.minC) / span) * 100.0).coerceIn(14.0, 100.0).roundToInt()
        val start0 = ((item.minC - weekMin) / span) * 100.0
        val start = start0.coerceIn(0.0, (100 - len).toDouble()).roundToInt()
        val end = (100 - start - len).coerceAtLeast(0)
        DailyUi(
            dayLabel = Formatters.dayLabel(item.date, index),
            emoji = WeatherCode.emoji(item.weatherCode),
            condition = WeatherCode.describe(item.weatherCode),
            probLabel = "降水 ${item.precipProbMax}%",
            minLabel = Formatters.temp(item.minC),
            maxLabel = Formatters.temp(item.maxC),
            barStart = start,
            barLen = len,
            barEnd = end,
        )
    }
}

/**
 * 按「当前天气码 + 白天/夜间」选天空背景。
 * 白天/夜间用第一条逐小时预报的时间（就是当前小时）和今天的日出/日落比较；
 * 两条都是 Open-Meteo 返回的同格式本地时间字符串（"2026-12-21T16:00"），直接按字典序比即可。
 */
private fun WeatherReport.resolveSkyTheme(): SkyTheme {
    val isDay = run {
        val now = hourly.firstOrNull()?.time?.take(16) ?: return@run true
        val today = daily.firstOrNull() ?: return@run true
        val sunrise = today.sunrise.take(16)
        val sunset = today.sunset.take(16)
        if (sunrise.isBlank() || sunset.isBlank()) true else now in sunrise..sunset
    }
    return when (current.weatherCode) {
        0, 1 -> if (isDay) SkyTheme.CLEAR_DAY else SkyTheme.CLEAR_NIGHT
        2, 3 -> if (isDay) SkyTheme.CLOUDY_DAY else SkyTheme.CLOUDY_NIGHT
        45, 48 -> SkyTheme.FOG
        in 51..67, in 80..82, in 95..99 -> SkyTheme.RAIN
        in 71..77, 85, 86 -> SkyTheme.SNOW
        else -> if (isDay) SkyTheme.CLEAR_DAY else SkyTheme.CLEAR_NIGHT
    }
}
