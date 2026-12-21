package com.hapluck.zhiyu.domain.model

/**
 * 领域模型：整个 App 内部流转的都是这些类。
 * 它们不依赖 Room 注解、也不依赖接口 JSON 的结构，换数据库/换数据源时不用动业务代码。
 */
data class City(
    val id: String,
    val name: String,
    val province: String,
    val latitude: Double,
    val longitude: Double,
)

data class CurrentWeather(
    val tempC: Double,
    val feelsLikeC: Double,
    val humidity: Int,        // 相对湿度 %
    val windKmh: Double,      // 风速 km/h
    val weatherCode: Int,     // WMO 天气码
)

/** 逐小时预报（只保留「未来 24 小时」） */
data class HourlyItem(
    val time: String,         // 城市当地时间 "2026-12-21T15:00"
    val tempC: Double,
    val precipProb: Int,      // 降水概率 0-100
    val weatherCode: Int,
)

data class DailyItem(
    val date: String,         // "2026-12-21"
    val weatherCode: Int,
    val maxC: Double,
    val minC: Double,
    val precipProbMax: Int,
    val sunrise: String,      // "2026-12-21T06:58"
    val sunset: String,       // "2026-12-21T17:45"
)

/**
 * 一个城市的一次完整天气快照。
 * fetchedAt 是「本地写入缓存的时刻」，用来判断数据新旧、显示「更新于 HH:mm」。
 */
data class WeatherReport(
    val cityId: String,
    val fetchedAt: Long,
    val current: CurrentWeather,
    val hourly: List<HourlyItem>,
    val daily: List<DailyItem>,
)
