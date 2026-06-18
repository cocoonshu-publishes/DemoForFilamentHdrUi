plugins {
    id("kmpabilities.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlin.reflect)
        }
    }
}

android {
    namespace = "com.kmpabilities.foundation.libabilities.runtime"
}
