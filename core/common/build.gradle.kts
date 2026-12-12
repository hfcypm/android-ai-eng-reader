// core/common/build.gradle.kts — core:common 构建脚本
// 纯 JVM 模块：结果封装与调度器限定符。
plugins {
    alias(libs.plugins.reader.jvm.library)
}

dependencies {
    implementation(libs.javax.inject)
}
