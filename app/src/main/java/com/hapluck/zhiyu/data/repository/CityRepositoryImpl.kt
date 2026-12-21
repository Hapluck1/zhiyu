package com.hapluck.zhiyu.data.repository

import com.hapluck.zhiyu.data.local.UserPreferences
import com.hapluck.zhiyu.data.local.dao.CityDao
import com.hapluck.zhiyu.data.local.dao.WeatherDao
import com.hapluck.zhiyu.data.local.toDomain
import com.hapluck.zhiyu.data.local.toEntity
import com.hapluck.zhiyu.domain.BuiltinCities
import com.hapluck.zhiyu.domain.model.City
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CityRepositoryImpl @Inject constructor(
    private val cityDao: CityDao,
    private val weatherDao: WeatherDao,
    private val userPreferences: UserPreferences,
) : CityRepository {

    override fun observeCities(): Flow<List<City>> =
        cityDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeCurrentCityId(): Flow<String> = userPreferences.currentCityId

    override suspend fun getCurrentCityId(): String = userPreferences.getCurrentCityId()

    override suspend fun setCurrentCity(cityId: String) = userPreferences.setCurrentCityId(cityId)

    override suspend fun addCity(city: City) {
        cityDao.insert(city.toEntity(addedAt = System.currentTimeMillis()))
    }

    override suspend fun removeCity(cityId: String) {
        cityDao.deleteById(cityId)
        // 城市删了，它的天气缓存也一起清掉
        weatherDao.clearCity(cityId)
    }

    override suspend fun citiesNotAdded(): List<City> {
        val addedIds = cityDao.getAll().map { it.id }.toSet()
        return BuiltinCities.ALL.filter { it.id !in addedIds }
    }

    override suspend fun ensureSeeded() {
        if (cityDao.getAll().isEmpty()) {
            cityDao.insert(BuiltinCities.default().toEntity(addedAt = 0L))
            userPreferences.setCurrentCityId(BuiltinCities.DEFAULT_CITY_ID)
        }
    }
}
