// Android host for :apps:mobile. Holds the Activity, the manifest, and the launcher icon.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvmToolchain(17)
}

android {
    namespace = "com.tszones.kui"
    // Compose 1.13.0 requires API 37.1 or later to compile against.
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "com.tszones.kui"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            // The debug key makes the APK installable. A store build needs a real key.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}

dependencies {
    implementation(project(":core:ui"))
    implementation(project(":apps:mobile"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.foundation)
}
