package com.hapluck.zhiyu

import com.hapluck.zhiyu.domain.model.CurrentWeather
import com.hapluck.zhiyu.domain.model.DailyItem
import com.hapluck.zhiyu.domain.model.HourlyItem
import com.hapluck.zhiyu.domain.model.WeatherReport
import java.time.LocalDate
import java.time.LocalDateTime

/** 单元测试用的样本数据工厂 */
object TestData {

    fun current(temp: Double = 15.1): CurrentWeather = CurrentWeather(
        tempC = temp,
        feelsLikeC = 12.9,
        humidity = 51,
        windKmh = 6.6,
        weatherCode = 0,
    )

    fun hourly(
        probs: List<Int>,
        start: String = "2026-12-21T15:00",
        temps: List<Double> = emptyList(),
    ): List<HourlyItem> {
        val base = LocalDateTime.parse(start)
        return probs.mapIndexed { i, prob ->
            HourlyItem(
                time = base.plusHours(i.toLong()).toString(),
                tempC = temps.getOrElse(i) { 15.0 },
                precipProb = prob,
                weatherCode = 0,
            )
        }
    }

    fun daily(
        maxTemps: List<Double>,
        minTemps: List<Double> = maxTemps.map { it - 5 },
        startDate: String = "2026-12-21",
    ): List<DailyItem> {
        val base = LocalDate.parse(startDate)
        return maxTemps.mapIndexed { i, max ->
            val date = base.plusDays(i.toLong()).toString()
            DailyItem(
                date = date,
                weatherCode = 0,
                maxC = max,
                minC = minTemps.getOrElse(i) { max - 5 },
                precipProbMax = 0,
                sunrise = "${date}T06:58",
                sunset = "${date}T17:45",
            )
        }
    }

    fun report(
        cityId: String = "shenzhen",
        fetchedAt: Long = 1_767_000_000_000L,
        current: CurrentWeather = current(),
        hourly: List<HourlyItem> = hourly(List(24) { 0 }),
        daily: List<DailyItem> = daily(List(7) { 15.0 }),
    ): WeatherReport = WeatherReport(
        cityId = cityId,
        fetchedAt = fetchedAt,
        current = current,
        hourly = hourly,
        daily = daily,
    )
}
