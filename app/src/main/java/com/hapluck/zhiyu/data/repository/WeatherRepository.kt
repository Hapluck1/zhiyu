package com.hapluck.zhiyu.data.repository

import com.hapluck.zhiyu.domain.model.WeatherReport
import kotlinx.coroutines.flow.Flow

/**
 * 天气仓库：离线优先的核心约定——
 *  - [observeReport] 只读本地数据库（唯一真相源），界面永远只订阅它；
 *  - [refresh] 负责联网拉最新数据并写回数据库，成功后界面会通过 Flow 自动收到新数据；
 *  - 刷新失败时的处理交给调用方（ViewModel 显示「离线缓存」或错误页），这里只返回 Result。
 */
interface WeatherRepository {

    fun observeReport(cityId: String): Flow<WeatherReport?>

    suspend fun getReport(cityId: String): WeatherReport?

    suspend fun refresh(cityId: String): Result<Unit>
}
