plugins {
    id("trimlab.kotlin.multiplatform.library")
}

kotlin {
    sourceSets {
        commonMain.dependencies {
            api(libs.tapeline.core)
        }
    }
}
