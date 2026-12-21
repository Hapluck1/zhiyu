package com.hapluck.zhiyu.domain

import com.hapluck.zhiyu.domain.model.WeatherReport
import com.hapluck.zhiyu.util.Formatters

/** 一条提醒：标题 + 正文。首页横幅和系统通知都用它。 */
data class WeatherAlert(val title: String, val message: String)

/**
 * 提醒规则（纯函数，不依赖 Android，方便单元测试）：
 *  1. 降雨：未来 12 小时内，任意 1 小时的降水概率 >= 60%
 *  2. 降温：明天最高温比今天低 >= 5℃
 *
 * 数值是拍脑袋定的经验值，面试时能说清「为什么选 60%」比数值本身重要：
 * 低于 60% 的降水概率对「带不带伞」这个决策没有指导意义，天天提醒反而会被忽略。
 */
object AlertEvaluator {

    const val RAIN_PROB_THRESHOLD = 60
    const val TEMP_DROP_THRESHOLD_C = 5.0
    const val RAIN_LOOKAHEAD_HOURS = 12

    fun evaluate(report: WeatherReport): List<WeatherAlert> {
        val alerts = mutableListOf<WeatherAlert>()
        evaluateRain(report)?.let(alerts::add)
        evaluateTempDrop(report)?.let(alerts::add)
        return alerts
    }

    private fun evaluateRain(report: WeatherReport): WeatherAlert? {
        // hourly 已经是从当前小时开始的未来 24 小时，所以取前 12 条就是「未来 12 小时」
        val window = report.hourly.take(RAIN_LOOKAHEAD_HOURS)
        val hitIndex = window.indexOfFirst { it.precipProb >= RAIN_PROB_THRESHOLD }
        if (hitIndex < 0) return null
        val hit = window[hitIndex]
        val whenText = if (hitIndex == 0) "当前时段" else "预计 ${Formatters.clock(hit.time)} 前后"
        return WeatherAlert(
            title = "知雨提醒 · 降雨",
            message = "${whenText}降雨概率升至 ${hit.precipProb}%，出门记得带伞。",
        )
    }

    private fun evaluateTempDrop(report: WeatherReport): WeatherAlert? {
        if (report.daily.size < 2) return null
        val drop = report.daily[0].maxC - report.daily[1].maxC
        if (drop < TEMP_DROP_THRESHOLD_C) return null
        return WeatherAlert(
            title = "知雨提醒 · 降温",
            message = "明天最高温比今天低 ${Math.round(drop)}℃，记得添件外套。",
        )
    }
}
