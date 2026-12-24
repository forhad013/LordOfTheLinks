// On-device AI. Android only for now; other targets bind UnsupportedAiModelManager.
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
}

kotlin {
    android {
        namespace = "com.greenrobotdev.lordofthelinks.ai"
        compileSdk = 37
        minSdk = 28
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core:model"))
        }
        androidMain.dependencies {
            implementation(libs.litertlm.android)
        }
    }
}
