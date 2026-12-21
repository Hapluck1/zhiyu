# 知雨 R8 混淆规则（release 构建）
#
# 大部分依赖自带 consumer 规则（Retrofit / OkHttp / Room / Hilt / WorkManager 的 AAR 里已包含），
# 唯一需要手写的是 Gson 反射用到的 DTO：字段通过 @SerializedName 标注，名字不依赖字段名，
# 但 R8 全模式会把「只在反射里用到」的字段和方法裁掉，所以整包保留。

# Open-Meteo 响应 DTO（Gson 反射读写）
-keep class com.hapluck.zhiyu.data.remote.dto.** { *; }

# WorkManager 用反射创建 Worker：保留构造函数（与官方 consumer 规则一致，显式写出来方便阅读）
-keepclassmembers class * extends androidx.work.ListenableWorker {
    public <init>(android.content.Context, androidx.work.WorkerParameters);
}
