pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            content {
                includeGroupByRegex(".*google.*")
                includeGroupByRegex(".*android.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven("https://maven.pkg.jetbrains.space/public/p/compose/dev")
    }
}

rootProject.name = "KmpAbilitiesApp"

// ===== App entry =====
include(":androidApp")
include(":shared")

// ===== Foundation 基础层 =====
include(":foundation:logger")
include(":foundation:libabilities:runtime")
include(":foundation:libabilities:ksp")
include(":foundation:libfilament")

// ===== Framework 能力层 =====
include(":framework:abilityapi")
include(":framework:dataability")
include(":framework:cachingability")
include(":framework:decodingability")

// ===== Business 业务层 =====
include(":business:composeexamplepage")
include(":business:nativeexamplepage")
include(":business:filamentgallerypage")
include(":business:exampleservice")
include(":business:exampleprovider")
