package com.hapluck.zhiyu.ui.common

import com.hapluck.zhiyu.TestData
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 展示层映射里两段「纯计算」的测试：
 *  - 天空背景主题：按当前天气码 + 当前离线时刻（第一条逐小时预报）与日出日落的比较来选
 *  - 7 天列表里的温度区间条：每天 [minC, maxC] 在整周跨度里映射成 barStart / barLen / barEnd（和为 100）
 */
class WeatherUiMapperTest {

    private fun skyTheme(
        code: Int,
        hour: String = "2026-12-21T12:00",
        sunrise: String = "2026-12-21T06:58",
        sunset: String = "2026-12-21T17:45",
    ): SkyTheme {
        val report = TestData.report(
            current = TestData.current().copy(weatherCode = code),
            hourly = TestData.hourly(probs = List(3) { 0 }, start = hour),
            daily = TestData.daily(maxTemps = List(3) { 15.0 }).map {
                it.copy(sunrise = sunrise, sunset = sunset)
            },
        )
        return report.toContentUi(cityName = "测试", offline = false, refreshing = false).skyTheme
    }

    @Test
    fun `晴天白天用 CLEAR_DAY`() {
        assertEquals(SkyTheme.CLEAR_DAY, skyTheme(code = 0, hour = "2026-12-21T12:00"))
    }

    @Test
    fun `晴天夜间用 CLEAR_NIGHT`() {
        assertEquals(SkyTheme.CLEAR_NIGHT, skyTheme(code = 1, hour = "2026-12-21T20:00"))
    }

    @Test
    fun `阴天按昼夜分别用 CLOUDY_DAY 和 CLOUDY_NIGHT`() {
        assertEquals(SkyTheme.CLOUDY_DAY, skyTheme(code = 3, hour = "2026-12-21T12:00"))
        assertEquals(SkyTheme.CLOUDY_NIGHT, skyTheme(code = 2, hour = "2026-12-21T23:00"))
    }

    @Test
    fun `雨雪雾各有独立主题`() {
        assertEquals(SkyTheme.RAIN, skyTheme(code = 61))
        assertEquals(SkyTheme.SNOW, skyTheme(code = 73))
        assertEquals(SkyTheme.FOG, skyTheme(code = 45))
    }

    @Test
    fun `日出日落缺失时默认按白天算`() {
        assertEquals(
            SkyTheme.CLEAR_DAY,
            skyTheme(code = 0, hour = "2026-12-21T23:00", sunrise = "", sunset = ""),
        )
    }

    @Test
    fun `逐小时第一条是现在并带上降水概率权重`() {
        val report = TestData.report(hourly = TestData.hourly(probs = listOf(60, 20, 0)))
        val ui = report.toContentUi(cityName = "测试", offline = false, refreshing = false)
        assertEquals("现在", ui.hourly.first().timeLabel)
        assertEquals(60, ui.hourly.first().probWeight)
        assertEquals(0, ui.hourly.last().probWeight)
    }

    @Test
    fun `温度区间条占满整周跨度且三段权重和为 100`() {
        // 整周最低 5℃、最高 20℃（跨度 15℃）；第一天 5~10℃，第二天 10~20℃
        val report = TestData.report(
            daily = TestData.daily(maxTemps = listOf(10.0, 20.0), minTemps = listOf(5.0, 10.0)),
        )
        val daily = report.toContentUi(cityName = "测试", offline = false, refreshing = false).daily
        assertEquals(2, daily.size)

        val cold = daily[0]
        assertEquals("5°", cold.minLabel)
        assertEquals("10°", cold.maxLabel)
        assertEquals(0, cold.barStart)
        assertEquals(33, cold.barLen)
        assertEquals(67, cold.barEnd)

        val warm = daily[1]
        assertEquals(33, warm.barStart)
        assertEquals(67, warm.barLen)
        assertEquals(0, warm.barEnd)

        daily.forEach { assertEquals(100, it.barStart + it.barLen + it.barEnd) }
    }
}
