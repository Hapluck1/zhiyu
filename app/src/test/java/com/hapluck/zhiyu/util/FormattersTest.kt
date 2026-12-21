package com.hapluck.zhiyu.util

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class FormattersTest {

    @Test
    fun `temp rounds to nearest integer`() {
        assertEquals("15°", Formatters.temp(15.1))
        assertEquals("16°", Formatters.temp(15.6))
        assertEquals("0°", Formatters.temp(0.2))
    }

    @Test
    fun `hourShort takes the hour part`() {
        assertEquals("18时", Formatters.hourShort("2026-12-21T18:00"))
    }

    @Test
    fun `clock formats hour and minute`() {
        assertEquals("18:00", Formatters.clock("2026-12-21T18:00"))
    }

    @Test
    fun `updatedAt formats in the given timezone`() {
        val millis = Instant.parse("2026-12-21T06:20:00Z").toEpochMilli()
        assertEquals("14:20", Formatters.updatedAt(millis, ZoneId.of("Asia/Shanghai")))
    }

    @Test
    fun `dayLabel returns today tomorrow then weekday`() {
        // 2026-12-21 是周一
        assertEquals("今天", Formatters.dayLabel("2026-12-21", 0))
        assertEquals("明天", Formatters.dayLabel("2026-12-22", 1))
        assertEquals("周三", Formatters.dayLabel("2026-12-23", 2))
        assertEquals("周一", Formatters.dayLabel("2026-12-28", 3))
    }

    @Test
    fun `meta labels`() {
        assertEquals("湿度 51%", Formatters.humidity(51))
        assertEquals("风 6.6 km/h", Formatters.wind(6.6))
        assertEquals("体感 13°", Formatters.feelsLike(12.9))
    }
}
