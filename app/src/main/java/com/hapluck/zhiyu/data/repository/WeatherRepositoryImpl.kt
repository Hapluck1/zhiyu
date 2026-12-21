package com.hapluck.zhiyu.data.repository

import com.hapluck.zhiyu.data.local.dao.CityDao
import com.hapluck.zhiyu.data.local.dao.WeatherDao
import com.hapluck.zhiyu.data.local.toDomain
import com.hapluck.zhiyu.data.local.toEntities
import com.hapluck.zhiyu.data.remote.OpenMeteoApi
import com.hapluck.zhiyu.data.remote.dto.toDomain
import com.hapluck.zhiyu.di.IoDispatcher
import com.hapluck.zhiyu.domain.model.WeatherReport
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WeatherRepositoryImpl @Inject constructor(
    private val api: OpenMeteoApi,
    private val weatherDao: WeatherDao,
    private val cityDao: CityDao,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : WeatherRepository {

    override fun observeReport(cityId: String): Flow<WeatherReport?> =
        weatherDao.observeReport(cityId).map { it?.toDomain() }

    override suspend fun getReport(cityId: String): WeatherReport? =
        weatherDao.getReport(cityId)?.toDomain()

    override suspend fun refresh(cityId: String): Result<Unit> = withContext(ioDispatcher) {
        try {
            val city = cityDao.getById(cityId)
                ?: error("城市不存在：$cityId")
            val response = api.getForecast(city.latitude, city.longitude)
            val report = response.toDomain(cityId, System.currentTimeMillis())
                ?: error("天气数据不完整，请稍后重试")
            weatherDao.replaceReport(report.toEntities())
            Result.success(Unit)
        } catch (e: CancellationException) {
            // 协程被取消（比如切换城市时 flatMapLatest 取消了旧请求）不是「失败」，
            // 必须原样抛出，否则结构化并发会被破坏。
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
