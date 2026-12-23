plugins {
    id("trimlab.kotlin.multiplatform.library")
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.roborazzi)
    alias(libs.plugins.aboutlibraries)
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    android {
        androidResources {
            enable = true
        }
    }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { target ->
        target.binaries.framework {
            baseName = "Shared"
            isStatic = true
            export(projects.measure)
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(projects.editor)
            api(projects.data)
            implementation(libs.tapeline.compose)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.ui)
            implementation(libs.compose.material3)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.ui.tooling.preview)
            implementation(libs.androidx.lifecycle.viewmodel)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.androidx.navigationevent.compose)
            implementation(libs.aboutlibraries.compose.m3)
        }
        commonTest.dependencies {
            implementation(libs.compose.ui.test)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
        getByName("androidHostTest").dependencies {
            implementation(libs.robolectric)
            implementation(libs.androidx.compose.ui.test.manifest)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.arcore)
            implementation(libs.mlkit.subject.segmentation)
            implementation(libs.sceneview.ar)
        }
        iosMain.dependencies {
            api(projects.measure)
        }
        jvmMain.dependencies {
            implementation(libs.kotlinx.coroutines.swing)
        }
        jvmTest.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.roborazzi.compose.desktop)
        }
    }
}

compose.desktop {
    application {
        mainClass = "io.github.jacobpeterson.trimlab.MainKt"
    }
}

aboutLibraries {
    collect {
        configPath = rootProject.file("config/aboutlibraries")
        includePlatform = false
        filterVariants.addAll(
            "android",
            "metadataCommonMain",
            "metadataNativeMain",
            "metadataAppleMain",
            "metadataIosMain",
        )
    }
    export {
        outputFile = file("src/commonMain/composeResources/files/aboutlibraries.json")
        prettyPrint = true
    }
}

compose.resources {
    packageOfResClass = "io.github.jacobpeterson.trimlab.ui.resources"
}

val jvmTest = tasks.named<Test>("jvmTest") { filter { excludeTestsMatching("*ReadmeGif") } }

val recordReadmeGif =
    tasks.register<Test>("recordReadmeGif") {
        description = "Renders the frames of the README GIF into build/readme-gif."
        testClassesDirs = files(jvmTest.map { it.testClassesDirs })
        classpath = files(jvmTest.map { it.classpath })
        filter { includeTestsMatching("*ReadmeGif") }
        outputs.upToDateWhen { false }
    }

tasks.register<Exec>("readmeGif") {
    description = "Encodes the README GIF with ffmpeg."
    dependsOn(recordReadmeGif)
    commandLine(
        "ffmpeg",
        "-loglevel",
        "error",
        "-y",
        "-framerate",
        "20",
        "-i",
        "build/readme-gif/frame-%04d.png",
        "-vf",
        "scale=360:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=128:stats_mode=diff[p];" +
            "[b][p]paletteuse=dither=bayer:bayer_scale=4:diff_mode=rectangle",
        "-loop",
        "0",
        rootProject.file("docs/media/panel-trims-and-cut-list.gif").path,
    )
}
