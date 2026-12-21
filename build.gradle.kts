// 根构建脚本：只声明插件版本，不在根工程应用。
// 每个模块（目前只有 :app）在各自的 build.gradle.kts 里用 alias 启用。
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
}
