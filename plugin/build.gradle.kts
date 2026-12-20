plugins {
    kotlin("jvm")
    `java-gradle-plugin`
    `maven-publish`
}
repositories { mavenCentral() }
gradlePlugin {
    plugins.create("swiftdroid") {
        id = "io.github.mertcakh2cmd.swiftdroid"
        implementationClass = "dev.swiftdroid.SwiftDroidPlugin"
        displayName = "SwiftDroid"
        description = "Build Swift packages for Android from Gradle (Kotlin DSL or Groovy)."
    }
}
publishing {
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/mertcakh2-cmd/swiftdroid")
            credentials {
                username = System.getenv("GITHUB_ACTOR")
                password = System.getenv("GITHUB_TOKEN")
            }
        }
    }
}
