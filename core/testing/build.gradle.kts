// core/testing/build.gradle.kts — core:testing 构建脚本
// 测试工具（调度器规则/仓储假实现）。
plugins {
    alias(libs.plugins.reader.jvm.library)
}

dependencies {
    api(projects.core.common)
    api(projects.core.model)
    api(projects.core.domain)
    api(libs.junit4)
    api(libs.kotlinx.coroutines.test)
}
