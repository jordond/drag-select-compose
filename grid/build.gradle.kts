plugins {
    id("dragselect.library")
}

kotlin {
    android {
        namespace = "com.dragselectcompose.grid"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            api(project(":extensions"))

            implementation(libs.compose.material3)
            implementation(libs.compose.material.icons.core)
        }
    }
}
