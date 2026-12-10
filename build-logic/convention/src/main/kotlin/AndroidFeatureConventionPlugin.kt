/**
 * AndroidFeatureConventionPlugin.kt — 功能模块约定插件（build-logic）
 *
 * Android 库 + ViewBinding + Hilt + 导航/生命周期依赖的统一装配。
 */
import com.android.build.api.dsl.LibraryExtension
import com.hfcypm.reader.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

/**
 * Feature modules share UI/DI defaults, but may only consume domain contracts.
 * They cannot depend on :core:data, :core:database, :core:network or another feature.
 */
class AndroidFeatureConventionPlugin : Plugin<Project> {
    /** 应用插件：为模块装配该约定的构建配置。 */
    override fun apply(target: Project) {
        with(target) {
            apply(plugin = "reader.android.library")
            apply(plugin = "reader.hilt")
            apply(plugin = "org.jetbrains.kotlin.plugin.parcelize")

            extensions.configure<LibraryExtension> {
                buildFeatures {
                    viewBinding = true
                }
            }

            dependencies {
                add("implementation", project(":core:common"))
                add("implementation", project(":core:model"))
                add("implementation", project(":core:domain"))
                add("implementation", project(":core:designsystem"))
                add("implementation", project(":core:ui"))
                add("implementation", libs.findLibrary("androidx.core.ktx").get())
                add("implementation", libs.findLibrary("androidx.appcompat").get())
                add("implementation", libs.findLibrary("androidx.activity.ktx").get())
                add("implementation", libs.findLibrary("androidx.fragment.ktx").get())
                add("implementation", libs.findLibrary("androidx.lifecycle.runtime.ktx").get())
                add("implementation", libs.findLibrary("androidx.lifecycle.viewmodel.ktx").get())
                add("implementation", libs.findLibrary("androidx.lifecycle.viewmodel.savedstate").get())
                add("implementation", libs.findLibrary("androidx.recyclerview").get())
                add("implementation", libs.findLibrary("androidx.swiperefreshlayout").get())
                add("implementation", libs.findLibrary("androidx.constraintlayout").get())
                add("implementation", libs.findLibrary("google.material").get())
                add("implementation", libs.findLibrary("kotlinx.coroutines.android").get())
                add("testImplementation", project(":core:testing"))
                add("testImplementation", libs.findLibrary("turbine").get())
            }
        }
    }
}

