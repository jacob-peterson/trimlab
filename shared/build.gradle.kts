plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidKotlinMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
}

kotlin {
    android {
        namespace = "io.github.jacobpeterson.trimlab.shared"
        // Compose 1.13's Android libraries need the 37.1 SDK in every module
        // that depends on them, not only in the app.
        compileSdk {
            version = release(libs.versions.android.compileSdk.get().toInt()) {
                minorApiLevel = libs.versions.android.compileSdkMinor.get().toInt()
            }
        }
        minSdk = libs.versions.android.minSdk.get().toInt()
    }

    // The desktop target gives fast tests on Linux and a Hot Reload window
    // for building the canvas. It is not shipped.
    jvm()

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.tapeline.core)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.compose.ui.test)
        }
        jvmMain.dependencies {
            implementation(libs.kotlinx.coroutines.swing)
        }
    }
}

// Compose Hot Reload comes with the Compose Multiplatform plugin. Run the
// window with ./gradlew :shared:hotRunJvm, or from the IDE's gutter icon.
compose.desktop {
    application {
        mainClass = "io.github.jacobpeterson.trimlab.MainKt"
    }
}
