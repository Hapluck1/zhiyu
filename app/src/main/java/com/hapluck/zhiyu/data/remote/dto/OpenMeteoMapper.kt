package com.hapluck.zhiyu.data.remote.dto

import com.hapluck.zhiyu.domain.model.CurrentWeather
import com.hapluck.zhiyu.domain.model.DailyItem
import com.hapluck.zhiyu.domain.model.HourlyItem
import com.hapluck.zhiyu.domain.model.WeatherReport

/**
 * DTO -> 领域模型。
 * 这是「网络层」和「业务层」之间唯一的翻译点：
 *  - 接口缺什么字段、怎么兜底，都只在这个文件里决定；
 *  - UI / ViewModel 只认 WeatherReport，不知道 JSON 长什么样。
 */
fun OpenMeteoResponse.toDomain(cityId: String, fetchedAt: Long): WeatherReport? {
    val c = current ?: return null
    val temp = c.temperature2m ?: return null
    val feelsLike = c.apparentTemperature ?: return null
    val humidity = c.relativeHumidity2m ?: return null
    val wind = c.windSpeed10m ?: return null
    val code = c.weatherCode ?: return null
    val nowTime = c.time ?: return null

    return WeatherReport(
        cityId = cityId,
        fetchedAt = fetchedAt,
        current = CurrentWeather(
            tempC = temp,
            feelsLikeC = feelsLike,
            humidity = humidity,
            windKmh = wind,
            weatherCode = code,
        ),
        hourly = hourly?.toDomain(nowTime).orEmpty(),
        daily = daily?.toDomain().orEmpty(),
    )
}

/**
 * 接口给的是「当天 00:00 起、共 168 条」的逐小时数组；
 * 首页要的是「从当前小时开始的未来 24 小时」，所以先找当前小时的下标，再往后取 24 条。
 *
 * 注意：current.time 是 15 分钟粒度（如 "17:15"），逐小时数组是整点（"17:00"、"18:00"）；
 * 直接按字符串比较会把 17:00 跳过、把 18:00 当成第一条（「现在」变成下一小时的数据，
 * 傍晚还会让昼夜判断提前进入夜晚），所以先把 current.time 截断到整点再比较。
 */
private fun HourlyDto.toDomain(nowTime: String): List<HourlyItem> {
    val times = time ?: return emptyList()
    val temps = temperature2m ?: return emptyList()
    val probs = precipitationProbability ?: return emptyList()
    val codes = weatherCode ?: return emptyList()

    val currentHour = if (nowTime.length >= 13) nowTime.take(13) + ":00" else nowTime
    val startIndex = times.indexOfFirst { it >= currentHour }.let { if (it < 0) 0 else it }
    val endIndex = minOf(times.size, startIndex + 24)

    return (startIndex until endIndex).mapNotNull { i ->
        val t = temps.getOrNull(i) ?: return@mapNotNull null
        val p = probs.getOrNull(i) ?: return@mapNotNull null
        val w = codes.getOrNull(i) ?: return@mapNotNull null
        HourlyItem(time = times[i], tempC = t, precipProb = p, weatherCode = w)
    }
}

private fun DailyDto.toDomain(): List<DailyItem> {
    val dates = time ?: return emptyList()
    return (0 until minOf(dates.size, 7)).mapNotNull { i ->
        val code = weatherCode?.getOrNull(i) ?: return@mapNotNull null
        val max = temperature2mMax?.getOrNull(i) ?: return@mapNotNull null
        val min = temperature2mMin?.getOrNull(i) ?: return@mapNotNull null
        DailyItem(
            date = dates[i],
            weatherCode = code,
            maxC = max,
            minC = min,
            precipProbMax = precipitationProbabilityMax?.getOrNull(i) ?: 0,
            sunrise = sunrise?.getOrNull(i).orEmpty(),
            sunset = sunset?.getOrNull(i).orEmpty(),
        )
    }
}
