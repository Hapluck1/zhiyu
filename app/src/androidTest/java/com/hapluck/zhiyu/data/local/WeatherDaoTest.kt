package com.hapluck.zhiyu.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hapluck.zhiyu.data.local.dao.WeatherDao
import com.hapluck.zhiyu.data.local.entity.CurrentWeatherEntity
import com.hapluck.zhiyu.data.local.entity.DailyWeatherEntity
import com.hapluck.zhiyu.data.local.entity.HourlyWeatherEntity
import com.hapluck.zhiyu.data.local.entity.ReportWithDetails
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Room 仪器化测试：在模拟器/真机上用内存数据库跑，验证 SQL 与 @Transaction 真的按预期工作。
 * 运行方式：连接设备后执行 `gradlew :app:connectedDebugAndroidTest`。
 */
@RunWith(AndroidJUnit4::class)
class WeatherDaoTest {

    private lateinit var db: ZhiyuDatabase
    private lateinit var dao: WeatherDao

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, ZhiyuDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dao = db.weatherDao()
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun replaceReport_overwritesOldRowsWithoutLeavingStaleData() = runBlocking {
        dao.replaceReport(buildReport(hours = 2, days = 2, temp = 10.0))
        dao.replaceReport(buildReport(hours = 2, days = 2, temp = 20.0))

        val stored = dao.getReport("shenzhen")
        assertNotNull(stored)
        assertEquals(20.0, stored!!.current.tempC, 0.001)
        // 还是 2 条，而不是 4 条：上一次的逐时/7 天数据确实被删掉了
        assertEquals(2, stored.hourly.size)
        assertEquals(2, stored.daily.size)
    }

    @Test
    fun observeReport_emitsWhenDataChanges() = runBlocking {
        assertNull(dao.observeReport("shenzhen").first())

        dao.replaceReport(buildReport(hours = 1, days = 1, temp = 12.0))

        val emitted = dao.observeReport("shenzhen").first()
        assertNotNull(emitted)
        assertTrue(emitted!!.hourly.isNotEmpty())
    }

    @Test
    fun clearCity_removesCurrentHourlyAndDailyRows() = runBlocking {
        dao.replaceReport(buildReport(hours = 3, days = 2, temp = 12.0))
        assertNotNull(dao.getReport("shenzhen"))

        dao.clearCity("shenzhen")

        assertNull(dao.getReport("shenzhen"))
    }

    private fun buildReport(hours: Int, days: Int, temp: Double): ReportWithDetails =
        ReportWithDetails(
            current = CurrentWeatherEntity(
                cityId = "shenzhen",
                tempC = temp,
                feelsLikeC = temp - 1,
                humidity = 50,
                windKmh = 5.0,
                weatherCode = 0,
                fetchedAt = 1_000L,
            ),
            hourly = (0 until hours).map { i ->
                HourlyWeatherEntity(
                    cityId = "shenzhen",
                    time = "2026-12-21T%02d:00".format(15 + i),
                    tempC = temp,
                    precipProb = 10,
                    weatherCode = 0,
                )
            },
            daily = (0 until days).map { i ->
                DailyWeatherEntity(
                    cityId = "shenzhen",
                    date = "2026-12-2${i + 1}",
                    weatherCode = 0,
                    maxC = temp,
                    minC = temp - 5,
                    precipProbMax = 0,
                    sunrise = "",
                    sunset = "",
                )
            },
        )
}
