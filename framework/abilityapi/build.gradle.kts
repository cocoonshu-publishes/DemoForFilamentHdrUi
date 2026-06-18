plugins {
    id("kmpabilities.kmp.library")
    alias(libs.plugins.ksp)
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(project(":foundation:libabilities:runtime"))
        }
    }
}

android {
    namespace = "com.kmpabilities.framework.abilityapi"
}

/**
 * 只在 iOS 三个 target 上应用 KSP，让 :foundation:libabilities:ksp processor 为
 * 这里声明的所有 Ability 子接口（DataAbility / CachingAbility / DecodingAbility）
 * 生成 XxxLease 类与 LeaseFactoryTable。
 *
 * Android 端不需要——AbilityRegistry 在 androidMain 走 JVM Proxy 路径，零生成。
 */
dependencies {
    add("kspIosX64", project(":foundation:libabilities:ksp"))
    add("kspIosArm64", project(":foundation:libabilities:ksp"))
    add("kspIosSimulatorArm64", project(":foundation:libabilities:ksp"))
}
