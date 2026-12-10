// core/database/build.gradle.kts — core:database 构建脚本
// Room 数据库与词典资产。
plugins {
    alias(libs.plugins.reader.android.library)
    alias(libs.plugins.reader.android.room)
    alias(libs.plugins.reader.hilt)
}

android {
    namespace = "com.hfcypm.reader.core.database"
}

dependencies {
    api(projects.core.model)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.room.testing)
}
