package com.hapluck.zhiyu.ui.home

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.hapluck.zhiyu.TestData
import com.hapluck.zhiyu.data.repository.CityRepository
import com.hapluck.zhiyu.data.repository.WeatherRepository
import com.hapluck.zhiyu.domain.model.City
import com.hapluck.zhiyu.domain.model.WeatherReport
import com.hapluck.zhiyu.ui.common.HomeUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

/**
 * ViewModel 测试：用假的仓库把「成功 / 失败 / 有缓存 / 切城市」四种路径走一遍。
 * Turbine 的 test {} 负责收集 StateFlow，我们断言依次收到的状态。
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `shows content after first refresh succeeds`() = runTest {
        val weather = FakeWeatherRepository().apply {
            report = TestData.report()
            refreshResult = Result.success(Unit)
        }
        val viewModel = HomeViewModel(weather, FakeCityRepository())

        viewModel.uiState.test {
            val content = awaitMatching { it is HomeUiState.Content && !it.ui.offline }
            content as HomeUiState.Content
            assertEquals("深圳", content.ui.cityName)
            assertEquals("15°", content.ui.tempLabel)
            assertEquals("晴", content.ui.condition)
            assertEquals(24, content.ui.hourly.size)
            assertEquals(7, content.ui.daily.size)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `shows error when refresh fails and there is no cache`() = runTest {
        val weather = FakeWeatherRepository().apply {
            refreshResult = Result.failure(IOException("boom"))
        }
        val viewModel = HomeViewModel(weather, FakeCityRepository())

        viewModel.uiState.test {
            val error = awaitMatching { it is HomeUiState.Error } as HomeUiState.Error
            assertEquals("网络异常，请检查网络后重试", error.message)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `keeps cached content and marks it offline when a later refresh fails`() = runTest {
        val weather = FakeWeatherRepository().apply {
            report = TestData.report()
            refreshResult = Result.success(Unit)
        }
        val viewModel = HomeViewModel(weather, FakeCityRepository())

        viewModel.uiState.test {
            val fresh = awaitMatching { it is HomeUiState.Content && !it.ui.offline } as HomeUiState.Content
            assertFalse(fresh.ui.offline)

            weather.refreshResult = Result.failure(IOException("boom"))
            viewModel.refresh()

            val offline = awaitMatching { it is HomeUiState.Content && it.ui.offline } as HomeUiState.Content
            assertEquals("15°", offline.ui.tempLabel)
            assertTrue(offline.ui.offline)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun `switching the current city updates content and triggers another refresh`() = runTest {
        val weather = FakeWeatherRepository().apply {
            report = TestData.report()
            refreshResult = Result.success(Unit)
        }
        val cityRepository = FakeCityRepository().apply {
            cities.value = cities.value + City("beijing", "北京", "北京", 39.9042, 116.4074)
        }
        val viewModel = HomeViewModel(weather, cityRepository)

        viewModel.uiState.test {
            val shenzhen = awaitMatching {
                it is HomeUiState.Content && it.ui.cityName == "深圳"
            }
            assertEquals("深圳", (shenzhen as HomeUiState.Content).ui.cityName)

            cityRepository.currentCityId.value = "beijing"

            val beijing = awaitMatching {
                it is HomeUiState.Content && it.ui.cityName == "北京"
            }
            assertEquals("北京", (beijing as HomeUiState.Content).ui.cityName)
            assertEquals(2, weather.refreshCount)
            cancelAndIgnoreRemainingEvents()
        }
    }

    /** 跳过中间的 Loading / 中间态，一直收到满足条件的状态为止 */
    private suspend fun ReceiveTurbine<HomeUiState>.awaitMatching(
        predicate: (HomeUiState) -> Boolean,
    ): HomeUiState {
        while (true) {
            val item = awaitItem()
            if (predicate(item)) return item
        }
    }

    // ---------------------------------------------------------------- fakes

    private class FakeCityRepository : CityRepository {
        val cities = MutableStateFlow(listOf(City("shenzhen", "深圳", "广东", 22.5431, 114.0579)))
        val currentCityId = MutableStateFlow("shenzhen")

        override fun observeCities(): Flow<List<City>> = cities
        override fun observeCurrentCityId(): Flow<String> = currentCityId
        override suspend fun getCurrentCityId(): String = currentCityId.value
        override suspend fun setCurrentCity(cityId: String) {
            currentCityId.value = cityId
        }

        override suspend fun addCity(city: City) {
            cities.value = cities.value + city
        }

        override suspend fun removeCity(cityId: String) {
            cities.value = cities.value.filterNot { it.id == cityId }
        }

        override suspend fun citiesNotAdded(): List<City> = emptyList()
        override suspend fun ensureSeeded() = Unit
    }

    private class FakeWeatherRepository : WeatherRepository {
        var report: WeatherReport? = null
        var refreshResult: Result<Unit> = Result.success(Unit)
        var refreshCount: Int = 0
        private val reports = MutableStateFlow<WeatherReport?>(null)

        override fun observeReport(cityId: String): Flow<WeatherReport?> = reports
        override suspend fun getReport(cityId: String): WeatherReport? = reports.value

        override suspend fun refresh(cityId: String): Result<Unit> {
            refreshCount++
            val result = refreshResult
            result.onSuccess { reports.value = report }
            return result
        }
    }
}
