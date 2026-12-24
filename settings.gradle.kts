pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        mavenCentral()

        maven("https://maven.pkg.jetbrains.space/public/p/compose/dev")
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://maven.pkg.jetbrains.space/public/p/compose/dev")
        maven("https://maven.pkg.jetbrains.space/public/p/androidx-compose/maven")
    }
}

rootProject.name = "LinkLibrary"
include(":app:androidApp")
include(":app:desktopApp")
include(":app:iosApp")
include(":app")
include(":database")
include(":core:design")
include(":core:utils")
include(":core:model")
include(":core:ai")
include(":core:testing")
include(":core:notification")
include(":bookmarks")
include(":settings")
//include(":konsistTest")

// Convention plugins (composite build)
includeBuild("build-logic")