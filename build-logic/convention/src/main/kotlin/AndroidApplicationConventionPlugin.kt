/**
 * AndroidApplicationConventionPlugin.kt — 应用模块约定插件（build-logic）
 *
 * 装配 Android Application + Kotlin + Hilt 的统一构建配置。
 */
import com.android.build.api.dsl.ApplicationExtension
import com.hfcypm.reader.buildlogic.AndroidBuildConfig
import com.hfcypm.reader.buildlogic.configureKotlinAndroid
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure

class AndroidApplicationConventionPlugin : Plugin<Project> {
    /** 应用插件：为模块装配该约定的构建配置。 */
    override fun apply(target: Project) {
        with(target) {
            apply(plugin = "com.android.application")
            apply(plugin = "org.jetbrains.kotlin.android")

            extensions.configure<ApplicationExtension> {
                configureKotlinAndroid(this)
                defaultConfig.targetSdk = AndroidBuildConfig.TARGET_SDK
                defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
                buildFeatures {
                    buildConfig = true
                }
                testOptions {
                    animationsDisabled = true
                    unitTests {
                        isIncludeAndroidResources = true
                        isReturnDefaultValues = true
                    }
                }
            }

        }
    }
}
