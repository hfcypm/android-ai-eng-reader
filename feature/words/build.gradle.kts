// feature/words/build.gradle.kts — feature:words 构建脚本
// 生词本功能模块。
plugins {
    alias(libs.plugins.reader.android.feature)
}

android {
    namespace = "com.hfcypm.reader.feature.words"
}

dependencies {
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}
