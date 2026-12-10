plugins {
    id("dragselect.library")
    alias(libs.plugins.poko)
}

kotlin {
    android {
        namespace = "com.dragselectcompose.core"
    }

    sourceSets {
        // Runs the state restoration tests against the real Android saved state, under Robolectric.
        getByName("androidHostTest").dependencies {
            implementation(libs.compose.ui.test)
            implementation(libs.androidx.compose.ui.test.manifest)
            implementation(libs.robolectric)
        }
    }
}
