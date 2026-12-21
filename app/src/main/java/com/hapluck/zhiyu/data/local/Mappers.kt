package com.hapluck.zhiyu.data.local

import com.hapluck.zhiyu.data.local.entity.CityEntity
import com.hapluck.zhiyu.data.local.entity.CurrentWeatherEntity
import com.hapluck.zhiyu.data.local.entity.DailyWeatherEntity
import com.hapluck.zhiyu.data.local.entity.HourlyWeatherEntity
import com.hapluck.zhiyu.data.local.entity.ReportWithDetails
import com.hapluck.zhiyu.domain.model.City
import com.hapluck.zhiyu.domain.model.CurrentWeather
import com.hapluck.zhiyu.domain.model.DailyItem
import com.hapluck.zhiyu.domain.model.HourlyItem
import com.hapluck.zhiyu.domain.model.WeatherReport

/**
 * 数据库实体 <-> 领域模型 的转换。
 * 实体是「表结构」，领域模型是「业务语言」，两者分开的代价是要写转换，
 * 好处是以后改表结构（加字段、拆表）不会波及 UI 和 ViewModel。
 */

fun CityEntity.toDomain(): City = City(
    id = id,
    name = name,
    province = province,
    latitude = latitude,
    longitude = longitude,
)

fun City.toEntity(addedAt: Long): CityEntity = CityEntity(
    id = id,
    name = name,
    province = province,
    latitude = latitude,
    longitude = longitude,
    addedAt = addedAt,
)

fun ReportWithDetails.toDomain(): WeatherReport = WeatherReport(
    cityId = current.cityId,
    fetchedAt = current.fetchedAt,
    current = CurrentWeather(
        tempC = current.tempC,
        feelsLikeC = current.feelsLikeC,
        humidity = current.humidity,
        windKmh = current.windKmh,
        weatherCode = current.weatherCode,
    ),
    // @Relation 查出来的列表不带排序保证，这里统一按时间排一次
    hourly = hourly.sortedBy { it.time }.map {
        HourlyItem(time = it.time, tempC = it.tempC, precipProb = it.precipProb, weatherCode = it.weatherCode)
    },
    daily = daily.sortedBy { it.date }.map {
        DailyItem(
            date = it.date,
            weatherCode = it.weatherCode,
            maxC = it.maxC,
            minC = it.minC,
            precipProbMax = it.precipProbMax,
            sunrise = it.sunrise,
            sunset = it.sunset,
        )
    },
)

fun WeatherReport.toEntities(): ReportWithDetails = ReportWithDetails(
    current = CurrentWeatherEntity(
        cityId = cityId,
        tempC = current.tempC,
        feelsLikeC = current.feelsLikeC,
        humidity = current.humidity,
        windKmh = current.windKmh,
        weatherCode = current.weatherCode,
        fetchedAt = fetchedAt,
    ),
    hourly = hourly.map {
        HourlyWeatherEntity(
            cityId = cityId,
            time = it.time,
            tempC = it.tempC,
            precipProb = it.precipProb,
            weatherCode = it.weatherCode,
        )
    },
    daily = daily.map {
        DailyWeatherEntity(
            cityId = cityId,
            date = it.date,
            weatherCode = it.weatherCode,
            maxC = it.maxC,
            minC = it.minC,
            precipProbMax = it.precipProbMax,
            sunrise = it.sunrise,
            sunset = it.sunset,
        )
    },
)
