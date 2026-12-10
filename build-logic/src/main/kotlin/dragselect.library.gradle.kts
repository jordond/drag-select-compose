import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.dokka")
    id("com.vanniktech.maven.publish")
    id("dragselect.spotless")
}

val libs: VersionCatalog = the<VersionCatalogsExtension>().named("libs")

@OptIn(ExperimentalAbiValidation::class)
kotlin {
    // Compose UI tests (runComposeUiTest) need Robolectric on Android, so they live in a source set
    // shared by every other target; commonTest holds only the platform-agnostic unit tests.
    applyDefaultHierarchyTemplate {
        common {
            group("nonAndroid") {
                withJvm()
                withJs()
                withWasmJs()
                withNative()
            }
        }
    }
    explicitApi()

    abiValidation {
        filters {
            exclude {
                annotatedWith.add("com.dragselectcompose.core.InternalDragSelectApi")
                byNames.add("**.ComposableSingletons.**")
            }
        }
    }

    compilerOptions {
        optIn.add("com.dragselectcompose.core.InternalDragSelectApi")
    }

    android {
        compileSdk {
            version =
                release(
                    libs
                        .findVersion("sdk-compile")
                        .get()
                        .requiredVersion
                        .toInt(),
                ) {
                    minorApiLevel =
                        libs
                            .findVersion("sdk-minor-api")
                            .get()
                            .requiredVersion
                            .toInt()
                }
        }
        minSdk =
            libs
                .findVersion("sdk-min")
                .get()
                .requiredVersion
                .toInt()

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }

        withHostTest {
            isIncludeAndroidResources = true
        }
    }

    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    js {
        browser()
    }

    wasmJs {
        browser()
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.findLibrary("compose-runtime").get())
            implementation(libs.findLibrary("compose-foundation").get())
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.findLibrary("kotlinx-coroutines-test").get())
            implementation(libs.findLibrary("kotest-assertions").get())
            implementation(libs.findLibrary("turbine").get())
        }
        getByName("nonAndroidTest").dependencies {
            implementation(libs.findLibrary("compose-ui-test").get())
        }
    }
}

// Compose UI tests run on js/wasmJs, but this check (CMP-4906) demands a js/wasmJs executable
// binary, which a library does not have. The tests run fine without it, so keep it disabled.
tasks.matching { it.name.startsWith("checkComposeUiTestConfigurationFor") }.configureEach {
    enabled = false
}

dokka {
    dokkaSourceSets.configureEach {
        includes.from("Module.md")
    }
}
