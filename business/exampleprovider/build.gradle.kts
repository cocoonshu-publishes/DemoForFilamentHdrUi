plugins {
    id("kmpabilities.android.library")
    id("kmpabilities.business.module")
}

dependencies {
    implementation(project(":framework:abilityapi"))
    implementation(project(":foundation:libabilities:runtime"))
    implementation(project(":foundation:logger"))
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.androidx.coreKtx)
}

android {
    namespace = "com.kmpabilities.business.exampleprovider"
}
