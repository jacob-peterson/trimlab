plugins {
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinSerialization) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.room3) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.androidKotlinMultiplatformLibrary) apply false
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.roborazzi) apply false
    alias(libs.plugins.aboutlibraries) apply false
    alias(libs.plugins.spotless)
    alias(libs.plugins.detekt)
}

spotless {
    kotlin {
        target("*/src/**/*.kt", "build-logic/*/src/**/*.kt")
        ktlint(libs.versions.ktlint.get())
    }
    kotlinGradle {
        target("*.gradle.kts", "*/*.gradle.kts", "build-logic/*.gradle.kts", "build-logic/*/*.gradle.kts")
        ktlint(libs.versions.ktlint.get())
    }
}

detekt {
    source.setFrom(fileTree(rootDir) { include("*/src/*/kotlin/**/*.kt", "build-logic/*/src/main/kotlin/**/*.kt") })
    config.setFrom("config/detekt.yml")
    buildUponDefaultConfig = true
    parallel = true
}
