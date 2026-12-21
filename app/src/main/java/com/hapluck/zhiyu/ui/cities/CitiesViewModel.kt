package com.hapluck.zhiyu.ui.cities

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hapluck.zhiyu.data.repository.CityRepository
import com.hapluck.zhiyu.domain.model.City
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class CityUi(
    val id: String,
    val name: String,
    val province: String,
    val isCurrent: Boolean,
)

@HiltViewModel
class CitiesViewModel @Inject constructor(
    private val cityRepository: CityRepository,
) : ViewModel() {

    /** 城市列表 + 当前选中城市 合并成一条流 */
    val cities: StateFlow<List<CityUi>> = combine(
        cityRepository.observeCities(),
        cityRepository.observeCurrentCityId(),
    ) { cities, currentId ->
        cities.map { CityUi(it.id, it.name, it.province, it.id == currentId) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** 一次性的提示消息（添加到重复城市、至少留一个城市等），用 SharedFlow 不占状态 */
    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch { cityRepository.ensureSeeded() }
    }

    fun selectCity(cityId: String) {
        viewModelScope.launch {
            // 选完城市后页面马上就 popBackStack 了，ViewModel 会随之被清理、viewModelScope 被取消；
            // 用 NonCancellable 保证 DataStore 的写入一定落盘，否则切换城市会「偶尔不生效」
            withContext(NonCancellable) {
                cityRepository.setCurrentCity(cityId)
            }
        }
    }

    fun addCity(city: City) {
        viewModelScope.launch {
            cityRepository.addCity(city)
            _messages.emit("已添加：${city.name}")
        }
    }

    fun removeCity(cityId: String) {
        viewModelScope.launch {
            val current = cities.value
            if (current.size <= 1) {
                _messages.emit("至少保留一个城市")
                return@launch
            }
            val removing = current.firstOrNull { it.id == cityId } ?: return@launch
            // 删的是当前城市：先把「当前」切到别的城市，再删
            if (removing.isCurrent) {
                val next = current.first { it.id != cityId }
                cityRepository.setCurrentCity(next.id)
            }
            cityRepository.removeCity(cityId)
            _messages.emit("已删除：${removing.name}")
        }
    }

    suspend fun citiesNotAdded(): List<City> = cityRepository.citiesNotAdded()
}
