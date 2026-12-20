plugins { kotlin("jvm"); `maven-publish` }
repositories { mavenCentral() }
publishing {
    publications { create<MavenPublication>("glass") { from(components["java"]); artifactId = "swiftdroid-glass" } }
    repositories {
        maven {
            name = "GitHubPackages"
            url = uri("https://maven.pkg.github.com/mertcakh2-cmd/swiftdroid")
            credentials { username = System.getenv("GITHUB_ACTOR"); password = System.getenv("GITHUB_TOKEN") }
        }
    }
}
