/**
 * AndroidLibraryConventionPlugin.kt — Android 库模块约定插件（build-logic）
 *
 * 统一 Kotlin Android 配置与通用测试依赖（junit/coroutines-test/truth）。
 */
import com.android.build.api.dsl.LibraryExtension
import com.hfcypm.reader.buildlogic.AndroidBuildConfig
import com.hfcypm.reader.buildlogic.configureKotlinAndroid
import com.hfcypm.reader.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidLibraryConventionPlugin : Plugin<Project> {
    /** 应用插件：为模块装配该约定的构建配置。 */
    override fun apply(target: Project) {
        with(target) {
            apply(plugin = "com.android.library")
            apply(plugin = "org.jetbrains.kotlin.android")

            extensions.configure<LibraryExtension> {
                configureKotlinAndroid(this)
                testOptions.targetSdk = AndroidBuildConfig.TARGET_SDK
                lint.targetSdk = AndroidBuildConfig.TARGET_SDK
                defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                if (file("consumer-rules.pro").exists()) {
                    defaultConfig.consumerProguardFiles("consumer-rules.pro")
                }
                testOptions.animationsDisabled = true
                testOptions.unitTests {
                    isIncludeAndroidResources = true
                    isReturnDefaultValues = true
                }
            }

            dependencies {
                add("implementation", libs.findLibrary("timber").get())
                add("testImplementation", libs.findLibrary("junit4").get())
                add("testImplementation", libs.findLibrary("kotlin.test").get())
                add("testImplementation", libs.findLibrary("kotlinx.coroutines.test").get())
                add("testImplementation", libs.findLibrary("truth").get())
            }
        }
    }
}
