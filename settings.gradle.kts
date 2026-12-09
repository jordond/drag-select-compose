pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    @Suppress("UnstableApiUsage")
    repositories {
        google()
        mavenCentral()
    }
}

plugins {
    id("com.gradle.develocity") version "4.6.2"
}

develocity {
    buildScan {
        publishing.onlyIf { context ->
            context.buildResult.failures.isNotEmpty() && !System.getenv("CI").isNullOrEmpty()
        }
    }
}

rootProject.name = "DragSelectCompose"

include(
    ":demo:kmm:shared",
    ":demo:kmm:desktopApp",
    ":demo:kmm:androidApp",
)

include(
    ":dragselect",
    ":core",
    ":extensions",
    ":grid",
)
