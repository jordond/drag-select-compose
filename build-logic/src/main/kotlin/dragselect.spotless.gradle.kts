import com.diffplug.gradle.spotless.SpotlessExtension

apply(plugin = "com.diffplug.spotless")

val libs: VersionCatalog = the<VersionCatalogsExtension>().named("libs")
val ktlintVersion: String = libs.findVersion("ktlint").get().requiredVersion
val editorConfig: File =
    rootProject.layout.projectDirectory
        .file(".editorconfig")
        .asFile

extensions.configure<SpotlessExtension> {
    kotlin {
        target("src/**/*.kt")
        targetExclude("**/build/**")
        ktlint(ktlintVersion).setEditorConfigPath(editorConfig)
    }

    kotlinGradle {
        target("*.gradle.kts")
        targetExclude("**/build/**")
        ktlint(ktlintVersion).setEditorConfigPath(editorConfig)
    }
}
