plugins {
    `kotlin-dsl`
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    compileOnly(libs.kotlin.gradlePlugin)
    compileOnly(libs.android.gradlePlugin)
    compileOnly(libs.composeMultiplatform.gradlePlugin)
    compileOnly(libs.ksp.gradlePlugin)
}

gradlePlugin {
    plugins {
        register("kmpLibrary") {
            id = "kmpabilities.kmp.library"
            implementationClass = "KmpLibraryConventionPlugin"
        }
        register("kmpCompose") {
            id = "kmpabilities.kmp.compose"
            implementationClass = "KmpComposeConventionPlugin"
        }
        register("androidLibrary") {
            id = "kmpabilities.android.library"
            implementationClass = "AndroidLibraryConventionPlugin"
        }
        register("businessModule") {
            id = "kmpabilities.business.module"
            implementationClass = "BusinessModuleConventionPlugin"
        }
    }
}
