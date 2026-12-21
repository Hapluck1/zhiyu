package com.hapluck.zhiyu.ui.common

import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.fragment.app.Fragment
import com.hapluck.zhiyu.R

/**
 * 页面根布局是深色天空渐变，所以状态栏 / 导航栏统一用浅色图标；
 * 状态栏底色取当前渐变顶部的颜色，看起来就像渐变延伸进了状态栏。
 */
@Suppress("DEPRECATION")
fun Fragment.applySkySystemBars(@ColorRes statusBarColor: Int) {
    val window = requireActivity().window
    window.statusBarColor = ContextCompat.getColor(requireContext(), statusBarColor)
    window.navigationBarColor = ContextCompat.getColor(requireContext(), R.color.nav_bar)
    WindowCompat.getInsetsController(window, window.decorView).apply {
        isAppearanceLightStatusBars = false
        isAppearanceLightNavigationBars = false
    }
}
