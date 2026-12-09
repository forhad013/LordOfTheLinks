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

    listOf(iosArm64(), iosSimulatorArm64()).forEach {
        it.binaries.framework {
            baseName = "notification"
            isStatic = true
        }
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }
}
