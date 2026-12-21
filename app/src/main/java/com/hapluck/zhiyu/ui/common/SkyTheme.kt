package com.hapluck.zhiyu.ui.common

import androidx.annotation.DrawableRes
import com.hapluck.zhiyu.R

/**
 * 天空主题：首页 / 详情页的整屏渐变背景随「当前天气 + 白天/夜晚」切换。
 * 枚举本身不依赖 Android 资源，具体画哪个 drawable 由下面的扩展函数决定（只在 Fragment 里调用）。
 */
enum class SkyTheme {
    CLEAR_DAY,       // 晴（白天）
    CLEAR_NIGHT,     // 晴（夜间）
    CLOUDY_DAY,      // 多云 / 阴（白天）
    CLOUDY_NIGHT,    // 多云 / 阴（夜间）
    RAIN,            // 雨 / 雷雨 / 毛毛雨
    SNOW,            // 雪 / 雨夹雪
    FOG,             // 雾 / 霾
}

@DrawableRes
fun SkyTheme.backgroundRes(): Int = when (this) {
    SkyTheme.CLEAR_DAY -> R.drawable.bg_sky_clear_day
    SkyTheme.CLEAR_NIGHT -> R.drawable.bg_sky_clear_night
    SkyTheme.CLOUDY_DAY -> R.drawable.bg_sky_cloudy_day
    SkyTheme.CLOUDY_NIGHT -> R.drawable.bg_sky_cloudy_night
    SkyTheme.RAIN -> R.drawable.bg_sky_rain
    SkyTheme.SNOW -> R.drawable.bg_sky_snow
    SkyTheme.FOG -> R.drawable.bg_sky_fog
}
