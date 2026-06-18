plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.composeCompiler)
}

android {
    namespace = "com.kmpabilities.app"
    compileSdk = libs.versions.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "com.kmpabilities.app"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = "0.1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    // 业务模块（app 是唯一聚合点，显式列出所有业务模块）
    implementation(project(":business:composeexamplepage"))
    implementation(project(":business:nativeexamplepage"))
    implementation(project(":business:filamentgallerypage"))
    implementation(project(":business:exampleservice"))
    implementation(project(":business:exampleprovider"))

    // 能力实现模块（只在 app 注册，业务模块看不到）
    implementation(project(":framework:dataability"))
    implementation(project(":framework:cachingability"))
    implementation(project(":framework:decodingability"))

    // 能力 API 与运行时
    implementation(project(":framework:abilityapi"))
    implementation(project(":foundation:libabilities:runtime"))
    implementation(project(":foundation:logger"))

    // Android & Compose
    implementation(libs.androidx.coreKtx)
    implementation(libs.androidx.activityCompose)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.androidx.appcompat)
    implementation(libs.material)
    implementation(libs.kotlinx.coroutines.android)

    val composeBom = platform("androidx.compose:compose-bom:2024.09.02")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
