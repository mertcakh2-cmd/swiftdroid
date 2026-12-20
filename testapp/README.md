# SwiftGlassTest
Compose UI (Kotlin) + jelly-spring physics in Swift (`app/swift`), built by the SwiftDroid plugin.
CI builds the APK: `gh workflow run testapp.yml` then `gh run download -n SwiftGlassTest-debug`.
Local: `gradle :plugin:publishToMavenLocal -Pver=0.1.2` in the repo root, then `gradle :app:assembleDebug` here (Linux, JDK 17, Android SDK + NDK).
