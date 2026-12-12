// core/designsystem/build.gradle.kts — core:designsystem 构建脚本
// 主题/皮肤/液态玻璃自定义视图。
plugins {
    alias(libs.plugins.reader.android.library.viewbinding)
}

android {
    namespace = "com.hfcypm.reader.core.designsystem"
}

dependencies {
    api(projects.core.model)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.ktx)
    api(libs.androidx.dynamicanimation)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.recyclerview)
    implementation(libs.google.material)
    testImplementation(libs.robolectric)
}
