package com.hapluck.zhiyu.data.repository

import com.hapluck.zhiyu.domain.model.City
import kotlinx.coroutines.flow.Flow

/**
 * 城市仓库：管理「用户添加了哪些城市」和「当前选中的是哪个城市」。
 * 城市列表存在 Room，当前选中存在 DataStore，对上层都表现为 Flow。
 */
interface CityRepository {

    fun observeCities(): Flow<List<City>>

    fun observeCurrentCityId(): Flow<String>

    suspend fun getCurrentCityId(): String

    suspend fun setCurrentCity(cityId: String)

    suspend fun addCity(city: City)

    suspend fun removeCity(cityId: String)

    /** 内置 20 个城市里还没被添加的那些（给「添加城市」弹窗用） */
    suspend fun citiesNotAdded(): List<City>

    /** 首次启动时把默认城市（深圳）放进数据库；幂等，调用多次也只插一次 */
    suspend fun ensureSeeded()
}
