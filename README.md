<p align="center"><img src="assets/logo.png" width="160"></p>

# SwiftDroid

Write Swift, ship it in your Android app. One Gradle plugin, **no Swift install needed**:
it downloads the official Swift toolchain + Swift SDK for Android on first build, verifies the
SDK checksum, caches both in `~/.gradle/swiftdroid/`, and compiles your Swift package into `.so` files.
**You only need the Android NDK.**

> Not a new compiler: it drives the official Swift toolchain. Foundation/Dispatch work on Android;
> SwiftUI/UIKit don't, and Apple's iOS SDK can't be redistributed. `kit/` (SwiftDroidKit) covers the imports that do exist.

## Quick start (5 steps)

**1. Requirements:** Linux build machine (or CI), JDK 17, Android NDK (`export ANDROID_NDK_HOME=...`).
macOS: install Swift with swiftly and set `autoProvision = false`.

**2. Add the repo + plugin** (GitHub Packages needs a token with `read:packages`):
```kotlin
// settings.gradle.kts
pluginManagement { repositories {
    maven("https://maven.pkg.github.com/mertcakh2-cmd/swiftdroid") {
        credentials {
            username = providers.gradleProperty("gpr.user").get()
            password = providers.gradleProperty("gpr.key").get()
        }
    }
    gradlePluginPortal(); google(); mavenCentral()
} }
```
Put `gpr.user` / `gpr.key` in `~/.gradle/gradle.properties`.

**3. Apply it** in your app module:
```kotlin
// app/build.gradle.kts
plugins { id("com.android.application"); kotlin("android"); id("io.github.mertcakh2cmd.swiftdroid") version "0.1.0" }

android { sourceSets["main"].jniLibs.srcDir(swiftDroid.jniLibsDir) }
swiftDroid { abis.set(listOf("arm64-v8a", "x86_64")); androidApi.set(28) }
tasks.matching { it.name.startsWith("merge") && it.name.endsWith("JniLibFolders") }
    .configureEach { dependsOn("compileSwift") }
```

**4. Add Swift** in `app/swift/` (a normal SwiftPM package producing a `.dynamic` library). See `sample/swift`.
```swift
import SwiftDroidKit
@_cdecl("Java_com_you_app_Native_hello")
public func hello(_ env: UnsafeMutableRawPointer?, _ thiz: UnsafeMutableRawPointer?) { print("Hi from Swift") }
```

**5. Call it from Kotlin/Java:**
```kotlin
object Native { init { System.loadLibrary("YourLib") }; external fun hello() }
```
Run `./gradlew assembleDebug`. First build downloads ~1 GB; later builds are cached.

## Options
`swiftVersion`, `abis`, `androidApi`, `ndkDir`, `autoProvision`, `toolchainUrl`, `sdkUrl`, `sdkChecksum`.

## Modules
`plugin` (Gradle plugin) · `kit` (SwiftDroidKit: Foundation/Dispatch re-exports, glass tokens) · `glass` (Kotlin glass tokens) · `sample`.

## Releases & publishing
`bash termux-publish.sh`, or push a tag: `git tag v0.2.0 && git push origin v0.2.0`.
CI builds, publishes Maven packages, and creates a GitHub Release.
