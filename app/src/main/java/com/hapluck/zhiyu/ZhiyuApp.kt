package com.hapluck.zhiyu

import android.app.Application
import com.hapluck.zhiyu.work.NotificationHelper
import com.hapluck.zhiyu.work.WorkScheduler
import dagger.hilt.android.HiltAndroidApp

/**
 * 应用入口。
 *
 * @HiltAndroidApp 会生成 Hilt 的容器（SingletonComponent）：
 * 所有 @Module 里 provide 的对象、@Singleton 的东西都挂在这里，整个进程只有一份。
 */
@HiltAndroidApp
class ZhiyuApp : Application() {

    override fun onCreate() {
        super.onCreate()
        // 通知渠道建好（建一次即可，重复调用无副作用）
        NotificationHelper.ensureChannel(this)
        // 登记后台周期任务：每小时最多检查一次降雨 / 降温提醒（KEEP：已登记就不重复）
        WorkScheduler.schedulePeriodic(this)
    }
}
