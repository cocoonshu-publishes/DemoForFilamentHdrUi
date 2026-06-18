import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
            // 把以下模块的导出符号合并到 Shared.framework 中，让 Swift 端可直接 import Shared 使用
            export(project(":foundation:libabilities:runtime"))
            export(project(":foundation:logger"))
            export(project(":framework:abilityapi"))
            export(project(":business:composeexamplepage"))
            export(project(":business:nativeexamplepage"))
            export(project(":business:filamentgallerypage"))
        }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        commonMain.dependencies {
            api(project(":foundation:libabilities:runtime"))
            api(project(":foundation:logger"))
            api(project(":framework:abilityapi"))
            api(project(":business:composeexamplepage"))
            api(project(":business:nativeexamplepage"))
            api(project(":business:filamentgallerypage"))

            // 能力实现仅 implementation：注册时需要，但不导出到 Swift
            implementation(project(":framework:dataability"))
            implementation(project(":framework:cachingability"))
            implementation(project(":framework:decodingability"))

            implementation(libs.kotlinx.coroutines.core)
        }
    }
}

android {
    namespace = "com.kmpabilities.shared"
    compileSdk = libs.versions.compileSdk.get().toInt()
    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
