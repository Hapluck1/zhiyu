package com.hapluck.zhiyu.work

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.hapluck.zhiyu.MainActivity
import com.hapluck.zhiyu.R
import com.hapluck.zhiyu.domain.WeatherAlert

/**
 * 通知相关：渠道创建、权限判断、发出通知。
 * Android 8.0+ 发通知必须先建渠道；Android 13+ 还需要 POST_NOTIFICATIONS 运行时权限。
 */
object NotificationHelper {

    const val CHANNEL_ID = "weather_alert"
    private const val CHANNEL_NAME = "天气提醒"
    private const val NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_HIGH,
                ).apply {
                    description = "降雨与降温提醒"
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun canPostNotifications(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }

    /**
     * @return true 表示通知已发出；false 表示没有通知权限
     */
    @SuppressLint("MissingPermission")
    fun showAlert(context: Context, alert: WeatherAlert): Boolean {
        if (!canPostNotifications(context)) return false
        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(alert.title)
            .setContentText(alert.message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(alert.message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        // 固定 NOTIFICATION_ID：后来的提醒会覆盖旧的，通知栏里永远只留最新一条
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        return true
    }

    fun showTestNotification(context: Context): Boolean = showAlert(
        context,
        WeatherAlert(
            title = "知雨提醒 · 测试",
            message = "通知渠道工作正常：以后 18:00 降雨概率超过 60% 时，我会这样提醒你。",
        ),
    )
}
