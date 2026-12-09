import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    alias(libs.plugins.convention.kmp.library)
}

kotlin {
    android {
        namespace = "com.greenrobotdev.lordofthelinks.utils"
        compileSdk = 37
        minSdk = 28 // same as app/androidApp
    }

    jvm("desktop")

    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach {
        it.binaries.framework {
            baseName = "utils"
            isStatic = true
        }
    }

    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        val commonMain by getting {
            dependencies {
                // Compose
                implementation(compose.runtime)

                // KotlinX Coroutines
                implementation(libs.kotlinx.coroutines.core)

                // Multiplatform Settings - base library (common code)
                api(libs.multiplatform.settings) // Settings is in ThemePreferenceManager's constructor
                implementation(libs.multiplatform.settings.coroutines)

                // Note: Molecule runtime is platform-specific and added to androidMain, desktopMain, iosMain
                // It is not available for WASM
            }
        }

        val androidMain by getting {
            dependencies {
                // AndroidX Lifecycle ViewModel for Android
                implementation(libs.androidx.lifecycle.viewmodel.ktx)
                // Molecule Runtime for Android
                implementation(libs.molecule.runtime)
                // Multiplatform Settings - ensure Android implementation is available
                implementation(libs.multiplatform.settings)
            }
        }

        val desktopMain by getting {
            dependencies {
                // Multiplatform ViewModel, so screens' viewModel { } works on desktop/JVM like on Android
                api(libs.jetbrains.lifecycle.viewmodel)
                // Molecule Runtime for Desktop
                implementation(libs.molecule.runtime)
            }
        }

        val iosMain by creating {
            dependsOn(commonMain)
            dependencies {
                // Multiplatform ViewModel, so screens' viewModel { } works on iOS like on desktop
                api(libs.jetbrains.lifecycle.viewmodel)
                // Molecule Runtime for iOS
                implementation(libs.molecule.runtime)
            }
        }

        val iosArm64Main by getting { dependsOn(iosMain) }
        val iosSimulatorArm64Main by getting { dependsOn(iosMain) }

        val wasmJsMain by getting {
            dependencies {
                // Note: Molecule runtime not available for WASM
                // WASM targets cannot use MoleculeViewModel
                // Multiplatform Settings not yet available for WASM
            }
        }
    }
}

// Note: AGP 9 uses android {} inside kotlin {} block for shared modules
// Traditional android {} block only used in separate Android app entry point modules

