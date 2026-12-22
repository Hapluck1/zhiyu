# 知雨（Zhiyu）

出门前告诉你：几点会下雨、会不会降温、该不该带伞。一个离线优先的 Android 天气与出行提醒 App（`com.hapluck.zhiyu`，v1.1.0）。

| 首页（深圳）                      | 详情（底部）                               | 城市管理                            | 切换城市（广州）                              |
| --------------------------- | ------------------------------------ | ------------------------------- | ------------------------------------- |
| ![首页](screenshots/home.png) | ![详情](screenshots/detail_bottom.png) | ![城市管理](screenshots/cities.png) | ![广州](screenshots/home_guangzhou.png) |

> 截图来自蓝叠模拟器 Android 9（API 28）实机运行；另外 `screenshots/` 里还有 `detail_top.png`、`cities_add_dialog.png`。  
> 配套文档：[`docs/术语表.md`](docs/术语表.md)（看不懂的英文类名 / 控件名 / 那段调用链先查这里）、[`docs/阅读地图.md`](docs/阅读地图.md)（源码阅读路线与自测题）、[`docs/学习指南.md`](docs/学习指南.md)（五周学习计划）、[`docs/学习记录.md`](docs/学习记录.md)（每日记录模板）。

## 功能

- **首页**：整屏天空渐变背景（按「当前天气码 + 白天/夜间」切 7 种主题：晴昼 / 晴夜 / 阴昼 / 阴夜 / 雨 / 雪 / 雾；边到边适配，状态栏 / 导航栏透明，渐变一直铺到屏幕边缘），内容全部放在白色半透明玻璃卡片上：大天气图标 + 大温度 + 今日范围 + 日出日落胶囊、体感 / 湿度 / 风速三张小卡、未来 24 小时横滑卡（第一项「现在」高亮）、7 天预览（前 3 天，每天带一条温度区间条）、出行建议（由 `TravelTips` 按降水 / 温差 / 风算出 2~3 条）；满足提醒规则时出现暖色提醒横幅；支持下拉刷新。数据来自 [Open-Meteo](https://open-meteo.com/)（免费、无 API Key）。
- **城市管理**：固定晴夜渐变背景 + 玻璃卡片列表，从 20 个内置城市里添加 / 删除 / 切换当前城市，至少保留一个；每行带首字圆形头像、当前城市带「当前」徽标；删除当前城市会自动切到列表里的第一个其他城市。
- **详情**：与首页同一套天空背景 + 概览玻璃卡；全部 7 天（每天一条温度区间条）、24 小时逐条（「现在」高亮 + 降水概率条）、日出日落，以及两个验证入口——「立即检查降雨 / 降温提醒」（一次性 `RainCheckWorker`）与「发送测试通知」。
- **后台提醒**：`WorkManager` 每小时最多检查一次（需联网）：未来 12 小时内任意 1 小时降水概率 ≥ 60% → 降雨提醒；明天最高温比今天低 ≥ 5℃ → 降温提醒。命中则经通知渠道 `weather_alert` 发通知。
- **离线缓存**：界面只读 Room 缓存；断网时仍能看上次的数据，并在首页顶部显示「离线缓存」小标；没有任何缓存且刷新失败时显示错误页 + 重试。

## 技术栈

| 层       | 选型                                                                                                                                               | 为什么选它                                                                                                                                                             |
| ------- | ------------------------------------------------------------------------------------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 语言 / UI | Kotlin + XML（View 体系）+ ViewBinding + Material 3 组件 + 自定义天空渐变 / 玻璃卡片 drawable                                                                     | 不用 Compose；ViewBinding 编译期生成类型安全的 Binding，拿控件不写 `findViewById`；渐变、半透明卡片、温度条全用 XML shape / layer-list，不引图片资源                                                       |
| 页面      | 单 Activity（`MainActivity`）+ 3 个 Fragment，Navigation Component                                                                                    | 三个页面共用宿主，`nav_graph.xml` 声明跳转，返回栈交给 Navigation 管                                                                                                                  |
| 状态      | ViewModel + `StateFlow` + `sealed interface` UiState                                                                                             | 状态在 ViewModel 里 `combine` 算好，Fragment 只按状态渲染；配置变更不丢状态                                                                                                             |
| 异步      | 协程 + Flow：`stateIn` / `combine` / `flatMapLatest` / `collectLatest` / `repeatOnLifecycle`                                                        | 多个数据源拼成一个状态流，收集跟随生命周期自动启停                                                                                                                                         |
| 依赖注入    | Hilt 2.61（KSP）                                                                                                                                   | 编译期校验；网络、数据库、仓库统一挂在 `SingletonComponent`；Worker 用 `@EntryPoint` 取依赖                                                                                               |
| 网络      | Retrofit 2.11.0 + OkHttp 4.12.0 + Gson                                                                                                           | 声明式接口；Open-Meteo 免费无 key；Gson 随 Retrofit 自带，不额外引入编译器插件                                                                                                            |
| 本地存储    | Room 2.8.5（KSP）+ DataStore Preferences 1.3.0                                                                                                     | 城市与天气缓存有多表关系、事务和观察需求，用 Room；只有一个「当前城市 id」用 DataStore                                                                                                              |
| 后台      | WorkManager 2.12.0（`CoroutineWorker`）                                                                                                            | 系统持久化调度，支持联网约束、重试、唯一周期任务，设备重启/进程被杀后仍有效                                                                                                                            |
| 测试      | JUnit4 + kotlinx-coroutines-test + Turbine + MockWebServer + Room 内存库                                                                            | Flow 逐状态断言、仓库拦 HTTP、DAO 在真机内存库验证                                                                                                                                  |
| 构建 / 发布 | AGP 9.1.1（内置 Kotlin）+ Gradle 9.3.1 + KSP 2.3.16 + JDK 17，minSdk 26 / compileSdk 36 / targetSdk 36；release 开启 R8 压缩 + 混淆 + 资源裁剪；GitHub Actions CI | 版本集中在 `gradle/libs.versions.toml`；minSdk 26 可直接用 `java.time`；R8 规则见 `app/proguard-rules.pro`（release 暂用 debug 签名，方便本地安装验证）；CI 配置在 `.github/workflows/android.yml` |

## 架构

```mermaid
flowchart LR
    subgraph UI["界面层"]
        F["Fragment<br/>Home / Cities / Detail"]
        VM["ViewModel<br/>StateFlow&lt;UiState&gt;"]
    end
    subgraph DATA["数据层"]
        REPO["Repository<br/>WeatherRepository · CityRepository"]
        ROOM[("Room / SQLite<br/>zhiyu.db")]
        DS[("DataStore<br/>当前城市 id")]
    end
    subgraph NET["网络"]
        API["Retrofit + OkHttp + Gson"]
        OM["Open-Meteo API"]
    end
    subgraph BG["后台"]
        WM["WorkManager<br/>每小时周期任务"]
        WK["RainCheckWorker"]
        NH["NotificationHelper"]
    end

    F -- "收集 uiState / 用户操作" --> VM
    VM -- "observeReport · observeCities · refresh()" --> REPO
    REPO -- "replaceReport / observeReport" --> ROOM
    ROOM -- "Flow 推送变更" --> REPO
    REPO -- "当前城市 id" --> DS
    DS -- "Flow" --> REPO
    REPO -- "getForecast(lat, lon)" --> API
    API --> OM
    WM -- "触发" --> WK
    WK -- "EntryPoint 取仓库 · refresh()" --> REPO
    WK -- "AlertEvaluator 命中后发通知" --> NH
```

**一条数据怎么流动**（以首页下拉刷新为例）：

1. `HomeFragment` 的 `SwipeRefreshLayout` 回调 `viewModel.refresh()`（`HomeFragment.kt:73`）。
2. `HomeViewModel.refresh()` 等 `cityIdFlow` 发出当前城市 id，调用 `refreshFor(cityId)`：先置 `refreshing = true`、清空 `refreshError`（`HomeViewModel.kt:103`）。
3. `WeatherRepositoryImpl.refresh(cityId)` 切到注入的 `ioDispatcher`：`cityDao.getById` 拿经纬度 → `api.getForecast(lat, lon)` 请求 Open-Meteo → `OpenMeteoResponse.toDomain(...)` 转成 `WeatherReport`（逐小时 168 条裁成从当前小时起的 24 条，7 天保留 7 条）→ `toEntities()` → `weatherDao.replaceReport(...)` 在 `@Transaction` 里删旧写新（`WeatherRepositoryImpl.kt:33`）。
4. Room 的 `InvalidationTracker` 发现 `current_weather` / `hourly_weather` / `daily_weather` 变了，重新执行 `observeReport(cityId)` 查询，`Flow` 自动重新发射。
5. `HomeViewModel` 里 `reportFlow`（`flatMapLatest`）→ `combine(cityIdFlow, citiesFlow, reportFlow, refreshing, refreshError)` 重算 → 新的 `HomeUiState.Content`；`refreshing` 由 `try/finally` 在刷新结束时复位为 `false`，`SwipeRefreshLayout` 的转圈随之停止。
6. `uiState`（`stateIn(..., WhileSubscribed(5_000), Loading)`）发射给 `HomeFragment` 的 `repeatOnLifecycle(STARTED)` 收集器 → `render(state)` → `applySkyTheme(ui.skyTheme)` 按天气换背景（状态栏透明，直接露出顶部渐变）→ `bindContent(ui)` 把已格式化好的字符串塞进控件、`submitList` 给两个 Adapter。

关键点：**网络结果从不直接交给界面**，它只写进 Room；界面看到的永远是 Room 里的那份数据。

## 离线优先是怎么做到的

- **单一数据源**：`WeatherRepository.observeReport(cityId)` 只读 Room（`WeatherRepositoryImpl.kt:27`）；`refresh()` 只负责联网并写库（`WeatherRepositoryImpl.kt:33`），失败时返回 `Result.failure`，由 ViewModel 决定怎么提示。首页 `HomeViewModel` 和详情页 `DetailViewModel` 都只订阅同一份缓存。
- **刷新成功的分支**：`replaceReport` 写完，Room 失效追踪触发 `observeReport` 重新发射，`combine` 得到 `report != null && error == null` → `Content(offline = false)`，首页「离线缓存」小标隐藏。
- **刷新失败且有缓存**：`report != null` 且 `refreshError != null` → `Content(offline = true)`，首页 `tvOfflineChip` 显示「离线缓存」，缓存内容原样保留（`HomeViewModel.kt:75`、`HomeFragment.kt:133`）。
- **刷新失败且无缓存**：`report == null` 且 `error != null` → `HomeUiState.Error(message)`，显示错误页与「重试」按钮；`message` 由 `ErrorMapper.toUserMessage()` 把 `UnknownHostException` / `SocketTimeoutException` / `HttpException` / `IOException` 翻成一句中文（`ErrorMapper.kt:13`）。
- **其余情况**：`HomeUiState.Loading`（首次启动、等 DataStore 发出城市 id、或首刷尚未返回）。

因此「断网能看旧数据」不是某个 `if (offline)` 特判出来的，而是「界面只订阅数据库」这个结构的自然结果。注意：有缓存时 `refreshError` 只用来置 `offline` 标记，错误文案不单独展示；下一次刷新开始时 `refreshError` 会被清空，小标随之消失，若再次失败会重新出现。

## 目录结构

```text
D:/zhiyu
├── app
│   ├── build.gradle.kts                 # 模块构建：插件、SDK 版本、依赖、ViewBinding
│   └── src
│       ├── main
│       │   ├── AndroidManifest.xml      # 权限（INTERNET / ACCESS_NETWORK_STATE / POST_NOTIFICATIONS）、Application、单 Activity
│       │   ├── java/com/hapluck/zhiyu
│       │   │   ├── ZhiyuApp.kt          # @HiltAndroidApp；建通知渠道 + 登记周期任务
│       │   │   ├── MainActivity.kt      # 唯一 Activity：NavHost 宿主 + Android 13+ 首次启动申请通知权限
│       │   │   ├── data
│       │   │   │   ├── local
│       │   │   │   │   ├── ZhiyuDatabase.kt    # Room 数据库 zhiyu.db，version = 1
│       │   │   │   │   ├── Mappers.kt          # 实体 ↔ 领域模型，toEntities / toDomain
│       │   │   │   │   ├── UserPreferences.kt  # DataStore：只存 current_city_id
│       │   │   │   │   ├── entity/Entities.kt  # cities / current_weather / hourly_weather / daily_weather + ReportWithDetails
│       │   │   │   │   └── dao/                # CityDao.kt、WeatherDao.kt（replaceReport / clearCity 是带 @Transaction 的默认方法）
│       │   │   │   ├── remote
│       │   │   │   │   ├── OpenMeteoApi.kt     # Retrofit 接口 + BASE_URL + 字段常量
│       │   │   │   │   └── dto/                # OpenMeteoDto.kt（全可空 DTO）、OpenMeteoMapper.kt（DTO → 领域模型）
│       │   │   │   └── repository
│       │   │   │       ├── CityRepository.kt / CityRepositoryImpl.kt
│       │   │   │       └── WeatherRepository.kt / WeatherRepositoryImpl.kt
│       │   │   ├── di
│       │   │   │   ├── Qualifiers.kt     # @IoDispatcher 限定符
│       │   │   │   ├── CoroutineModule.kt# 提供 Dispatchers.IO
│       │   │   │   ├── NetworkModule.kt  # OkHttp / Retrofit / OpenMeteoApi
│       │   │   │   ├── DatabaseModule.kt # ZhiyuDatabase / CityDao / WeatherDao
│       │   │   │   └── RepositoryModule.kt # @Binds 接口 → 实现
│       │   │   ├── domain
│       │   │   │   ├── BuiltinCities.kt  # 20 个内置城市坐标，默认深圳
│       │   │   │   ├── WeatherCode.kt    # WMO 天气码 → 中文描述 / emoji
│       │   │   │   ├── AlertEvaluator.kt # 降雨 / 降温提醒规则（纯函数）
│       │   │   │   ├── TravelTips.kt     # 出行建议：降水 / 温差 / 风 2~3 条（纯函数）
│       │   │   │   └── model/Models.kt   # City / CurrentWeather / HourlyItem / DailyItem / WeatherReport
│       │   │   ├── ui
│       │   │   │   ├── common/           # UiModels.kt、WeatherUiMapper.kt、SkyTheme.kt（天空主题枚举与资源映射）、SystemBars.kt、DailyAdapter.kt
│       │   │   │   ├── home/             # HomeViewModel.kt、HomeFragment.kt、HourlyAdapter.kt
│       │   │   │   ├── cities/           # CitiesViewModel.kt、CitiesFragment.kt、CityAdapter.kt
│       │   │   │   └── detail/           # DetailViewModel.kt、DetailFragment.kt、DetailHourlyAdapter.kt
│       │   │   ├── work
│       │   │   │   ├── RainCheckWorker.kt   # CoroutineWorker + WorkerEntryPoint
│       │   │   │   ├── WorkScheduler.kt     # 周期 / 一次性任务入队
│       │   │   │   └── NotificationHelper.kt# 渠道创建、权限判断、发通知
│       │   │   └── util/                 # Formatters.kt（展示格式化纯函数）、ErrorMapper.kt（异常 → 中文提示）
│       │   └── res
│       │       ├── layout/               # activity_main、fragment_home/cities/detail、item_hourly/hourly_row/daily/city
│       │       ├── navigation/nav_graph.xml
│       │       ├── drawable/             # 7 张天空渐变（bg_sky_*）、玻璃卡片 / 胶囊 / 提醒、温度条与概率条，返回 / 删除 / 通知 / 启动图标前景
│       │       ├── values/               # colors（天空色 + 玻璃色）、strings、themes（Theme.Zhiyu：深色天空 + 浅色系统栏图标）
│       │       └── mipmap-anydpi-v26/    # 自适应启动图标
│       ├── test/java/com/hapluck/zhiyu   # TestData + 7 个单测类（43 个用例）
│       └── androidTest/.../WeatherDaoTest.kt  # 内存 Room 仪器化测试（需设备）
├── .github/workflows/android.yml         # GitHub Actions CI：构建 debug + 跑单测
├── docs/阅读地图.md                       # 源码阅读路线与 25 道自测题
├── screenshots/                          # 实机截图
├── gradle/libs.versions.toml             # 版本目录
├── build.gradle.kts / settings.gradle.kts / gradle.properties
└── gradlew / gradlew.bat
```


## 如何运行

**环境**：Android Studio 打开 `D:/zhiyu`（或任意目录），JDK 17，Android SDK Platform 36（`compileSdk = 36`）。项目用 Gradle Wrapper 9.3.1 + AGP 9.1.1（内置 Kotlin，没有单独的 Kotlin 插件）；`local.properties` 指向本机 SDK。本地构建仓库优先走阿里云镜像，其次 Google / Maven Central；GitHub Actions 上（环境变量 `CI=true`）跳过镜像、直接用官方仓库。

```bash
# 在 D:/zhiyu 下（Windows cmd/PowerShell 用 gradlew.bat；Git Bash 用 ./gradlew）
./gradlew :app:assembleDebug                 # 产物：app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:testDebugUnitTest             # 43 个 JVM 单元测试，报告在 app/build/reports/tests/testDebugUnitTest/index.html
./gradlew :app:connectedDebugAndroidTest     # 仪器化测试 WeatherDaoTest，需要已连接设备/模拟器
./gradlew :app:assembleRelease               # R8 release 包（debug 签名，可直接安装验证）：app/build/outputs/apk/release/app-release.apk

# 安装到蓝叠模拟器（Android 9 / API 28，adb 端口 5555）
adb connect 127.0.0.1:5555
adb -s 127.0.0.1:5555 install -r app/build/outputs/apk/debug/app-debug.apk
```

- **Android 9（API 28）模拟器/真机**：可直接跑，无需任何权限弹窗（通知不需要运行时权限）。
- **Android 13+（API 33+）**：首次启动会弹 `POST_NOTIFICATIONS` 权限请求；拒绝不影响 App 内使用，只是收不到后台通知，可到系统设置里再打开。
- **验证链路**：首页应显示深圳实况与 24 小时卡片 → 点「查看详情」→ 在详情页底部点「发送测试通知」验证渠道与权限；点「立即检查降雨 / 降温提醒」入队一次 `RainCheckWorker`，满足规则时收到通知。debug 包 OkHttp 日志为 `BASIC`，可在 Logcat 看到请求行与响应行。
- **断网验证**：有线/飞行模式下下拉刷新，首页应保留旧数据并出现「离线缓存」小标；清除应用数据后再断网启动，应看到错误页与「重试」。
- **CI**：每次 push / PR，GitHub Actions 会自动跑 `:app:assembleDebug` + `:app:testDebugUnitTest`，产物（测试报告、debug APK）作为 artifact 上传。
- **本机备注**：本机 `GRADLE_USER_HOME=D:/dev/.gradle`，其中 `gradle.properties` 写死的代理（`127.0.0.1:7897`）已失效，命令行构建需用 `-Dhttp.proxyHost=127.0.0.1 -Dhttp.proxyPort=<当前端口> -Dhttps.proxyHost=127.0.0.1 -Dhttps.proxyPort=<当前端口>` 覆盖；细节见 `docs/学习指南.md` 第 9 节「环境备忘」。

## 关键取舍

1. **Gson 而非 kotlinx.serialization**：AGP 9.1.1 内置 Kotlin，用 Gson 就不用再引入序列化编译器插件；DTO 字段全可空并加 `@SerializedName`，缺字段由 `OpenMeteoMapper` 决定「哪些字段缺了就判定数据不完整」，其余用空列表兜底。
2. **Hilt 用 `@EntryPoint` 而非 `@HiltWorker`**：`RainCheckWorker` 不交给 Hilt 构造，而是在 `doWork()` 里用 `EntryPointAccessors.fromApplication(applicationContext, WorkerEntryPoint::class.java)` 从容器借 `CityRepository` / `WeatherRepository`，省掉 `hilt-work` 及其注解处理。
3. **minSdk 26 换 `java.time`**：`LocalDate` / `Instant` / `DateTimeFormatter` 直接可用，不必为 API 24/25 开 core library desugaring；代价是放弃 Android 7.x 及以下。
4. **Retrofit 2.11.0 + OkHttp 4.12.0**：okhttp 5.x 要求 `compileSdk 37`，而当前 `compileSdk 36` 是已验证的组合，因此留在 4.12.0。
5. **不做定位、搜索、登录**：城市来自写死坐标的 `BuiltinCities`（20 个，默认深圳），没有定位权限、没有搜索接口、没有账号系统；范围可控，也免去了权限说明与后端。
6. **提醒阈值写死在 `AlertEvaluator`、建议阈值写死在 `TravelTips`**：60% / 5℃ / 12 小时（发不发通知）和 30% / 60% / 8℃ / 25 km/h（首页给什么建议）都是纯函数里的常量，方便单测和面试时解释「为什么是 60%」；两者分开是因为一个宁缺毋滥、一个每天都要给；后续要可配置，再加设置页把它们挪进 DataStore 即可。
7. **单套深色天空主题 + 边到边**：`Theme.Zhiyu` 仍继承 `Theme.Material3.Light.NoActionBar`（对话框、系统控件保持浅色可用），但三个页面根布局都是随天气变化的深色渐变，文字和卡片统一用白色 / 白色半透明，所以不用再维护第二套深色资源；`MainActivity` 调 `enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT), navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))` 让系统栏透明、图标固定浅色，渐变铺满整屏，内容由 `fitSystemBars()` 加 padding 让开状态栏 / 导航栏 / 刘海（`SystemBars.kt`）。
8. **DataStore 只存当前城市 id**：Preferences DataStore 就一个 key `current_city_id`，没存过时默认深圳；城市列表与天气缓存仍然归 Room，不混在一起。
9. **`fallbackToDestructiveMigration(true)`**：数据库还是 `version = 1`，没有 Migration；这样以后改了表结构却忘了写迁移时是重建空库而不是崩溃，代价是本地缓存丢失（缓存本身可重新拉取）。
10. **天气缓存每次整包替换**：`WeatherDao.replaceReport` 在 `@Transaction` 里先删旧逐时 / 旧 7 天再写当前 / 逐时 / 7 天，避免「当前天气是新的、逐时还是旧的」这种半截数据；`clearCity` 在删除城市时一并清缓存，不留孤儿行。
11. **边到边适配不按版本写两套逻辑**：Android 15（API 35）起 targetSdk 35+ 强制边到边，这里直接在 `MainActivity.onCreate()` 调 `enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT), navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))`，让 Android 8~14 也走同一套「系统栏透明 + 浅色图标」逻辑；三个 Fragment 在 `onViewCreated` 里调用 `binding.root.fitSystemBars()`，用 `WindowInsetsCompat` 读取 `systemBars() or displayCutout()` 的 inset 加进根布局 padding（根布局 background 仍铺满整屏）。原始 padding 只记录一次，旋转屏幕 / 分屏回调时不会重复累加。
12. **`current.time` 15 分钟粒度截断到整点**：Open-Meteo 的 `current.time` 是 `17:15` 这种 15 分钟粒度，而逐小时数组是整点；`OpenMeteoMapper` 比较前先 `take(13) + ":00"` 截到当前小时，否则 `17:15` 会把 `17:00` 跳过、把 `18:00` 当成「现在」，傍晚还会让昼夜判断提前进入夜晚主题。

## 面试可讲的追问链

| #  | 追问                                                      | 一句话答案                                                                                                                                                                                                                                                                        | 对应文件                                                                                                      |
| -- | ------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------- |
| 1  | `stateIn(WhileSubscribed(5_000))` 为什么这么写？               | 没有订阅者（界面不可见）时停止上游 `combine` 以省资源；5 秒延迟是为了旋转屏幕等配置变更期间不重启上游、不重新走一遍 `Loading`，界面回来后立刻拿到上次状态。                                                                                                                                                                                    | `ui/home/HomeViewModel.kt:84`                                                                             |
| 2  | `flatMapLatest` 切换城市时发生了什么？                             | 取消上一个城市 `observeReport` 的收集和下游处理，转而订阅新城市的 Room 查询；旧城市迟到的发射会被丢弃。                                                                                                                                                                                                              | `ui/home/HomeViewModel.kt:58`                                                                             |
| 3  | 去掉 `repeatOnLifecycle(STARTED)` 会怎样？                    | 只在 `lifecycleScope.launch` 里 `collect` 的话，Fragment 进入 STOPPED（被覆盖或退到后台）仍在收集并操作 UI；`repeatOnLifecycle` 在 STOPPED 时取消收集、回到 STARTED 再重新启动。                                                                                                                                      | `ui/home/HomeFragment.kt:85`、`ui/detail/DetailFragment.kt:85`                                             |
| 4  | 为什么 UI 只读数据库，而不是直接渲染网络结果？                               | 单一数据源：刷新成功、离线缓存走的是同一条「Room 发射 → `combine` → 渲染」路径，不需要维护两份状态或手写缓存合并；缓存是唯一真相。                                                                                                                                                                                                  | `data/repository/WeatherRepository.kt:12`、`WeatherRepositoryImpl.kt:27`                                   |
| 5  | WorkManager 和 Service 有什么区别？Doze 下呢？                    | WorkManager 把任务交给系统 JobScheduler，进程被杀或重启后任务仍持久化，支持联网约束、重试和周期调度，并会在 Doze 维护窗口执行；普通 Service 在后台限制/Doze 下容易被限制或杀掉，也没有重试与持久化。所以「每小时检查一次」用 `PeriodicWorkRequest`。                                                                                                                 | `work/WorkScheduler.kt:24`、`work/RainCheckWorker.kt:21`                                                   |
| 6  | 通知渠道与 `POST_NOTIFICATIONS` 怎么处理？                        | Android 8.0+ 必须先建渠道（`weather_alert`，`IMPORTANCE_HIGH`），否则通知不显示；Android 13+ 还要运行时权限，`MainActivity` 首次启动用 `ActivityResultContracts.RequestPermission` 申请，拒绝只影响通知，不影响 App 内使用。                                                                                                  | `work/NotificationHelper.kt:29`、`MainActivity.kt:27`                                                      |
| 7  | `CancellationException` 为什么要重新抛出？                       | 协程取消靠 `CancellationException` 传播，如果被 `catch (e: Exception)` 吞掉并包成 `Result.failure`，协程会继续执行、结构化并发被破坏；所以先单独 `catch` 并 `throw e`，再兜底其他异常。                                                                                                                                       | `data/repository/WeatherRepositoryImpl.kt:42`                                                             |
| 8  | Hilt 的 `@Binds` 和 `@Provides` 各自适合什么？                   | `@Binds` 用于「接口 → 实现类」的绑定（`RepositoryModule` 是 `abstract class`），不用写构造代码；`@Provides` 用于需要手动构建的对象：Room、DAO、OkHttp、Retrofit、`Dispatchers.IO`。                                                                                                                                   | `di/RepositoryModule.kt:21`、`di/NetworkModule.kt:20`、`di/DatabaseModule.kt:19`、`di/CoroutineModule.kt:19` |
| 9  | ViewBinding 为什么 `onDestroyView` 要置空？                    | Fragment 实例比它的 View 活得久；`_binding` 一直持有已销毁的 View 会导致内存泄漏，所以用可空 `_binding`，在 `onDestroyView` 置 `null`，`binding` 属性只在视图存在期间用。                                                                                                                                                  | `ui/home/HomeFragment.kt:168`、`ui/detail/DetailFragment.kt:136`、`ui/cities/CitiesFragment.kt:95`          |
| 10 | 7 天列表的温度区间条怎么算的？                                        | 纯函数在 `WeatherUiMapper.buildDailyUi()`：取整周最低 ~ 最高温当总跨度，把每天的 `[minC, maxC]` 映射成 0..100 的三段权重（前空 / 当天区间 / 后空，保证最短可见 14），Adapter 只把三段权重塞给 `LinearLayout` 的 `layout_weight`；`WeatherUiMapperTest` 用「整周 5~~20℃、两天 5~~10 与 10~20」验证三段各自的值与和为 100。                                   | `ui/common/WeatherUiMapper.kt:69`、`ui/common/DailyAdapter.kt:22`                                          |
| 11 | 切换城市时为什么 `selectCity` 要用 `withContext(NonCancellable)`？ | 点选城市后页面立刻 `popBackStack()`，`CitiesFragment` 的 `viewModelScope` 随之被取消；DataStore 的写入是挂起函数，若被打断就会出现「点了城市、回到首页还是旧城市」。用 `NonCancellable` 包住写入，保证落盘后再结束。                                                                                                                           | `ui/cities/CitiesViewModel.kt:48`                                                                         |
| 12 | Android 15 强制边到边是怎么适配的？                                 | `MainActivity` 调 `enableEdgeToEdge(...)` 并把状态栏 / 导航栏都设成 `SystemBarStyle.dark(Color.TRANSPARENT)`：系统栏透明、图标浅色；根布局背景仍铺满整屏，内容由 `View.fitSystemBars()` 用 `ViewCompat.setOnApplyWindowInsetsListener` 读取 `systemBars() or displayCutout()` 的 inset 加进 padding。低版本和 API 35+ 走同一套逻辑。 | `MainActivity.kt:38`、`ui/common/SystemBars.kt:34`                                                         |

## 已知限制 / 后续可做

- **提醒只在刷新时触发**：周期任务 1 小时一次，系统实际执行时刻受 Doze / 电量优化影响，不保证整点；同一城市连续多个小时都满足条件会重复提醒（固定通知 id `1001` 让通知栏只覆盖显示最新一条，但每次仍会提示）。
- **没有定位、搜索、登录**：城市只能从内置 20 个里选；换城市不会自动定位到附近城市。
- **只展示预报，不给结论**：没有逐分钟降水、没有「几点雨停」、没有空气质量 / 穿衣指数；24 小时与 7 天数据完全依赖接口返回。
- **没有独立深浅色切换、没有多语言**：页面统一深色天空主题，「阴昼 / 雨 / 雪 / 雾」几套背景的对比度没有逐张按 WCAG 校验；`Formatters`（今天/明天/周几）、`AlertEvaluator`（提醒文案）、`WeatherCode` 里的中文都直接写在 Kotlin 常量里，只有界面文案进了 `strings.xml`。
- **时区细节**：`updatedLabel` 用设备时区格式化「本地写入时刻」，接口请求 `timezone=auto` 返回城市当地时间，跨时区查看时两者口径不同。
- **没有设置页**：刷新频率、提醒阈值、通知开关都不可配；DataStore 只有一个 key。
- **release 暂用 debug 签名**：R8 已开启（压缩 + 混淆 + 资源裁剪，minify 后 APK 约 2 MB），但还没有正式发布密钥，release 包用 debug 签名；也没有 Baseline Profile。
- **删除城市不可撤销**：`removeCity` 会同时删掉该城市天气缓存。
- **后续可做**：设置页（阈值 / 刷新间隔）、深色模式、定位与城市搜索、提醒按天去重、`hilt-work` 统一 Worker 注入、桌面小组件、数据库 Migration 与导出 schema、Baseline Profile。


## 测试说明

`src/test` 下 7 个测试类共 **43 个单元测试**，全部在 JVM 上运行，不依赖设备与真实网络：

| 测试类                                         | 用例数 | 测什么                                                                                                                                                         | 关键手段                                                                            |
| ------------------------------------------- | --- | ----------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------- |
| `util/FormattersTest`                       | 6   | `temp` 四舍五入、`hourShort`、`clock`、`updatedAt` 指定时区、`dayLabel`（今天/明天/周几）、`humidity` / `wind` / `feelsLike` 文案                                                  | 纯字符串断言，固定日期与 `ZoneId`                                                           |
| `domain/AlertEvaluatorTest`                 | 9   | 无提醒；12 小时内命中 60%；当前时段命中；第 13 小时不算；59% 不触发；明天低 5℃ 触发；只低 4.9℃ 不触发；降雨 + 降温同时触发；只有 1 天数据不触发降温                                                                   | `TestData` 构造 `WeatherReport`，纯函数直接调                                            |
| `domain/TravelTipsTest`                     | 8   | 无雨 + 温差 5℃ 给两条；60% 带伞；59% 建议带伞；第 13 小时不计入；温差 8℃ 添衣；温差 <5℃ 平稳；风速 25 km/h 才出第三条（24.9 不出）；逐时与 7 天为空不崩                                                          | 阈值两侧各测一次 + 空数据兜底                                                                |
| `data/remote/dto/OpenMeteoMapperTest`       | 5   | 完整 JSON 映射（当前/逐时/7 天、裁掉早于当前小时的数据）；缺 `current` 返回 null；48 条逐时裁成从当前小时起的 24 条；`current.time` 为 15 分钟粒度（17:15）时第一条仍取 17:00 而不是 18:00；缺 `hourly` / `daily` 得到空列表 | Gson 解析裁剪过的真实接口样本                                                               |
| `data/repository/WeatherRepositoryImplTest` | 4   | `refresh` 成功写库且请求带上深圳经纬度；HTTP 500 返回失败且旧缓存不变；未知城市不发请求直接失败；`observeReport` 先发 null、刷新后发报告                                                                    | `MockWebServer` + `FakeCityDao` / `FakeWeatherDao` + `UnconfinedTestDispatcher` |
| `ui/home/HomeViewModelTest`                 | 4   | 首刷成功显示 `Content`（深圳、15°、晴、24 小时、7 天）；无缓存失败显示 `Error` 与中文文案；有缓存再失败保留内容并标 `offline`；切换当前城市后内容变为北京并再次刷新                                                        | 假仓库 + `Dispatchers.setMain` + Turbine `test {}`                                 |
| `ui/common/WeatherUiMapperTest`             | 7   | 晴天白天 / 晴天夜间 / 阴天按昼夜 / 雨雪雾主题映射；日出日落缺失默认白天；第一条逐时是「现在」且带上降水概率权重；温度区间条三段权重与为 100、按整周跨度定位                                                                        | 纯 Kotlin 调 `toContentUi`，`TestData` 拼最小报告                                       |

**仪器化测试**：`src/androidTest/.../WeatherDaoTest.kt`，用 `Room.inMemoryDatabaseBuilder` 在设备/模拟器上跑 3 个用例——`replaceReport` 整包覆盖不残留旧行、`observeReport` 先发 null 并在写入后发射、`clearCity` 清掉三张表。运行：

```bash
./gradlew :app:connectedDebugAndroidTest      # 需已连接设备（如 adb connect 127.0.0.1:5555）
```

> 注意：`connectedDebugAndroidTest` 结束后 Gradle 会自动卸载被测 App 和测试 App（本地城市 / 缓存数据会被清空）。想保留应用数据，可以手动安装测试 APK 后用 `adb shell am instrument -w com.hapluck.zhiyu.test/androidx.test.runner.AndroidJUnitRunner` 运行，只卸载 `com.hapluck.zhiyu.test`。

**已验证结果**：`assembleDebug`、开启 R8 的 `assembleRelease`（APK 2.0 MB）均构建成功；43 个 JVM 单元测试全部通过；3 个仪器化测试在蓝叠模拟器上通过；debug 包与 R8 release 包都安装到蓝叠 Android 9（API 28，`adb 127.0.0.1:5555`）实机跑通——首页（整屏天空渐变 + 边到边 + 大温度 + 玻璃卡片 + 温度区间条 + 出行建议）、深圳 / 广州切换、24 小时卡片、7 天预览、详情页（逐时降水概率条 + 日出日落）、城市管理与添加弹窗、测试通知（`dumpsys notification` 确认渠道 `weather_alert`、固定 id `1001`）均正常，截图见 `screenshots/`。
