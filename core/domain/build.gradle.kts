// core/domain/build.gradle.kts — core:domain 构建脚本
// 纯 JVM 模块：仓储契约与用例。
plugins {
    alias(libs.plugins.reader.jvm.library)
}

dependencies {
    api(projects.core.common)
    api(projects.core.model)
    implementation(libs.javax.inject)
    implementation(libs.kotlinx.coroutines.core)
}
