package com.hapluck.zhiyu.domain

import com.hapluck.zhiyu.domain.model.WeatherReport
import com.hapluck.zhiyu.util.Formatters
import kotlin.math.roundToInt

/** 一条出行建议：一个 emoji + 一句话，首页「出行建议」卡片直接渲染。 */
data class TravelTip(val emoji: String, val text: String)

/**
 * 出行建议（纯函数，不依赖 Android，方便单元测试）。三条规则都简单到能在面试里一句话说清：
 *  1. 降水：未来 12 小时里最大的降水概率 —— ≥60% 提醒带伞；30%~59% 建议带伞；<30% 放心出门
 *  2. 温差：今天最高温 - 最低温 —— ≥8℃ 提醒早晚添衣；5~7℃ 可备薄外套；<5℃ 穿平常衣服
 *  3. 风：当前风速 ≥ 25 km/h 才出一条提醒（风不大就不占地方）
 *
 * 和 AlertEvaluator 的区别：AlertEvaluator 决定「要不要发通知」（阈值高、宁缺毋滥），
 * TravelTips 决定「首页给一句什么建议」（每天都给、语气更软）。
 */
object TravelTips {

    const val RAIN_ALERT_PROB = 60
    const val RAIN_TIP_PROB = 30
    const val LOOKAHEAD_HOURS = 12
    const val TEMP_SWING_C = 8.0
    const val TEMP_MILD_SWING_C = 5.0
    const val WIND_TIP_KMH = 25.0

    fun evaluate(report: WeatherReport): List<TravelTip> {
        val tips = mutableListOf<TravelTip>()
        rainTip(report)?.let(tips::add)
        tempSwingTip(report)?.let(tips::add)
        windTip(report)?.let(tips::add)
        return tips
    }

    private fun rainTip(report: WeatherReport): TravelTip? {
        // hourly 已经是从当前小时起的未来 24 小时，取前 12 条的最大值就是「未来 12 小时最大降水概率」
        val prob = report.hourly.take(LOOKAHEAD_HOURS).maxOfOrNull { it.precipProb } ?: return null
        return when {
            prob >= RAIN_ALERT_PROB -> TravelTip("☔", "未来 12 小时降雨概率最高 $prob%，出门记得带伞。")
            prob >= RAIN_TIP_PROB -> TravelTip("🌦️", "未来 12 小时降雨概率最高 $prob%，带把伞更稳妥。")
            else -> TravelTip("🌤️", "未来 12 小时降雨概率最高 $prob%，基本不用担心下雨。")
        }
    }

    private fun tempSwingTip(report: WeatherReport): TravelTip? {
        val today = report.daily.firstOrNull() ?: return null
        val swing = today.maxC - today.minC
        val swingText = "${swing.roundToInt()}℃"
        return when {
            swing >= TEMP_SWING_C -> TravelTip("🧥", "今天温差 $swingText，早晚和中午差得多，穿脱方便一点。")
            swing >= TEMP_MILD_SWING_C -> TravelTip("👕", "今天温差 $swingText，早晚可以备一件薄外套。")
            else -> TravelTip("😌", "今天温差 $swingText，气温平稳，穿平常衣服就行。")
        }
    }

    private fun windTip(report: WeatherReport): TravelTip? {
        val windKmh = report.current.windKmh
        if (windKmh < WIND_TIP_KMH) return null
        return TravelTip("💨", "当前风速 ${Formatters.windValue(windKmh)}，骑行注意安全。")
    }
}
