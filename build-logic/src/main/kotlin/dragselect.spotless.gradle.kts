import com.diffplug.gradle.spotless.SpotlessExtension

apply(plugin = "com.diffplug.spotless")

val libs: VersionCatalog = the<VersionCatalogsExtension>().named("libs")
val ktlintVersion: String = libs.findVersion("ktlint").get().requiredVersion
val editorConfig: File =
    rootProject.layout.projectDirectory
        .file(".editorconfig")
        .asFile

extensions.configure<SpotlessExtension> {
    // The root project has no sources of its own.
    if (layout.projectDirectory
            .dir("src")
            .asFile
            .exists()
    ) {
        kotlin {
            target("src/**/*.kt")
            ktlint(ktlintVersion).setEditorConfigPath(editorConfig)
        }
    }

    kotlinGradle {
        target("*.gradle.kts")
        ktlint(ktlintVersion).setEditorConfigPath(editorConfig)
    }
}
