package com.hapluck.zhiyu.data.remote.dto

import com.google.gson.annotations.SerializedName

/**
 * Open-Meteo 接口返回的 JSON 对应的 DTO。
 * 字段全部可空：接口可能加字段/缺字段，解析层先兜住，再由 Mapper 决定「缺了哪个就当数据不完整」。
 */
data class OpenMeteoResponse(
    @SerializedName("current") val current: CurrentDto? = null,
    @SerializedName("hourly") val hourly: HourlyDto? = null,
    @SerializedName("daily") val daily: DailyDto? = null,
)

data class CurrentDto(
    @SerializedName("time") val time: String? = null,
    @SerializedName("temperature_2m") val temperature2m: Double? = null,
    @SerializedName("relative_humidity_2m") val relativeHumidity2m: Int? = null,
    @SerializedName("apparent_temperature") val apparentTemperature: Double? = null,
    @SerializedName("weather_code") val weatherCode: Int? = null,
    @SerializedName("wind_speed_10m") val windSpeed10m: Double? = null,
)

data class HourlyDto(
    @SerializedName("time") val time: List<String>? = null,
    @SerializedName("temperature_2m") val temperature2m: List<Double?>? = null,
    @SerializedName("precipitation_probability") val precipitationProbability: List<Int?>? = null,
    @SerializedName("weather_code") val weatherCode: List<Int?>? = null,
)

data class DailyDto(
    @SerializedName("time") val time: List<String>? = null,
    @SerializedName("weather_code") val weatherCode: List<Int?>? = null,
    @SerializedName("temperature_2m_max") val temperature2mMax: List<Double?>? = null,
    @SerializedName("temperature_2m_min") val temperature2mMin: List<Double?>? = null,
    @SerializedName("precipitation_probability_max") val precipitationProbabilityMax: List<Int?>? = null,
    @SerializedName("sunrise") val sunrise: List<String?>? = null,
    @SerializedName("sunset") val sunset: List<String?>? = null,
)
