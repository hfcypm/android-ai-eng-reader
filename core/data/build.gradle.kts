// core/data/build.gradle.kts — core:data 构建脚本
// 数据层：仓储实现、Room/网络依赖、Robolectric 测试。
plugins {
    alias(libs.plugins.reader.android.library)
    alias(libs.plugins.reader.hilt)
}

android {
    namespace = "com.hfcypm.reader.core.data"
}

dependencies {
    api(projects.core.domain)
    // Infrastructure for repository implementations: parsing, persistence, preferences, networking.
    implementation(projects.core.database)
    implementation(projects.core.datastore)
    implementation(projects.core.network)
    implementation(projects.core.reader)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(projects.core.testing)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    // Room classes (in-memory builder) reach the test classpath via core:database's
    // implementation deps at runtime only; compile needs them declared.
    testImplementation(libs.room.runtime)
}
