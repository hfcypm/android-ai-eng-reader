// feature/reader/build.gradle.kts — feature:reader 构建脚本
// 阅读器功能模块。
plugins {
    alias(libs.plugins.reader.android.feature)
}

android {
    namespace = "com.hfcypm.reader.feature.reader"
}

dependencies {
    // The rendering engine (pagination, tokenizer, readability) lives in core:reader.
    implementation(projects.core.reader)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}
