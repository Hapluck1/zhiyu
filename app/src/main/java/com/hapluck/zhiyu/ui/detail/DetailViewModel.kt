package com.hapluck.zhiyu.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hapluck.zhiyu.data.repository.CityRepository
import com.hapluck.zhiyu.data.repository.WeatherRepository
import com.hapluck.zhiyu.ui.common.DetailUiState
import com.hapluck.zhiyu.ui.common.toContentUi
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 详情页与首页看的是同一份数据库缓存，只是展示得更全
 * （全部 7 天、24 小时逐条、日出日落、后台提醒入口）。
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class DetailViewModel @Inject constructor(
    private val weatherRepository: WeatherRepository,
    private val cityRepository: CityRepository,
) : ViewModel() {

    private val cityIdFlow = cityRepository.observeCurrentCityId()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val citiesFlow = cityRepository.observeCities()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val reportFlow = cityIdFlow
        .filterNotNull()
        .flatMapLatest { cityId -> weatherRepository.observeReport(cityId) }

    val uiState: StateFlow<DetailUiState> = combine(cityIdFlow, citiesFlow, reportFlow) { cityId, cities, report ->
        if (report == null) {
            DetailUiState.Loading
        } else {
            DetailUiState.Content(
                report.toContentUi(
                    cityName = cities.firstOrNull { it.id == cityId }?.name ?: report.cityId,
                    offline = false,
                    refreshing = false,
                )
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState.Loading)

    init {
        // 正常从首页进来时缓存已经有了；如果缓存为空（极少见），顺手补一次刷新
        viewModelScope.launch {
            val cityId = cityRepository.getCurrentCityId()
            if (weatherRepository.getReport(cityId) == null) {
                weatherRepository.refresh(cityId)
            }
        }
    }
}
