import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile

plugins {
    id("org.jetbrains.kotlin.jvm") apply false
    id("org.jetbrains.kotlin.android") apply false
    id("org.jetbrains.kotlin.plugin.compose") apply false
    id("org.jetbrains.compose") apply false
    id("com.android.application") apply false
    id("com.android.library") apply false
}

@Suppress("UNCHECKED_CAST")
val row = gradle.extra["row"] as Map<String, String>

@Suppress("UNCHECKED_CAST")
val items = gradle.extra["items"] as List<Map<String, Any>>
val byName = items.associateBy { it["name"] as String }
val compose = row.getValue("version")
val versions = gradle.extra["versions"] as List<*>
val registryDir = file("../../registry")
val testDir = file("../../core/ui/src")

fun list(item: Map<String, Any>, key: String) = (item[key] as? List<*>).orEmpty()

/** An item and everything that `kui add` brings along with it. */
fun closure(name: String): Set<String> =
    list(byName[name].orEmpty(), "registryDependencies").flatMap { closure(it as String) }.toSet() + name

/** Single icons, which screens use, are made by the build of the registry. The examples have the same files. */
fun sourcesOf(name: String): List<File> {
    val item = byName[name]
    if (item != null) return list(item, "files").map { registryDir.resolve((it as Map<*, *>)["path"] as String) }
    check(name.startsWith("icon/")) { "There is no item $name" }
    val property = name.removePrefix("icon/").split("-").joinToString("") { it.replaceFirstChar(Char::uppercase) }
    val source = rootProject.file("../../examples/src/commonMain/kotlin/dev/kui/components/icon/$property.kt")
    check(source.exists()) { "$source is missing" }
    return listOf(source)
}

/** The files of these items, and no others, so that a missing entry in `registryDependencies` is an error. */
fun Project.itemSources(task: String, names: Set<String>) = tasks.register<Sync>(task) {
    from(names.flatMap(::sourcesOf))
    into(layout.buildDirectory.dir(task))
}

/** `compiled` runs only when everything before it worked. Its file is what report.ts looks for. */
fun Project.markCompiled(vararg after: String) = tasks.register("compiled") {
    val marker = layout.buildDirectory.file("compiled")
    dependsOn(*after)
    outputs.file(marker)
    doLast { marker.get().asFile.writeText("") }
}

/** Items that need a newer Compose than this one, by the directory of their package. */
val tooNew = items.filter { versions.indexOf(it["minCompose"] ?: versions.last()) > versions.indexOf(compose) }
    .map { (it["name"] as String).replace("-", "") }

/** Tests of the components in [pattern], with the other components that they use. */
fun Project.testSources(pattern: String, main: Set<String>) {
    val tests = testDir.resolve("commonTest/kotlin")
    val own = main.map { it.replace("-", "") }
    val used = fileTree(tests) { include(pattern) }.associateWith { file ->
        Regex("import dev\\.kui\\.components\\.(\\w+)").findAll(file.readText()).map { it.groupValues[1] }.toSet()
    }.filterValues { imports -> imports.none { it in tooNew && it !in own } }
    val directories = used.values.flatten().toSet()
    val others = byName.keys.filter { it.replace("-", "") in directories }.flatMap { closure(it) }.toSet() + "theme" - main
    val minor = compose.split(".")[1].toInt()
    val copy = tasks.register<Sync>("testSources") {
        from(tests) {
            // Every helper, so that a new one needs no change here.
            include("dev/kui/*.kt")
            if (minor < 10) exclude("dev/kui/TestBack.kt") // It needs navigationevent, see below.
            include(used.keys.map { it.relativeTo(tests).invariantSeparatorsPath })
            includeEmptyDirs = false
        }
        // Not the tests in there. They use what is internal in the newest Compose.
        from(testDir.resolve("jvmTest/kotlin")) { include("dev/kui/*.kt") }
        // This is one platform, so there is nothing to expect: jvmTest has it.
        filter { if (it.startsWith("expect ")) "" else it.removePrefix("actual ") }
        // Before Compose 1.11 there is no `v2` of runComposeUiTest.
        if (minor < 11) {
            from(rootProject.file("RunComposeUiTest.kt"))
            filter { it.replace("androidx.compose.ui.test.v2.", "dev.kui.") }
        }
        // Before Compose 1.12 a desktop window sends Escape to popups through an internal copy of this local.
        if (minor < 12) filter {
            it.replace(
                "import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner",
                "import androidx.compose.ui.platform.LocalInternalNavigationEventDispatcherOwner as LocalNavigationEventDispatcherOwner",
            )
        }
        into(layout.buildDirectory.dir("itemTests"))
    }
    extensions.getByType<SourceSetContainer>()["test"].java.srcDirs(copy, itemSources("otherItems", others))
    // Back in a dialog is tested with this library, which Compose has used since 1.10.
    val navigationEvent = when {
        minor < 10 -> null
        minor < 12 -> "1.0.0"
        else -> "1.1.0"
    }
    if (minor < 12) tasks.named<KotlinCompile>("compileTestKotlin") {
        // Lets the tests use what is internal in Compose UI.
        friendPaths.from(configurations["testCompileClasspath"].filter { it.name.startsWith("ui-desktop") })
    }
    dependencies {
        if (navigationEvent != null) {
            "testImplementation"("org.jetbrains.androidx.navigationevent:navigationevent-compose:$navigationEvent")
        }
        "testImplementation"(kotlin("test"))
        "testImplementation"("org.jetbrains.compose.ui:ui-test:$compose")
        if (minor < 11) "testImplementation"("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
        "testImplementation"(org.jetbrains.compose.ComposePlugin.Dependencies(project).desktop.currentOs)
    }
    tasks.withType<Test>().configureEach { failOnNoDiscoveredTestsIfPossible() }
}

fun Test.failOnNoDiscoveredTestsIfPossible() {
    // Gradle 9 fails a test task that has sources and no tests, such as the helpers alone.
    javaClass.methods.find { it.name == "getFailOnNoDiscoveredTests" }?.let {
        @Suppress("UNCHECKED_CAST")
        (it.invoke(this) as Property<Boolean>).set(false)
    }
}

fun setCompileSdk(android: Any) {
    val (api, minorApi) = "${row["androidCompileSdk"]}.0".split(".")
    android.withGroovyBuilder {
        setProperty("compileSdk", api.toInt())
        if (minorApi != "0") setProperty("compileSdkMinor", minorApi.toInt())
    }
}

subprojects {
    if (parent == rootProject) return@subprojects
    val item = byName[name]

    if (parent!!.name == "jvm") {
        apply(plugin = "org.jetbrains.kotlin.jvm")
        apply(plugin = "org.jetbrains.kotlin.plugin.compose")
        apply(plugin = "org.jetbrains.compose")
        dependencies { "api"("org.jetbrains.compose.foundation:foundation:$compose") }
        // Nothing else may bring along a newer Compose than the one to test.
        configurations.configureEach {
            resolutionStrategy.eachDependency {
                if (requested.group.startsWith("org.jetbrains.compose.")) useVersion(compose)
            }
        }
        if (item == null) {
            // The tests that look at several components side by side.
            testSources("dev/kui/components/*.kt", main = emptySet())
        } else {
            val main = closure(name)
            extensions.getByType<SourceSetContainer>()["main"].java.srcDir(itemSources("item", main))
            testSources(if (name == "theme") "dev/kui/theme/*.kt" else "dev/kui/components/${name.replace("-", "")}/*.kt", main)
        }
        markCompiled(if (item == null) "compileTestKotlin" else "compileKotlin")
    } else if (item == null) {
        // Checking what Compose requires of compileSdk and the Android Gradle Plugin takes an app.
        apply(plugin = "com.android.application")
        extensions.configure<ApplicationExtension>("android") {
            namespace = "dev.kui.compat.app"
            setCompileSdk(this)
            defaultConfig { minSdk = 24 }
        }
        dependencies { "implementation"("androidx.compose.foundation:foundation:${row["androidxVersion"]}") }
    } else {
        apply(plugin = "com.android.library")
        apply(plugin = "org.jetbrains.kotlin.android")
        apply(plugin = "org.jetbrains.kotlin.plugin.compose")
        val sources = itemSources("item", closure(name))
        extensions.configure<LibraryExtension>("android") {
            namespace = "dev.kui.compat.item" + name.replace("-", "")
            setCompileSdk(this)
            defaultConfig { minSdk = 24 }
            buildFeatures { compose = true }
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_17
                targetCompatibility = JavaVersion.VERSION_17
            }
            sourceSets.getByName("main").kotlin.srcDir(layout.buildDirectory.dir("item").get().asFile)
        }
        dependencies { "api"("androidx.compose.foundation:foundation:${row["androidxVersion"]}") }
        tasks.withType<KotlinJvmCompile>().configureEach { dependsOn(sources) }
        markCompiled("compileDebugKotlin", ":android:together:checkDebugAarMetadata")
    }
    tasks.withType<KotlinJvmCompile>().configureEach { compilerOptions.jvmTarget.set(JvmTarget.JVM_17) }
}
