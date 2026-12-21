// Development module for Kotlin UI components.
// Not a library users should depend on. Distribution copies live under /registry.
// This script has not been synced or compiled.
// The `android { }` block matches the v0.1 design note for AGP 9.4.1 and may
// need to become `androidLibrary { }` after the first real sync.

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
}

kotlin {
    jvmToolchain(17)

    android {
        namespace = "dev.kui"
        compileSdk = 36
        minSdk = 24
    }

    jvm()
    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.animation)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }
}
