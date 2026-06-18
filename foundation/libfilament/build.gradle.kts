plugins {
    id("kmpabilities.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":foundation:logger"))
        }
        androidMain.dependencies {
            api(libs.filament.android)
            api(libs.filament.gltfio)
            api(libs.filament.utils)
            implementation(libs.filament.filamat)
            implementation(libs.androidx.graphics.core)
            implementation(libs.androidx.annotation.jvm)
        }
    }
}

android {
    namespace = "com.kmpabilities.foundation.libfilament"
}
