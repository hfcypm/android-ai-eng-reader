// core/network/build.gradle.kts — core:network 构建脚本
// OkHttp/序列化网络层。
plugins {
    alias(libs.plugins.reader.android.library)
    alias(libs.plugins.reader.hilt)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.hfcypm.reader.core.network"
}

dependencies {
    api(projects.core.common)
    implementation(libs.javax.inject)
    implementation(libs.okhttp)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.okhttp.mockwebserver)
}
