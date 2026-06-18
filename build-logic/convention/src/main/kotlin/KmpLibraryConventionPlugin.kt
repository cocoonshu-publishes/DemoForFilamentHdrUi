import com.android.build.gradle.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinBasePlugin
import org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask

/**
 * KMP 通用库 convention plugin。
 *
 * 默认配置：
 *  - androidTarget + iosX64 / iosArm64 / iosSimulatorArm64 三 iOS target
 *  - Java 17 / JvmTarget 17
 *  - 启用 default hierarchy template，使 commonMain / androidMain / iosMain 三源码集自动可用
 */
class KmpLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) {
        with(target) {
            with(pluginManager) {
                apply("org.jetbrains.kotlin.multiplatform")
                apply("com.android.library")
            }

            val kotlinExt = extensions.getByType<KotlinMultiplatformExtension>()

            kotlinExt.apply {
                applyDefaultHierarchyTemplate()

                androidTarget {
                    compilerOptions {
                        jvmTarget.set(JvmTarget.JVM_17)
                    }
                }

                iosX64()
                iosArm64()
                iosSimulatorArm64()
            }

            extensions.configure<LibraryExtension> {
                compileSdk = libs.intVersion("compileSdk")
                defaultConfig {
                    minSdk = libs.intVersion("minSdk")
                }
                compileOptions {
                    sourceCompatibility = JavaVersion.VERSION_17
                    targetCompatibility = JavaVersion.VERSION_17
                }
            }

            // 统一 Kotlin 编译选项
            plugins.withType<KotlinBasePlugin> {
                tasks.withType<KotlinCompilationTask<*>>().configureEach {
                    compilerOptions {
                        freeCompilerArgs.addAll(
                            "-Xexpect-actual-classes",
                        )
                    }
                }
            }
        }
    }
}
