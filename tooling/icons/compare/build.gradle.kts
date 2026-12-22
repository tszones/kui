plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose.multiplatform)
    application
}

kotlin {
    jvmToolchain(17)
    sourceSets.main {
        kotlin.setSrcDirs(listOf("src", "build/icons"))
        kotlin.srcDir("../../../core/ui/src/commonMain/kotlin")
        kotlin.include("*.kt", "dev/kui/theme/**", "dev/kui/components/icon/**")
    }
}

dependencies {
    implementation(libs.compose.foundation)
    implementation(compose.desktop.currentOs)
}

application { mainClass = "CompareKt" }

tasks.named<JavaExec>("run") {
    args(providers.gradleProperty("result").get(), providers.gradleProperty("columns").get())
}
