import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

// App notifications: the NotificationManager port (common) and its platform adapters.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
}

kotlin {
    android {
        namespace = "com.greenrobotdev.lordofthelinks.notification"
        compileSdk = 37
        minSdk = 28
    }

    jvm()

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }
}
