import groovy.json.JsonSlurper
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

// The examples behind the site, the Showcase apps, and the screenshot tests. See CONTRIBUTING.md.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
}

/** Lists every public parameterless composable in the example files, so adding a file is all it takes to add a component. */
@CacheableTask
abstract class GenerateCatalog : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val sources: ConfigurableFileCollection

    /** One file for each screen, with the function that shows it: `Login01.kt` has `Login01()`. */
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val screens: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val output: DirectoryProperty

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val items: ConfigurableFileCollection

    @TaskAction
    fun generate() {
        val example = Regex("""^@Composable\nfun ([A-Z]\w*)\(\)""", RegexOption.MULTILINE)
        val titles = items.files.associate { it.parentFile.name to (JsonSlurper().parse(it) as Map<*, *>)["title"] }
        val groups = sources.files.sortedBy { it.name }.map { file ->
            val names = example.findAll(file.readText().replace("\r\n", "\n")).map { it.groupValues[1] }.toList()
            if (names.isEmpty()) throw GradleException("${file.name} has no example: a public @Composable function without parameters")
            // InputOtp.kt is "Input OTP", as in registry/components/input-otp/item.json. Before that file exists, it is "Input Otp".
            val words = file.nameWithoutExtension.replace(Regex("(?<=[a-z])(?=[A-Z])"), " ")
            val title = titles[words.replace(' ', '-').lowercase()] ?: words
            "    ExampleGroup(\"$title\", \"${file.name}\", listOf(${names.joinToString { "Example(\"$it\") { $it() }" }})),"
        }
        output.file("dev/kui/examples/ExampleGroups.kt").get().asFile.apply { parentFile.mkdirs() }.writeText(
            groups.joinToString("\n", "package dev.kui.examples\n\nval ExampleGroups: List<ExampleGroup> = listOf(\n", "\n)\n"),
        )
        // Login01.kt shows the item login-01.
        val previews = screens.files.map { it.nameWithoutExtension }.sorted().map { name ->
            "    Example(\"${name.replace(Regex("(?<=[a-z])(?=[A-Z0-9])"), "-").lowercase()}\") { dev.kui.previews.$name() },"
        }
        output.file("dev/kui/examples/ScreenPreviews.kt").get().asFile.writeText(
            previews.joinToString("\n", "package dev.kui.examples\n\n/** Every screen of the registry with something in it, by its name there. */\nval ScreenPreviews: List<Example> = listOf(\n", "\n)\n"),
        )
    }
}

val generateCatalog = tasks.register<GenerateCatalog>("generateCatalog") {
    sources.from(fileTree("src/commonMain/kotlin/dev/kui/examples") { include("*.kt"); exclude("Example.kt") })
    items.from(fileTree("../registry/components") { include("*/item.json") })
    screens.from(fileTree("src/commonMain/kotlin/dev/kui/previews") { include("*.kt") })
    output = layout.buildDirectory.dir("generated/catalog")
}

kotlin {
    jvmToolchain(17)

    android {
        namespace = "dev.kui.examples"
        // Compose 1.13.0 requires API 37.1 or later to compile against.
        compileSdk { version = release(37) { minorApiLevel = 2 } }
        minSdk = 24
    }

    jvm()
    iosArm64()
    iosSimulatorArm64()
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName = "kui-examples"
        browser()
        binaries.executable()
    }

    // `preview` is what the pictures and the live version on the site share.
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("preview") {
                withJvm()
                withWasmJs()
            }
        }
    }

    sourceSets {
        commonMain {
            kotlin.srcDir(generateCatalog)
            dependencies {
                implementation(project(":core:ui"))
                implementation(libs.compose.runtime)
                implementation(libs.compose.foundation)
                implementation(libs.compose.ui)
                implementation(libs.compose.animation)
            }
        }
        jvmTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.compose.ui.test)
        }
    }
}

val jvmTestCompilation = kotlin.jvm().compilations.getByName("test")

tasks.named<Test>("jvmTest") {
    inputs.dir("font").withPropertyName("font").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.files(fileTree("screenshots")).withPropertyName("screenshots").withPathSensitivity(PathSensitivity.RELATIVE)
}

tasks.register<Test>("recordScreenshots") {
    group = "verification"
    description = "Replaces the pictures in screenshots/ with the current look of the examples."
    testClassesDirs = jvmTestCompilation.output.classesDirs
    classpath = files(jvmTestCompilation.output.allOutputs, jvmTestCompilation.runtimeDependencyFiles)
    filter { includeTestsMatching("*ScreenshotTest") }
    systemProperty("kui.record", "true")
    outputs.upToDateWhen { false }
}

val renderPictures = tasks.register<JavaExec>("renderPictures") {
    val output = layout.buildDirectory.dir("pictures")
    mainClass = "dev.kui.examples.RenderPicturesKt"
    maxHeapSize = "1g"
    classpath(jvmTestCompilation.output.allOutputs, jvmTestCompilation.runtimeDependencyFiles)
    args(output.get().asFile.path)
    inputs.dir("font").withPropertyName("font").withPathSensitivity(PathSensitivity.RELATIVE)
    inputs.dir("src/commonMain/kotlin").withPropertyName("sources").withPathSensitivity(PathSensitivity.RELATIVE)
    outputs.dir(output)
    outputs.cacheIf { true }
    doFirst { output.get().asFile.deleteRecursively() }
}

tasks.register<JavaExec>("renderScreens") {
    group = "verification"
    description = "Draws every state of every screen into build/screens, or of one: --args=\"build/screens login-01\"."
    mainClass = "dev.kui.examples.RenderScreensKt"
    args("build/screens")
    maxHeapSize = "1g"
    classpath(jvmTestCompilation.output.allOutputs, jvmTestCompilation.runtimeDependencyFiles)
}

tasks.register<JavaExec>("measureDataTable") {
    group = "verification"
    description = "Prints how fast a data table with 10,000 rows opens and scrolls, and its memory."
    mainClass = "dev.kui.examples.MeasureDataTableKt"
    maxHeapSize = "1g"
    classpath(jvmTestCompilation.output.allOutputs, jvmTestCompilation.runtimeDependencyFiles)
}

tasks.register<Sync>("web") {
    group = "build"
    description = "Builds what the documentation site needs: the pictures and the live version of every example."
    into(layout.buildDirectory.dir("web"))
    from(renderPictures) { into("pictures") }
    into("app") {
        from(tasks.named("compileProductionExecutableKotlinWasmJsOptimize")) { exclude("*.map") }
        from(tasks.named("unpackSkikoRuntimeForWasmJs")) { include("skiko.*") }
        from("font/Geist.ttf")
    }
}
