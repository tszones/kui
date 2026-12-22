// Compiles and tests every registry item on its own, with an older Compose. See README.md.

pluginManagement {
    val registryDir = settingsDir.resolve("../../registry")

    @Suppress("UNCHECKED_CAST")
    fun read(file: File) = groovy.json.JsonSlurper().parse(file) as Map<String, Any>

    @Suppress("UNCHECKED_CAST")
    val versions = read(registryDir.resolve("registry.json"))["composeVersions"] as List<Map<String, String>>
    val wanted = providers.gradleProperty("compose").orNull ?: versions.first()["version"]
    val row = versions.find { it["version"] == wanted } ?: error("No Compose $wanted in composeVersions of registry.json")
    gradle.extra["row"] = row
    gradle.extra["versions"] = versions.map { it["version"] }
    gradle.extra["items"] = (listOf("components", "screens").flatMap { registryDir.resolve(it).listFiles().orEmpty().sorted() } + registryDir.resolve("theme"))
        .map { it.resolve("item.json") }.filter { it.exists() }.map(::read)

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
val desktopOnly = items.filter { it["sourceSet"] == "desktop" }.map { it["name"] as String }
for (path in names.map { ":jvm:$it" } + (names - desktopOnly).map { ":android:$it" } + ":jvm:together" + ":android:together") {
    include(path)
    // The projects have no files of their own, but Gradle wants their directories to exist.
    project(path).projectDir = settingsDir.resolve("build/projects" + path.replace(":", "/")).apply { mkdirs() }
}
for (parent in listOf(":jvm", ":android")) project(parent).projectDir = settingsDir.resolve("build/projects" + parent.replace(":", "/"))
