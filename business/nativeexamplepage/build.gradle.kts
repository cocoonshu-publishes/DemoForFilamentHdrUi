plugins {
    id("kmpabilities.kmp.library")
    id("kmpabilities.business.module")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":framework:abilityapi"))
            implementation(project(":foundation:libabilities:runtime"))
            implementation(project(":foundation:logger"))
            implementation(libs.kotlinx.coroutines.core)
        }
        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.androidx.appcompat)
            implementation(libs.androidx.coreKtx)
        }
    }
}

android {
    namespace = "com.kmpabilities.business.nativeexamplepage"
}
