plugins {
    id("trimlab.kotlin.multiplatform.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.model)
        }
    }
}

tasks.named<Test>("jvmTest") {
    inputs.dir("brands").withPathSensitivity(PathSensitivity.RELATIVE)
}
