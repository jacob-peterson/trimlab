plugins {
    id("trimlab.kotlin.multiplatform.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(projects.layout)
        }
    }
}
