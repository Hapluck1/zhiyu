package com.hapluck.zhiyu.ui.common

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment

/**
 * 三个页面的根布局都是深色天空渐变，所以状态栏 / 导航栏统一用浅色图标。
 *
 * 边到边（edge-to-edge）说明：
 *  - Android 15（API 35）起，targetSdk 35+ 的应用会被系统强制边到边，状态栏 / 导航栏变成透明；
 *  - 这里在 MainActivity 里显式调用 enableEdgeToEdge()，让低版本（Android 9 等）也走同一套逻辑，
 *    这样状态栏 / 导航栏的渐变背景在各版本表现一致，不用为 API 35 单独写分支；
 *  - 状态栏底色不再由每个页面单独设置，而是透明后直接露出根布局的渐变；
 *  - 根布局通过 fitSystemBars() 加内边距，让内容避开状态栏、导航栏和刘海。
 */
fun Fragment.applySkySystemBars() {
    val window = requireActivity().window
    WindowCompat.getInsetsController(window, window.decorView).apply {
        isAppearanceLightStatusBars = false
        isAppearanceLightNavigationBars = false
    }
}

/**
 * 给页面根布局加「状态栏 + 导航栏 + 刘海」内边距：
 *  - 根布局的 background 会画到 padding 区域，所以渐变仍然铺满整屏；
 *  - 子 View 被 padding 推开，文字 / 按钮不会压在状态栏或导航栏下面；
 *  - 记录原始 padding，被系统重复回调（如旋转屏幕、分屏）时数值不会越加越大。
 */
fun View.fitSystemBars() {
    val baseLeft = paddingLeft
    val baseTop = paddingTop
    val baseRight = paddingRight
    val baseBottom = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { view, windowInsets ->
        val bars = windowInsets.getInsets(
            WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
        )
        view.updatePadding(
            left = baseLeft + bars.left,
            top = baseTop + bars.top,
            right = baseRight + bars.right,
            bottom = baseBottom + bars.bottom,
        )
        windowInsets
    }
    ViewCompat.requestApplyInsets(this)
}
