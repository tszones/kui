plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

// The version of the app. The release workflow reads this line to name the files it uploads.
val appVersion = "0.1.0"

kotlin {
    jvmToolchain(17)
    androidTarget()
    jvm("desktop")

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.animation)
        }
        androidMain.dependencies { implementation(libs.androidx.activity.compose) }
        val desktopMain by getting {
            dependencies { implementation(compose.desktop.currentOs) }
        }
    }
}

android {
    namespace = "dev.kui.starter"
    compileSdk = 35
    defaultConfig {
        applicationId = "dev.kui.starter"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = appVersion
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

compose.desktop {
    application {
        mainClass = "dev.kui.starter.MainKt"
        nativeDistributions {
            packageName = "KuiStarter"
            packageVersion = appVersion
            description = "An app that starts with Kui"
        }
    }
}
