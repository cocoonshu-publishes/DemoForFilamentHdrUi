plugins {
    id("kmpabilities.kmp.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation(project(":framework:abilityapi"))
            implementation(project(":foundation:libabilities:runtime"))
            implementation(project(":foundation:logger"))
            implementation(libs.kotlinx.coroutines.core)
        }
    }
}

android {
    namespace = "com.kmpabilities.framework.decodingability"
}
