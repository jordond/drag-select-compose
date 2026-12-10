import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("dragselect.spotless")
    alias(libs.plugins.multiplatform)
    kotlin("native.cocoapods")
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose)
    alias(libs.plugins.compose.compiler)
}

kotlin {
    applyDefaultHierarchyTemplate()

    android {
        compileSdk {
            version =
                release(
                    libs.versions.sdk.compile
                        .get()
                        .toInt(),
                ) {
                    minorApiLevel =
                        libs.versions.sdk.minor.api
                            .get()
                            .toInt()
                }
        }
        namespace = "com.dragselectcompose.demo"
        minSdk =
            libs.versions.sdk.min
                .get()
                .toInt()

        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_11)
        }
    }

    jvm()
    iosArm64()
    iosSimulatorArm64()
    js {
        browser()
        binaries.executable()
    }

    cocoapods {
        version = "1.0.0"
        summary = "Some description for the Shared Module"
        homepage = "Link to the Shared Module homepage"
        ios.deploymentTarget = "14.1"
        podfile = project.file("../iosApp/Podfile")
        framework {
            baseName = "shared"
            isStatic = true
        }
    }

    sourceSets {
        all {
            languageSettings.optIn("androidx.compose.material3.ExperimentalMaterial3Api")
        }

        commonMain.dependencies {
            implementation(project(":dragselect"))

            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.material.icons.extended)

            implementation(libs.bundles.coil)
        }

        androidMain.dependencies {
            api(libs.bundles.androidx.app)
            implementation(libs.ktor.android)
        }

        iosMain.dependencies {
            implementation(libs.ktor.darwin)
        }

        jvmMain.dependencies {
            implementation(libs.compose.ui.tooling.preview)
            implementation(libs.ktor.java)
        }
    }
}
