package com.hapluck.zhiyu

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.hapluck.zhiyu.databinding.ActivityMainBinding
import com.hapluck.zhiyu.work.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint

/**
 * 单 Activity + 多 Fragment：整个 App 只有这一个 Activity，
 * 三个页面（首页 / 城市管理 / 详情）都是 Fragment，由 Navigation 负责切换。
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            // 用户拒绝也不影响 App 使用，只是收不到后台提醒通知
            if (!granted) {
                android.widget.Toast.makeText(this, getString(R.string.notification_permission_denied), android.widget.Toast.LENGTH_SHORT).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 边到边：状态栏 / 导航栏透明、浅色图标，渐变背景铺到屏幕边缘。
        // 用 SystemBarStyle.dark（浅色图标）而不是默认的 auto：本 App 背景永远是深色天空，不跟随系统深浅色。
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        askNotificationPermissionIfNeeded()
    }

    /**
     * Android 13（API 33）起发通知需要运行时权限；低版本（比如蓝叠的 Android 9）不需要。
     */
    private fun askNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.canPostNotifications(this)
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
}
