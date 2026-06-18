plugins {
    id("kmpabilities.kmp.compose")
    id("kmpabilities.business.module")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":framework:abilityapi"))
            implementation(project(":foundation:libabilities:runtime"))
            implementation(project(":foundation:libfilament"))
            implementation(project(":foundation:logger"))
            implementation(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activityCompose)
            implementation(libs.kotlinx.coroutines.android)
        }
    }
}

android {
    namespace = "com.kmpabilities.business.filamentgallerypage"
}
