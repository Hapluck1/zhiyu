package com.hapluck.zhiyu.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hapluck.zhiyu.data.repository.CityRepository
import com.hapluck.zhiyu.data.repository.WeatherRepository
import com.hapluck.zhiyu.domain.model.City
import com.hapluck.zhiyu.domain.model.WeatherReport
import com.hapluck.zhiyu.ui.common.HomeUiState
import com.hapluck.zhiyu.ui.common.toContentUi
import com.hapluck.zhiyu.util.toUserMessage
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 首页的状态机：
 *
 *   DataStore(当前城市) ──┐
 *   Room(城市列表)      ──┼─► combine ─► HomeUiState ─► Fragment 渲染
 *   Room(天气缓存)      ──┤
 *   refreshing/error    ──┘
 *
 * 界面永远只读数据库；refresh() 只是去联网并把结果写回数据库。
 * 所以「断网时还能看到上次的数据」不是特判出来的，而是这个结构自然的结果。
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val weatherRepository: WeatherRepository,
    private val cityRepository: CityRepository,
) : ViewModel() {

    /** 当前城市 id：先给 null，DataStore 读出来后变成真实值 */
    private val cityIdFlow: StateFlow<String?> = cityRepository.observeCurrentCityId()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val citiesFlow: StateFlow<List<City>> = cityRepository.observeCities()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /**
     * 只观察数据库。城市切换时 flatMapLatest 会：
     *  1. 取消上一个城市还没发完的查询；
     *  2. 订阅新城市的查询。
     */
    private val reportFlow = cityIdFlow
        .filterNotNull()
        .flatMapLatest { cityId -> weatherRepository.observeReport(cityId) }

    private val refreshing = MutableStateFlow(false)
    private val refreshError = MutableStateFlow<String?>(null)

    val uiState: StateFlow<HomeUiState> = combine(
        cityIdFlow,
        citiesFlow,
        reportFlow,
        refreshing,
        refreshError,
    ) { cityId, cities, report, isRefreshing, error ->
        when {
            // 有缓存：正常展示；如果这次刷新失败就标成「离线缓存」
            report != null -> HomeUiState.Content(
                report.toContentUi(
                    cityName = cities.firstOrNull { it.id == cityId }?.name ?: report.cityId,
                    offline = error != null,
                    refreshing = isRefreshing,
                )
            )
            // 没有缓存且刷新失败：只能给错误页
            error != null -> HomeUiState.Error(error)
            // 没缓存、还在加载（或等待 DataStore 发出城市 id）
            else -> HomeUiState.Loading
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState.Loading)

    init {
        viewModelScope.launch {
            cityRepository.ensureSeeded()
            // 首次进入 + 每次切换城市，都会自动刷新一次。
            // collectLatest：快速连续切城市时，只保留最后一次刷新。
            cityIdFlow.filterNotNull().collectLatest { cityId -> refreshFor(cityId) }
        }
    }

    /** 下拉刷新 / 错误页「重试」按钮都调它 */
    fun refresh() {
        viewModelScope.launch {
            val cityId = cityIdFlow.filterNotNull().first()
            refreshFor(cityId)
        }
    }

    private suspend fun refreshFor(cityId: String) {
        refreshing.value = true
        refreshError.value = null
        try {
            weatherRepository.refresh(cityId).onFailure { e ->
                refreshError.value = e.toUserMessage()
            }
        } finally {
            // 即这个协程被 collectLatest 取消（切城市了），也要把转圈状态复位
            refreshing.value = false
        }
    }
}
