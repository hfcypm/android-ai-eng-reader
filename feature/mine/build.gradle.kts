// feature/mine/build.gradle.kts — feature:mine 构建脚本
// 设置页功能模块。
plugins {
    alias(libs.plugins.reader.android.feature)
}

android {
    namespace = "com.hfcypm.reader.feature.mine"
}

dependencies {
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}
