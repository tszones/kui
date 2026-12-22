import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
}

kotlin {
    jvmToolchain(17)
}

dependencies {
    implementation(project(":core:ui"))
    implementation(project(":examples"))
    implementation(libs.compose.runtime)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.compose.animation)
    testImplementation(kotlin("test"))
}

// The app has the version of the CLI, like the Android app. Installers take numbers only, so 1.2.0-beta.1 is 1.2.0.
val showcaseVersion = providers.fileContents(rootProject.layout.projectDirectory.file("tooling/cli/package.json")).asText
    .map { Regex(""""version":\s*"([^"-]+)""").find(it)!!.groupValues[1] }.get()

tasks.processResources {
    val version = providers.fileContents(rootProject.layout.projectDirectory.file("tooling/cli/package.json")).asText
        .map { Regex(""""version":\s*"([^"]+)"""").find(it)!!.groupValues[1] }
    inputs.property("version", version)
    filesMatching("version.txt") { expand("version" to version.get()) }
}

compose.desktop {
    application {
        mainClass = "dev.kui.showcase.MainKt"
        // The title bar calls the system, and Java 24 and newer warn about that without this.
        jvmArgs("--enable-native-access=ALL-UNNAMED")
        // Without the slow compiler, the app starts and scrolls with a third less work, and takes 60 MB less memory.
        jvmArgs("-XX:TieredStopAtLevel=1")
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "Kui Showcase"
            packageVersion = showcaseVersion
            description = "The components of Kui, for Compose Multiplatform"
            vendor = "Kui"
            copyright = "Copyright 2026 Kui contributors, MIT License"
            linux { iconFile = file("icons/icon.png") }
            windows { iconFile = file("icons/icon.ico") }
            // The packager refuses a version that starts with 0 on macOS. The Release workflow puts the real one in.
            macOS {
                packageVersion = showcaseVersion.takeUnless { it.startsWith("0.") } ?: "1.0.0"
                bundleID = "com.tszones.kui.showcase"
                iconFile = file("icons/icon.icns")
            }
        }
    }
}
