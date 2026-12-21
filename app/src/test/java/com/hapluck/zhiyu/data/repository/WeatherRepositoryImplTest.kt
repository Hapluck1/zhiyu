package com.hapluck.zhiyu.data.repository

import com.hapluck.zhiyu.data.local.dao.CityDao
import com.hapluck.zhiyu.data.local.dao.WeatherDao
import com.hapluck.zhiyu.data.local.entity.CityEntity
import com.hapluck.zhiyu.data.local.entity.CurrentWeatherEntity
import com.hapluck.zhiyu.data.local.entity.DailyWeatherEntity
import com.hapluck.zhiyu.data.local.entity.HourlyWeatherEntity
import com.hapluck.zhiyu.data.local.entity.ReportWithDetails
import com.hapluck.zhiyu.data.local.toEntity
import com.hapluck.zhiyu.data.remote.OpenMeteoApi
import com.hapluck.zhiyu.domain.BuiltinCities
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * 仓库测试：用 MockWebServer 假装 Open-Meteo，用内存假 DAO 代替 Room。
 * 不碰 Android、不碰真网络，几毫秒跑完一次「刷新」。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class WeatherRepositoryImplTest {

    private lateinit var server: MockWebServer
    private lateinit var repository: WeatherRepositoryImpl
    private lateinit var weatherDao: FakeWeatherDao

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()

        val api = Retrofit.Builder()
            .baseUrl(server.url("/"))
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(OpenMeteoApi::class.java)

        val cityDao = FakeCityDao().apply {
            runBlocking { insert(BuiltinCities.default().toEntity(0L)) }
        }
        weatherDao = FakeWeatherDao()
        repository = WeatherRepositoryImpl(
            api = api,
            weatherDao = weatherDao,
            cityDao = cityDao,
            ioDispatcher = UnconfinedTestDispatcher(),
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `refresh fetches forecast and writes it into local cache`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody(SAMPLE_JSON))

        val result = repository.refresh("shenzhen")

        assertTrue(result.isSuccess)
        val report = repository.getReport("shenzhen")
        assertNotNull(report)
        assertEquals(15.1, report!!.current.tempC, 0.0001)
        assertEquals(2, report.hourly.size)

        // 请求地址里应该带上深圳的经纬度
        val request = server.takeRequest()
        val path = request.path.orEmpty()
        assertTrue(path.contains("latitude=22.5431"))
        assertTrue(path.contains("longitude=114.0579"))
    }

    @Test
    fun `http 500 returns failure and keeps the previous cache untouched`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody(SAMPLE_JSON))
        assertTrue(repository.refresh("shenzhen").isSuccess)

        server.enqueue(MockResponse().setResponseCode(500))
        val result = repository.refresh("shenzhen")

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is HttpException)
        // 旧缓存还在
        assertEquals(15.1, repository.getReport("shenzhen")!!.current.tempC, 0.0001)
    }

    @Test
    fun `refresh for an unknown city fails without touching the network`() = runTest {
        val result = repository.refresh("unknown-city")

        assertTrue(result.isFailure)
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `observeReport emits null for empty cache then the report after refresh`() = runTest {
        server.enqueue(MockResponse().setResponseCode(200).setBody(SAMPLE_JSON))

        assertNull(repository.observeReport("shenzhen").first())

        repository.refresh("shenzhen")

        val emitted = repository.observeReport("shenzhen").first()
        assertNotNull(emitted)
        assertEquals("shenzhen", emitted!!.cityId)
    }

    // ---------------------------------------------------------------- fakes

    private class FakeCityDao : CityDao {
        private val cities = linkedMapOf<String, CityEntity>()
        override fun observeAll(): Flow<List<CityEntity>> = MutableStateFlow(cities.values.toList())
        override suspend fun getAll(): List<CityEntity> = cities.values.toList()
        override suspend fun getById(id: String): CityEntity? = cities[id]
        override suspend fun insert(city: CityEntity) {
            if (!cities.containsKey(city.id)) cities[city.id] = city
        }

        override suspend fun deleteById(id: String) {
            cities.remove(id)
        }
    }

    private class FakeWeatherDao : WeatherDao {
        private val reports = mutableMapOf<String, ReportWithDetails>()
        private val flows = mutableMapOf<String, MutableStateFlow<ReportWithDetails?>>()

        private fun flowOf(cityId: String): MutableStateFlow<ReportWithDetails?> =
            flows.getOrPut(cityId) { MutableStateFlow(reports[cityId]) }

        override fun observeReport(cityId: String): Flow<ReportWithDetails?> = flowOf(cityId)

        override suspend fun getReport(cityId: String): ReportWithDetails? = reports[cityId]

        override suspend fun upsertCurrent(current: CurrentWeatherEntity) {
            val old = reports[current.cityId]
            reports[current.cityId] =
                ReportWithDetails(current, old?.hourly.orEmpty(), old?.daily.orEmpty())
        }

        override suspend fun insertHourly(items: List<HourlyWeatherEntity>) {
            items.groupBy { it.cityId }.forEach { (cityId, list) ->
                val old = reports[cityId] ?: return@forEach
                reports[cityId] = old.copy(hourly = old.hourly + list)
            }
        }

        override suspend fun insertDaily(items: List<DailyWeatherEntity>) {
            items.groupBy { it.cityId }.forEach { (cityId, list) ->
                val old = reports[cityId] ?: return@forEach
                reports[cityId] = old.copy(daily = old.daily + list)
            }
        }

        override suspend fun deleteHourly(cityId: String) {
            reports[cityId]?.let { reports[cityId] = it.copy(hourly = emptyList()) }
        }

        override suspend fun deleteDaily(cityId: String) {
            reports[cityId]?.let { reports[cityId] = it.copy(daily = emptyList()) }
        }

        override suspend fun deleteCurrent(cityId: String) {
            reports.remove(cityId)
        }

        // 覆盖接口里的默认实现：一次性替换并通知观察者
        override suspend fun replaceReport(report: ReportWithDetails) {
            val cityId = report.current.cityId
            reports[cityId] = report
            flowOf(cityId).value = report
        }

        override suspend fun clearCity(cityId: String) {
            reports.remove(cityId)
            flowOf(cityId).value = null
        }
    }

    companion object {
        private val SAMPLE_JSON = """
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
                "time": ["2026-12-21T15:00", "2026-12-21T16:00"],
                "temperature_2m": [15.1, 15.5],
                "precipitation_probability": [5, 20],
                "weather_code": [0, 1]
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
    }
}
