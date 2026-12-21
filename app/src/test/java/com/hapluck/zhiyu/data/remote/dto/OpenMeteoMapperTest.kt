package com.hapluck.zhiyu.data.remote.dto

import com.google.gson.Gson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenMeteoMapperTest {

    private val gson = Gson()

    /** 按真实接口返回裁剪出来的夹具：当前时间 15:00，逐小时里故意多给了一条 14:00 的数据 */
    private val sampleJson = """
        {
          "current": {
            "time": "2026-12-21T15:00",
            "temperature_2m": 15.1,
            "relative_humidity_2m": 51,
            "apparent_temperature": 12.9,
            "weather_code": 0,
            "wind_speed_10m": 6.6
          },
          "hourly": {
            "time": ["2026-12-21T14:00", "2026-12-21T15:00", "2026-12-21T16:00"],
            "temperature_2m": [14.8, 15.1, 15.5],
            "precipitation_probability": [0, 5, 20],
            "weather_code": [0, 0, 1]
          },
          "daily": {
            "time": ["2026-12-21", "2026-12-22"],
            "weather_code": [0, 2],
            "temperature_2m_max": [15.2, 19.0],
            "temperature_2m_min": [8.1, 12.0],
            "precipitation_probability_max": [0, 8],
            "sunrise": ["2026-12-21T06:58", "2026-12-22T06:59"],
            "sunset": ["2026-12-21T17:45", "2026-12-22T17:45"]
          }
        }
    """.trimIndent()

    @Test
    fun `maps current hourly and daily into domain model`() {
        val dto = gson.fromJson(sampleJson, OpenMeteoResponse::class.java)
        val report = dto.toDomain("shenzhen", 1000L)
        assertNotNull(report)
        report!!

        assertEquals("shenzhen", report.cityId)
        assertEquals(1000L, report.fetchedAt)
        assertEquals(15.1, report.current.tempC, 0.0001)
        assertEquals(12.9, report.current.feelsLikeC, 0.0001)
        assertEquals(51, report.current.humidity)

        // 14:00 早于当前时间 15:00，应该被裁掉
        assertEquals(2, report.hourly.size)
        assertEquals("2026-12-21T15:00", report.hourly[0].time)
        assertEquals(20, report.hourly[1].precipProb)

        assertEquals(2, report.daily.size)
        assertEquals("2026-12-21T06:58", report.daily[0].sunrise)
        assertEquals(19.0, report.daily[1].maxC, 0.0001)
    }

    @Test
    fun `missing current section returns null`() {
        val dto = gson.fromJson("{}", OpenMeteoResponse::class.java)
        assertNull(dto.toDomain("shenzhen", 1L))
    }

    @Test
    fun `hourly is sliced to 24 items starting from the current hour`() {
        val times = (0 until 48).map { i ->
            val day = if (i < 24) "21" else "22"
            "2026-12-${day}T%02d:00".format(i % 24)
        }
        val dto = OpenMeteoResponse(
            current = CurrentDto(
                time = "2026-12-21T15:00",
                temperature2m = 15.0,
                relativeHumidity2m = 50,
                apparentTemperature = 14.0,
                weatherCode = 0,
                windSpeed10m = 5.0,
            ),
            hourly = HourlyDto(
                time = times,
                temperature2m = List(48) { 15.0 },
                precipitationProbability = List(48) { 0 },
                weatherCode = List(48) { 0 },
            ),
            daily = null,
        )

        val report = dto.toDomain("shenzhen", 1L)!!
        assertEquals(24, report.hourly.size)
        assertEquals("2026-12-21T15:00", report.hourly.first().time)
        assertEquals("2026-12-22T14:00", report.hourly.last().time)
        assertTrue(report.daily.isEmpty())
    }

    @Test
    fun `quarter-hour current time still starts from the current hour`() {
        // 真实接口的 current.time 是 15 分钟粒度（17:15），逐小时是整点；
        // 第一条应为 17:00（当前小时），而不是 18:00
        val dto = OpenMeteoResponse(
            current = CurrentDto(
                time = "2026-12-21T17:15",
                temperature2m = 14.0,
                relativeHumidity2m = 50,
                apparentTemperature = 12.0,
                weatherCode = 0,
                windSpeed10m = 5.0,
            ),
            hourly = HourlyDto(
                time = listOf("2026-12-21T16:00", "2026-12-21T17:00", "2026-12-21T18:00", "2026-12-21T19:00"),
                temperature2m = listOf(13.0, 14.0, 13.0, 12.0),
                precipitationProbability = listOf(0, 0, 5, 10),
                weatherCode = listOf(0, 0, 1, 1),
            ),
            daily = null,
        )

        val report = dto.toDomain("shenzhen", 1L)!!

        assertEquals(3, report.hourly.size)
        assertEquals("2026-12-21T17:00", report.hourly.first().time)
        assertEquals(14.0, report.hourly.first().tempC, 0.0001)
    }

    @Test
    fun `missing hourly section yields empty list instead of crash`() {
        val dto = OpenMeteoResponse(
            current = CurrentDto(
                time = "2026-12-21T15:00",
                temperature2m = 15.0,
                relativeHumidity2m = 50,
                apparentTemperature = 14.0,
                weatherCode = 0,
                windSpeed10m = 5.0,
            ),
            hourly = null,
            daily = null,
        )
        val report = dto.toDomain("shenzhen", 1L)!!
        assertTrue(report.hourly.isEmpty())
        assertTrue(report.daily.isEmpty())
    }
}
