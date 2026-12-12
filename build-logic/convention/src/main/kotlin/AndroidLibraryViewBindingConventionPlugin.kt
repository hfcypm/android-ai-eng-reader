/**
 * AndroidLibraryViewBindingConventionPlugin.kt — ViewBinding 约定插件（build-logic）
 *
 * 为 Android 库模块开启 viewBinding。
 */
import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure

class AndroidLibraryViewBindingConventionPlugin : Plugin<Project> {
    /** 应用插件：为模块装配该约定的构建配置。 */
    override fun apply(target: Project) {
        with(target) {
            apply(plugin = "reader.android.library")
            extensions.configure<LibraryExtension> {
                buildFeatures {
                    viewBinding = true
                }
            }
        }
    }
}
