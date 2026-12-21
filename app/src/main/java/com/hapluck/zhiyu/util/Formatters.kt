package com.hapluck.zhiyu.util

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * 展示层格式化工具：全部是纯函数（不碰 Android 资源、不碰 Context），
 * 好处是 ViewModel 和单元测试都能直接调用。
 */
object Formatters {

    private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    /** 15.1 -> "15°" */
    fun temp(value: Double): String = "${Math.round(value)}°"

    /** "2026-12-21T18:00" -> "18时"（首页横向小时卡用的短标签） */
    fun hourShort(isoTime: String): String {
        val hh = isoTime.substringAfter('T', "").take(2)
        return if (hh.length == 2) "${hh}时" else isoTime
    }

    /** "2026-12-21T18:00" -> "18:00" */
    fun clock(isoTime: String): String {
        val t = isoTime.substringAfter('T', "")
        return if (t.length >= 5) t.substring(0, 5) else isoTime
    }

    /** 写入缓存的时刻 -> "14:20"（设备时区） */
    fun updatedAt(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String =
        TIME_FORMATTER.format(Instant.ofEpochMilli(epochMillis).atZone(zone))

    /** 7 天预报里的第 index 天：0 -> 今天，1 -> 明天，其余按星期几 */
    fun dayLabel(dateIso: String, index: Int): String = when (index) {
        0 -> "今天"
        1 -> "明天"
        else -> runCatching { weekday(LocalDate.parse(dateIso).dayOfWeek) }.getOrDefault(dateIso)
    }

    private fun weekday(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "周一"
        DayOfWeek.TUESDAY -> "周二"
        DayOfWeek.WEDNESDAY -> "周三"
        DayOfWeek.THURSDAY -> "周四"
        DayOfWeek.FRIDAY -> "周五"
        DayOfWeek.SATURDAY -> "周六"
        DayOfWeek.SUNDAY -> "周日"
    }

    fun feelsLike(tempC: Double): String = "体感 ${tempValue(tempC)}"

    fun humidity(percent: Int): String = "湿度 ${humidityValue(percent)}"

    fun wind(kmh: Double): String = "风 ${windValue(kmh)}"

    /** 首页三列速览用：只给数值，不带「体感 / 湿度 / 风」前缀（前缀是布局里的静态标签） */
    fun tempValue(tempC: Double): String = "${Math.round(tempC)}°"

    fun humidityValue(percent: Int): String = "$percent%"

    fun windValue(kmh: Double): String = String.format(Locale.US, "%.1f km/h", kmh)
}
