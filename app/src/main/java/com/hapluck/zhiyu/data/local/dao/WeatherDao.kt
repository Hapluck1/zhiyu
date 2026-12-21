package com.hapluck.zhiyu.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.hapluck.zhiyu.data.local.entity.CurrentWeatherEntity
import com.hapluck.zhiyu.data.local.entity.DailyWeatherEntity
import com.hapluck.zhiyu.data.local.entity.HourlyWeatherEntity
import com.hapluck.zhiyu.data.local.entity.ReportWithDetails
import kotlinx.coroutines.flow.Flow

/**
 * 天气缓存表的读写入口。
 *
 * 注意两个方法上的 @Transaction：
 * 刷新一次要「删旧逐时 + 删旧 7 天 + 写当前 + 写逐时 + 写 7 天」多步操作，
 * 拆开执行的话，中途失败会留下「当前天气是新的、逐时还是旧的」这种半截数据。
 */
@Dao
interface WeatherDao {

    @Transaction
    @Query("SELECT * FROM current_weather WHERE cityId = :cityId")
    fun observeReport(cityId: String): Flow<ReportWithDetails?>

    @Transaction
    @Query("SELECT * FROM current_weather WHERE cityId = :cityId")
    suspend fun getReport(cityId: String): ReportWithDetails?

    @Upsert
    suspend fun upsertCurrent(current: CurrentWeatherEntity)

    @Insert
    suspend fun insertHourly(items: List<HourlyWeatherEntity>)

    @Insert
    suspend fun insertDaily(items: List<DailyWeatherEntity>)

    @Query("DELETE FROM hourly_weather WHERE cityId = :cityId")
    suspend fun deleteHourly(cityId: String)

    @Query("DELETE FROM daily_weather WHERE cityId = :cityId")
    suspend fun deleteDaily(cityId: String)

    @Query("DELETE FROM current_weather WHERE cityId = :cityId")
    suspend fun deleteCurrent(cityId: String)

    /** 整包替换某个城市的天气缓存（刷新成功时调用） */
    @Transaction
    suspend fun replaceReport(report: ReportWithDetails) {
        val cityId = report.current.cityId
        deleteHourly(cityId)
        deleteDaily(cityId)
        upsertCurrent(report.current)
        insertHourly(report.hourly)
        insertDaily(report.daily)
    }

    /** 删除城市时把它的天气缓存一起清掉，避免孤儿数据 */
    @Transaction
    suspend fun clearCity(cityId: String) {
        deleteHourly(cityId)
        deleteDaily(cityId)
        deleteCurrent(cityId)
    }
}
