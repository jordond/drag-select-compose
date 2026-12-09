plugins {
    id("dragselect.library")
}

kotlin {
    android {
        namespace = "com.dragselectcompose.extensions"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
        }
    }
}
