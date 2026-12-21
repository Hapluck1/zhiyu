package com.hapluck.zhiyu.ui.common

import com.hapluck.zhiyu.domain.TravelTip
import com.hapluck.zhiyu.domain.WeatherAlert

/**
 * 展示层模型：ViewModel 把领域模型 + 各种格式化都算好，
 * Fragment / Adapter 只负责「把字符串塞进 TextView」，不做任何业务计算。
 */
data class HourlyUi(
    val timeLabel: String,   // "现在" / "16时"
    val emoji: String,       // "☀️"
    val condition: String,   // "晴"
    val tempLabel: String,   // "15°"
    val probLabel: String,   // "60%"
    val isNow: Boolean = false, // 第一条（当前小时）在列表里高亮
    val probWeight: Int = 0, // 0..100：详情页逐小时行的降水概率条宽度权重
)

data class DailyUi(
    val dayLabel: String,    // "今天" / "明天" / "周三"
    val emoji: String,
    val condition: String,
    val probLabel: String,   // "降水 60%"
    val minLabel: String,    // "12°"（当天最低温）
    val maxLabel: String,    // "19°"（当天最高温）
    // 温度区间条：在整周最低~最高温的跨度里，当天区间占哪一段（三段之和 = 100）
    val barStart: Int,
    val barLen: Int,
    val barEnd: Int,
)

/** 首页与详情页共用的展示数据（详情页只是把同一份数据展示得更全） */
data class WeatherContentUi(
    val cityName: String,
    val tempLabel: String,
    val condition: String,
    val emoji: String,           // 当前天气的大 emoji（首页头部 / 详情概览卡）
    val feelsLikeLabel: String,
    val humidityLabel: String,
    val windLabel: String,
    val feelsLikeValue: String,  // 三列速览的数值："13°"
    val humidityValue: String,   // "51%"
    val windValue: String,       // "6.6 km/h"
    val rangeLabel: String,
    val updatedLabel: String,
    val offline: Boolean,
    val refreshing: Boolean,
    val skyTheme: SkyTheme,      // 整屏渐变背景用哪个主题（按当前天气 + 昼夜算出来）
    val alerts: List<WeatherAlert>,
    val tips: List<TravelTip>,   // 出行建议：2~3 条，首页「出行建议」卡片用
    val hourly: List<HourlyUi>,
    val daily: List<DailyUi>,
    val sunriseLabel: String,
    val sunsetLabel: String,
)

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Content(val ui: WeatherContentUi) : HomeUiState
    data class Error(val message: String) : HomeUiState
}

sealed interface DetailUiState {
    data object Loading : DetailUiState
    data class Content(val ui: WeatherContentUi) : DetailUiState
}
