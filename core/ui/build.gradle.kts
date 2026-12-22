import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

// Development module for Kui components.
// Not a library users should depend on. Distribution copies live under /registry.
plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.android.kotlin.multiplatform.library)
}

kotlin {
    jvmToolchain(17)

    android {
        namespace = "dev.kui"
        // Compose 1.13.0 requires API 37.1 or later to compile against.
        compileSdk { version = release(37) { minorApiLevel = 2 } }
        minSdk = 24

        // Runs commonTest on a device: connectedAndroidDeviceTest.
        withDeviceTestBuilder { sourceSetTreeName = "test" }.configure {
            instrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        }
    }

    jvm()
    iosArm64()
    iosSimulatorArm64()
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs { browser() }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.animation)
        }

        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.compose.ui.test)
            implementation(libs.navigationevent.compose)
        }

        getByName("androidDeviceTest").dependencies {
            implementation(libs.androidx.test.runner)
            // The activity that runComposeUiTest opens.
            implementation(libs.androidx.compose.ui.test.manifest)
        }

        jvmTest.dependencies {
            implementation(libs.compose.ui)
            implementation(libs.compose.foundation)
        }
    }
}

// Compose 1.13.0 leaves the output of this task unset, which fails the device test build. There are no resources here.
tasks.matching { it.name == "copyAndroidDeviceTestComposeResourcesToAndroidAssets" }.configureEach { enabled = false }

// Everything the window lab needs, to run it with other versions of Java and on other systems:
//   java -cp "core/ui/build/window-lab/*" dev.kui.components.window.WindowLabKt <directory for pictures>
val windowLabClasses = tasks.register<Jar>("windowLabClasses") {
    archiveFileName = "window-lab.jar"
    destinationDirectory = layout.buildDirectory.dir("tmp/window-lab")
    val compilations = kotlin.jvm().compilations
    from(compilations.getByName("main").output.allOutputs, compilations.getByName("test").output.allOutputs)
}
tasks.register<Sync>("windowLab") {
    from(windowLabClasses)
    from(kotlin.jvm().compilations.getByName("test").runtimeDependencyFiles.filter { it.extension == "jar" })
    into(layout.buildDirectory.dir("window-lab"))
    // Libraries of different groups can have the same file name.
    eachFile { path = "${file.parentFile.name}-$name" }
}
