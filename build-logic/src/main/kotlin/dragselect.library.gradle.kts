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
    applyDefaultHierarchyTemplate()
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
            implementation(libs.findLibrary("compose-ui-test").get())
        }
    }
}

// The libraries have no Compose UI tests and no js/wasmJs executable, which this check (CMP-4906) requires.
tasks.matching { it.name.startsWith("checkComposeUiTestConfigurationFor") }.configureEach {
    enabled = false
}

dokka {
    dokkaSourceSets.configureEach {
        includes.from("Module.md")
    }
}
