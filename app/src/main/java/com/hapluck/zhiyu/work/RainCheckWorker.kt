package com.hapluck.zhiyu.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.hapluck.zhiyu.data.repository.CityRepository
import com.hapluck.zhiyu.data.repository.WeatherRepository
import com.hapluck.zhiyu.domain.AlertEvaluator
import com.hapluck.zhiyu.domain.WeatherAlert
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

/**
 * 后台检查任务：拉当前城市最新天气 → 写入数据库 → 用 AlertEvaluator 计算是否要提醒 → 发通知。
 *
 * 为什么不用 @HiltWorker？那需要额外的 hilt-work 注解处理；
 * 这里用 @EntryPoint：Worker 自己不是 Hilt 管的对象，但可以「借」容器里的仓库来用。
 */
class RainCheckWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            WorkerEntryPoint::class.java,
        )
        val cityRepository = entryPoint.cityRepository()
        val weatherRepository = entryPoint.weatherRepository()

        cityRepository.ensureSeeded()
        val cityId = cityRepository.getCurrentCityId()

        val refresh = weatherRepository.refresh(cityId)
        if (refresh.isFailure) {
            // 没网 / 接口挂了：告诉 WorkManager 稍后重试（系统按指数退避安排）
            return Result.retry()
        }

        val report = weatherRepository.getReport(cityId) ?: return Result.success()
        val alerts = AlertEvaluator.evaluate(report)
        if (alerts.isNotEmpty()) {
            NotificationHelper.showAlert(applicationContext, combine(alerts))
        }
        return Result.success()
    }

    private fun combine(alerts: List<WeatherAlert>): WeatherAlert = WeatherAlert(
        title = alerts.first().title,
        message = alerts.joinToString("\n") { it.message },
    )

    companion object {
        const val UNIQUE_PERIODIC_NAME = "rain_check_periodic"
        const val UNIQUE_ONE_TIME_NAME = "rain_check_now"
    }
}

/**
 * Hilt 入口点：让「不是 Hilt 创建的对象」（这里是 Worker）也能从容器里拿到依赖。
 */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface WorkerEntryPoint {
    fun cityRepository(): CityRepository
    fun weatherRepository(): WeatherRepository
}
