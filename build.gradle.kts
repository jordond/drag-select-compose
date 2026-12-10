plugins {
    id("dragselect.spotless")
    alias(libs.plugins.multiplatform) apply false
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.compose) apply false
    alias(libs.plugins.compose.compiler) apply false
    alias(libs.plugins.poko) apply false
    alias(libs.plugins.dokka)
    alias(libs.plugins.versions)
}

dokka {
    dokkaPublications.html {
        outputDirectory.set(layout.projectDirectory.dir("dokka"))
    }
}

dependencies {
    dokka(project(":core"))
    dokka(project(":dragselect"))
    dokka(project(":extensions"))
    dokka(project(":grid"))
}

val buildLogic = gradle.includedBuild("build-logic")

tasks.named("spotlessCheck") {
    dependsOn(buildLogic.task(":spotlessCheck"))
}

tasks.named("spotlessApply") {
    dependsOn(buildLogic.task(":spotlessApply"))
}
