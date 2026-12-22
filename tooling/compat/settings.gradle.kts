// Compiles and tests every registry item on its own, with an older Compose. See README.md.

pluginManagement {
    @Suppress("UNCHECKED_CAST")
    val registry = groovy.json.JsonSlurper().parse(settingsDir.resolve("../../registry/registry.json")) as Map<String, Any>

    @Suppress("UNCHECKED_CAST")
    val versions = registry["composeVersions"] as List<Map<String, String>>
    val wanted = providers.gradleProperty("compose").orNull ?: versions.first()["version"]
    val row = versions.find { it["version"] == wanted } ?: error("No Compose $wanted in composeVersions of registry.json")
    gradle.extra["row"] = row
    gradle.extra["versions"] = versions.map { it["version"] }
    gradle.extra["items"] = registry["items"]

    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
    plugins {
        id("org.jetbrains.kotlin.jvm") version row.getValue("kotlin")
        id("org.jetbrains.kotlin.android") version row.getValue("kotlin")
        id("org.jetbrains.kotlin.plugin.compose") version row.getValue("kotlin")
        id("org.jetbrains.compose") version row.getValue("version")
        id("com.android.application") version row.getValue("androidGradlePlugin")
        id("com.android.library") version row.getValue("androidGradlePlugin")
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "kui-compat"

@Suppress("UNCHECKED_CAST")
val items = gradle.extra["items"] as List<Map<String, Any>>
val names = items.map { it["name"] as String }
for (path in names.flatMap { listOf(":jvm:$it", ":android:$it") } + ":jvm:together" + ":android:together") {
    include(path)
    // The projects have no files of their own, but Gradle wants their directories to exist.
    project(path).projectDir = settingsDir.resolve("build/projects" + path.replace(":", "/")).apply { mkdirs() }
}
for (parent in listOf(":jvm", ":android")) project(parent).projectDir = settingsDir.resolve("build/projects" + parent.replace(":", "/"))
