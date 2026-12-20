plugins {
    id("com.android.application")
    kotlin("android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("io.github.mertcakh2cmd.swiftdroid") version "0.1.2"
}

android {
    namespace = "dev.swiftdroid.testapp"
    compileSdk = 35
    defaultConfig {
        applicationId = "dev.swiftdroid.testapp"
        minSdk = 31            // RenderEffect blur (the glass) needs Android 12+
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.2"
        ndk { abiFilters += listOf("arm64-v8a", "x86_64") }
    }
    buildFeatures { compose = true }
    sourceSets["main"].jniLibs.srcDir(swiftDroid.jniLibsDir)
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

swiftDroid {
    abis.set(listOf("arm64-v8a", "x86_64"))
    androidApi.set(28)
}

// Make sure the Swift .so files exist before Android packages native libs.
tasks.matching { it.name.startsWith("merge") && it.name.endsWith("JniLibFolders") }
    .configureEach { dependsOn("compileSwift") }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.3")
}
