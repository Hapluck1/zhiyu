package com.hapluck.zhiyu.domain

import com.hapluck.zhiyu.TestData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertEvaluatorTest {

    @Test
    fun `no alerts when rain stays low and temperature is stable`() {
        val report = TestData.report(
            hourly = TestData.hourly(List(24) { 10 }),
            daily = TestData.daily(List(7) { 18.0 }),
        )
        assertTrue(AlertEvaluator.evaluate(report).isEmpty())
    }

    @Test
    fun `rain alert fires when probability reaches threshold within 12 hours`() {
        val probs = MutableList(24) { 10 }.apply { this[3] = 60 } // 15:00 起第 4 条 = 18:00
        val report = TestData.report(
            hourly = TestData.hourly(probs),
            daily = TestData.daily(List(7) { 18.0 }),
        )
        val alerts = AlertEvaluator.evaluate(report)
        assertEquals(1, alerts.size)
        assertEquals("知雨提醒 · 降雨", alerts[0].title)
        assertEquals("预计 18:00 前后降雨概率升至 60%，出门记得带伞。", alerts[0].message)
    }

    @Test
    fun `rain alert says current period when the first hour already hits`() {
        val probs = MutableList(24) { 10 }.apply { this[0] = 80 }
        val alerts = AlertEvaluator.evaluate(
            TestData.report(hourly = TestData.hourly(probs), daily = TestData.daily(List(7) { 18.0 }))
        )
        assertEquals(1, alerts.size)
        assertTrue(alerts[0].message.startsWith("当前时段降雨概率升至 80%"))
    }

    @Test
    fun `rain beyond 12 hours is ignored`() {
        val probs = MutableList(24) { 10 }.apply { this[12] = 90 } // 第 13 个小时
        val alerts = AlertEvaluator.evaluate(
            TestData.report(hourly = TestData.hourly(probs), daily = TestData.daily(List(7) { 18.0 }))
        )
        assertTrue(alerts.isEmpty())
    }

    @Test
    fun `59 percent is just below the rain threshold`() {
        val alerts = AlertEvaluator.evaluate(
            TestData.report(hourly = TestData.hourly(List(24) { 59 }), daily = TestData.daily(List(7) { 18.0 }))
        )
        assertTrue(alerts.isEmpty())
    }

    @Test
    fun `temp drop alert fires when tomorrow is 5 degrees colder`() {
        val report = TestData.report(
            hourly = TestData.hourly(List(24) { 0 }),
            daily = TestData.daily(maxTemps = listOf(20.0, 15.0, 16.0, 17.0, 18.0, 18.0, 18.0)),
        )
        val alerts = AlertEvaluator.evaluate(report)
        assertEquals(1, alerts.size)
        assertEquals("知雨提醒 · 降温", alerts[0].title)
        assertEquals("明天最高温比今天低 5℃，记得添件外套。", alerts[0].message)
    }

    @Test
    fun `temp drop of 4_9 degrees is not enough`() {
        val report = TestData.report(
            daily = TestData.daily(maxTemps = listOf(20.0, 15.1, 16.0, 17.0, 18.0, 18.0, 18.0)),
        )
        assertTrue(AlertEvaluator.evaluate(report).isEmpty())
    }

    @Test
    fun `rain and temp drop alerts can fire together`() {
        val probs = MutableList(24) { 0 }.apply { this[1] = 70 }
        val report = TestData.report(
            hourly = TestData.hourly(probs),
            daily = TestData.daily(maxTemps = listOf(25.0, 18.0, 18.0, 18.0, 18.0, 18.0, 18.0)),
        )
        val alerts = AlertEvaluator.evaluate(report)
        assertEquals(listOf("知雨提醒 · 降雨", "知雨提醒 · 降温"), alerts.map { it.title })
    }

    @Test
    fun `single-day forecast produces no temp drop alert`() {
        val report = TestData.report(daily = TestData.daily(maxTemps = listOf(20.0)))
        assertTrue(AlertEvaluator.evaluate(report).isEmpty())
    }
}
