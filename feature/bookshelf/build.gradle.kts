// feature/bookshelf/build.gradle.kts — feature:bookshelf 构建脚本
// 书架功能模块。
plugins {
    alias(libs.plugins.reader.android.feature)
}

android {
    namespace = "com.hfcypm.reader.feature.bookshelf"
}

dependencies {
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.robolectric)
}
