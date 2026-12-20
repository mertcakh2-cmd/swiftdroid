pluginManagement {
    repositories {
        mavenLocal()   // SwiftDroid plugin: run `gradle :plugin:publishToMavenLocal -Pver=0.1.2` in the repo root first
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositories { google(); mavenCentral() }
}
rootProject.name = "SwiftGlassTest"
include(":app")
