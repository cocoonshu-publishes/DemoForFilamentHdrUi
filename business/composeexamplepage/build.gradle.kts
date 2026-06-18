plugins {
    id("kmpabilities.kmp.compose")
    id("kmpabilities.business.module")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":framework:abilityapi"))
            implementation(project(":foundation:libabilities:runtime"))
            implementation(project(":foundation:logger"))
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.compose.ui.tooling.preview)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activityCompose)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.androidx.ui.tooling)
        }
    }
}

android {
    namespace = "com.kmpabilities.business.composeexamplepage"
}
