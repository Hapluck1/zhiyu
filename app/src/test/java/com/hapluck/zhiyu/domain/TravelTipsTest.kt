package com.hapluck.zhiyu.domain

import com.hapluck.zhiyu.TestData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 出行建议的规则测试：每个阈值两侧各测一次，外加「数据为空」的兜底。
 */
class TravelTipsTest {

    @Test
    fun `no rain and mild swing yields two tips in fixed order`() {
        // 默认样本：未来 12 小时降水概率全 0，今天 15°/10°（温差 5℃）
        val tips = TravelTips.evaluate(TestData.report())

        assertEquals(2, tips.size)
        assertEquals("🌤️", tips[0].emoji)
        assertTrue(tips[0].text.contains("0%"))
        assertEquals("👕", tips[1].emoji)
        assertTrue(tips[1].text.contains("5℃"))
    }

    @Test
    fun `rain at or above 60 percent reminds to take an umbrella`() {
        val probs = MutableList(24) { 10 }.apply { this[5] = 60 }
        val tips = TravelTips.evaluate(TestData.report(hourly = TestData.hourly(probs)))

        assertEquals("☔", tips.first().emoji)
        assertTrue(tips.first().text.contains("60%"))
    }

    @Test
    fun `rain between 30 and 59 percent suggests an umbrella`() {
        val probs = MutableList(24) { 10 }.apply { this[3] = 59 }
        val tips = TravelTips.evaluate(TestData.report(hourly = TestData.hourly(probs)))

        assertEquals("🌦️", tips.first().emoji)
        assertTrue(tips.first().text.contains("59%"))
    }

    @Test
    fun `rain probability beyond the 12 hour window is ignored`() {
        // 第 13 小时（下标 12）给 90%，不在「未来 12 小时」窗口内
        val probs = MutableList(24) { 10 }.apply { this[12] = 90 }
        val tips = TravelTips.evaluate(TestData.report(hourly = TestData.hourly(probs)))

        assertEquals("🌤️", tips.first().emoji)
        assertTrue(tips.first().text.contains("10%"))
    }

    @Test
    fun `swing at or above 8 degrees reminds to bring a jacket`() {
        val report = TestData.report(daily = TestData.daily(maxTemps = listOf(20.0), minTemps = listOf(10.0)))
        val tips = TravelTips.evaluate(report)

        assertEquals("🧥", tips[1].emoji)
        assertTrue(tips[1].text.contains("10℃"))
    }

    @Test
    fun `swing below 5 degrees gives the calm tip`() {
        val report = TestData.report(daily = TestData.daily(maxTemps = listOf(15.0), minTemps = listOf(12.4)))
        val tips = TravelTips.evaluate(report)

        assertEquals("😌", tips[1].emoji)
        assertTrue(tips[1].text.contains("3℃"))
    }

    @Test
    fun `strong wind adds a third tip only when it reaches the threshold`() {
        val windy = TestData.report(current = TestData.current().copy(windKmh = 25.0))
        val calm = TestData.report(current = TestData.current().copy(windKmh = 24.9))

        val windyTips = TravelTips.evaluate(windy)
        assertEquals(3, windyTips.size)
        assertEquals("💨", windyTips[2].emoji)
        assertTrue(windyTips[2].text.contains("25.0 km/h"))

        assertEquals(2, TravelTips.evaluate(calm).size)
    }

    @Test
    fun `empty hourly and daily data yields no rain or swing tip without crash`() {
        val tips = TravelTips.evaluate(TestData.report(hourly = emptyList(), daily = emptyList()))

        assertTrue(tips.isEmpty())
        assertFalse(tips.any { it.emoji == "☔" })
    }
}
