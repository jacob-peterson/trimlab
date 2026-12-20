import com.android.build.api.dsl.KotlinMultiplatformAndroidLibraryExtension
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.plugins.ExtensionAware
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension

class KotlinMultiplatformLibraryConventionPlugin : Plugin<Project> {
    override fun apply(target: Project) =
        with(target) {
            pluginManager.apply("org.jetbrains.kotlin.multiplatform")
            pluginManager.apply("com.android.kotlin.multiplatform.library")

            val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")

            fun version(alias: String) =
                libs
                    .findVersion(alias)
                    .get()
                    .requiredVersion
                    .toInt()

            extensions.configure<KotlinMultiplatformExtension> {
                compilerOptions {
                    allWarningsAsErrors.set(true)
                }

                (this as ExtensionAware).extensions.configure<KotlinMultiplatformAndroidLibraryExtension>("android") {
                    namespace = "io.github.jacobpeterson.trimlab.${project.name}"
                    compileSdk {
                        version =
                            release(version("android-compileSdk")) {
                                minorApiLevel = version("android-compileSdkMinor")
                            }
                    }
                    minSdk = version("android-minSdk")
                    withHostTest {
                        isIncludeAndroidResources = true
                    }
                }

                jvm()
                iosArm64()
                iosSimulatorArm64()

                sourceSets.getByName("commonTest").dependencies {
                    implementation(libs.findLibrary("kotlin-test").get())
                }
            }
        }
}
