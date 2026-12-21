plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

android {
    namespace = "com.hapluck.zhiyu"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.hapluck.zhiyu"
        // minSdk 26：直接使用 java.time（LocalDate/LocalDateTime），不用为 24/25 开 desugaring
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            // R8：压缩 + 混淆 + 资源裁剪；规则见 proguard-rules.pro
            isMinifyEnabled = true
            isShrinkResources = true
            // 没有正式发布密钥，先用 debug 签名，方便在模拟器上验证 R8 产物能正常跑
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    // ViewBinding：为每个 layout XML 生成同名 Binding 类，拿控件不用 findViewById。
    buildFeatures {
        viewBinding = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        // 单元测试里如果间接碰到 android.util.Log 等桩代码，返回默认值而不是抛异常
        unitTests.isReturnDefaultValues = true
    }

    lint {
        // AGP 9.1.1 的 lint 在本机对 Instantiatable 检查误报：
        // MainActivity 明明继承了 AppCompatActivity、MaterialButton 继承自 AppCompatButton，
        // 却报「must extend android.app.Activity / android.view.View」。只关这一项，其余检查保留。
        disable += "Instantiatable"
    }
}

dependencies {
    // UI 层
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.fragment.ktx)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.swiperefreshlayout)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.navigation.fragment.ktx)
    implementation(libs.androidx.navigation.ui.ktx)

    // 异步
    implementation(libs.kotlinx.coroutines.android)

    // 网络：Retrofit + OkHttp + Gson
    implementation(libs.retrofit)
    implementation(libs.converter.gson)
    implementation(libs.okhttp)
    implementation(libs.logging.interceptor)

    // 本地存储：Room + DataStore
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    // 依赖注入：Hilt
    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.navigation.fragment)
    ksp(libs.hilt.compiler)

    // 后台任务
    implementation(libs.androidx.work.runtime.ktx)

    // 单元测试（JVM）
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.mockwebserver)
    testImplementation(libs.okhttp)
    testImplementation(libs.retrofit)
    testImplementation(libs.converter.gson)

    // 仪器化测试（需要模拟器/真机）
    androidTestImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}
