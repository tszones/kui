// Android host for :apps:mobile. Holds the Activity, the manifest, and the launcher icon.
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvmToolchain(17)
}

// The app has the version of the CLI. The release check overrides it to build an older app.
val showcaseVersion = providers.gradleProperty("showcaseVersion").orElse(
    providers.fileContents(rootProject.layout.projectDirectory.file("tooling/cli/package.json")).asText
        .map { Regex(""""version":\s*"([^"]+)"""").find(it)!!.groupValues[1] },
)

// Only the Release workflow has the key. Everywhere else the debug key signs the release build.
val releaseKeystore = providers.environmentVariable("ANDROID_KEYSTORE").orNull?.takeIf { it.isNotEmpty() }

android {
    namespace = "com.tszones.kui"
    // Compose 1.13.0 requires API 37.1 or later to compile against.
    compileSdk { version = release(37) { minorApiLevel = 2 } }

    defaultConfig {
        applicationId = "com.tszones.kui"
        minSdk = 24
        targetSdk = 36
        versionName = showcaseVersion.get()
        // 1.2.3 is 10203. Android installs an update only when this number is higher.
        versionCode = showcaseVersion.get().substringBefore('-').split('.')
            .fold(0) { code, part -> code * 100 + part.toInt() }
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                val secret = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").get()
                storeFile = file(releaseKeystore)
                storePassword = secret
                keyAlias = "kui"
                keyPassword = secret
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.getByName(if (releaseKeystore != null) "release" else "debug")
        }
    }
}

dependencies {
    implementation(project(":core:ui"))
    implementation(project(":apps:mobile"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.foundation)
}
