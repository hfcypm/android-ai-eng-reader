// core/model/build.gradle.kts — core:model 构建脚本
// 纯 JVM 模块：领域模型与序列化。
plugins {
    alias(libs.plugins.reader.jvm.library)
    alias(libs.plugins.kotlin.serialization)
}

dependencies {
    api(projects.core.common)
    implementation(libs.kotlinx.serialization.json)
}
