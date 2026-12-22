// Draws every icon with Compose and compares it with the browser. Run it with compare.ts.

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
    versionCatalogs { create("libs") { from(files("../../../gradle/libs.versions.toml")) } }
}

rootProject.name = "kui-icons-compare"
