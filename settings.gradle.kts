rootProject.name = "TrimLab"

enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    includeBuild("build-logic")
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

// Until Tapeline 0.1.0 is on Maven Central, build against a checkout of
// github.com/jacob-peterson/tapeline in a sibling folder. Gradle swaps the
// io.github.jacob-peterson:tapeline-* coordinates for its projects, so a change
// there shows up here with no publishing.
if (file("../tapeline").isDirectory) {
    includeBuild("../tapeline")
}

// iosApp is an Xcode project, not a Gradle module: its build phase runs
// :shared:embedAndSignAppleFrameworkForXcode.
include(":model", ":layout", ":scene", ":editor", ":data", ":shared", ":androidApp")
