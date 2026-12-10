plugins {
    id("dragselect.library")
}

kotlin {
    android {
        namespace = "com.dragselectcompose"
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":core"))
            api(project(":extensions"))
            api(project(":grid"))
        }
    }
}
