/**
 * AndroidRoomConventionPlugin.kt — Room 约定插件（build-logic）
 *
 * KSP 注解处理 + Room Gradle 插件与 schema 导出配置。
 */
import androidx.room.gradle.RoomExtension
import com.google.devtools.ksp.gradle.KspExtension
import com.hfcypm.reader.buildlogic.libs
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.apply
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.dependencies

class AndroidRoomConventionPlugin : Plugin<Project> {
    /** 应用插件：为模块装配该约定的构建配置。 */
    override fun apply(target: Project) {
        with(target) {
            apply(plugin = "androidx.room")
            apply(plugin = "com.google.devtools.ksp")

            extensions.configure<KspExtension> {
                arg("room.generateKotlin", "true")
            }

            extensions.configure<RoomExtension> {
                val schemasDir = file("schemas")
                if (!schemasDir.exists()) {
                    schemasDir.mkdirs()
                }
                schemaDirectory(schemasDir.absolutePath)
            }

            dependencies {
                add("implementation", libs.findLibrary("room.runtime").get())
                add("implementation", libs.findLibrary("room.ktx").get())
                add("ksp", libs.findLibrary("room.compiler").get())
            }
        }
    }
}
