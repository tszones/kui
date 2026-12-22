// Development module for Kui components.
// Not a library users should depend on. Distribution copies live under /registry.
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
        // Compose 1.13.0 requires API 37.1 or later to compile against.
        compileSdk { version = release(37) { minorApiLevel = 2 } }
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
            implementation(libs.compose.ui.test)
        }

        jvmTest.dependencies {
            implementation(libs.compose.ui)
            implementation(libs.compose.foundation)
        }
    }
}
