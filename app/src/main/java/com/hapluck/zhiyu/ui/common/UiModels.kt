package com.hapluck.zhiyu.ui.common

import com.hapluck.zhiyu.domain.WeatherAlert

/**
 * 展示层模型：ViewModel 把领域模型 + 各种格式化都算好，
 * Fragment / Adapter 只负责「把字符串塞进 TextView」，不做任何业务计算。
 */
data class HourlyUi(
    val timeLabel: String,   // "15时"
    val emoji: String,       // "☀️"
    val condition: String,   // "晴"
    val tempLabel: String,   // "15°"
    val probLabel: String,   // "60%"
)

data class DailyUi(
    val dayLabel: String,    // "今天" / "明天" / "周三"
    val emoji: String,
    val condition: String,
    val rangeLabel: String,  // "19° / 12°"
    val probLabel: String,   // "降水 60%"
)

/** 首页与详情页共用的展示数据（详情页只是把同一份数据展示得更全） */
data class WeatherContentUi(
    val cityName: String,
    val tempLabel: String,
    val condition: String,
    val feelsLikeLabel: String,
    val humidityLabel: String,
    val windLabel: String,
    val rangeLabel: String,
    val updatedLabel: String,
    val offline: Boolean,
    val refreshing: Boolean,
    val alerts: List<WeatherAlert>,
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
