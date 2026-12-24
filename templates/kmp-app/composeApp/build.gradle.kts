import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

// The version of the app. The release workflow reads this line to name the files it uploads.
val appVersion = "0.1.0"

version = appVersion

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
            vendor = "Kui Starter"
            copyright = "Copyright (c) 2026 Kui Starter"
            // Compose 1.10.1 has no Tar.Gz target; Deb, Msi, and Dmg cover Linux, Windows, and macOS.
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            // The Compose plugin links java.base, java.desktop, java.logging, and jdk.crypto.ec.
            // Add what the desktop runtime needs: jlink links only the modules listed here.
            modules(
                "java.naming",
                "java.prefs",
                "java.sql",
                "java.xml",
                "jdk.unsupported",
                "jdk.zipfs",
                "jdk.charsets",
            )
            macOS {
                // Compose rejects a macOS bundle version with a zero major component, so 0.1.0 uses
                // 1.0.0 inside the app bundle. The release files and every other package use appVersion.
                packageVersion = "1.0.0"
                packageBuildVersion = "1.0.0"
                bundleID = "dev.kui.starter"
                minimumSystemVersion = "11.0"
                dockName = "Kui Starter"
                appCategory = "public.app-category.productivity"
            }
            windows {
                menuGroup = "Kui Starter"
                // Change this UUID when you rename the app, so Windows treats it as a new product.
                upgradeUuid = "35b381ee-5789-4560-ac24-f7333843528f"
                shortcut = true
                perUserInstall = true
            }
            linux {
                packageName = "kui-starter"
                menuGroup = "Utility"
                shortcut = true
                appCategory = "Utility"
                appRelease = "1"
                debMaintainer = "maintainer@example.com"
            }
        }
    }
}
