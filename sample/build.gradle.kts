plugins { id("com.android.application"); kotlin("android"); id("io.github.mertcakh2cmd.swiftdroid") }
android {
    namespace = "dev.swiftdroid.sample"; compileSdk = 35
    defaultConfig { minSdk = 28; targetSdk = 35 }
    sourceSets["main"].jniLibs.srcDir(swiftDroid.jniLibsDir)
}
swiftDroid { abis.set(listOf("arm64-v8a", "x86_64")); androidApi.set(28) }
tasks.matching { it.name.startsWith("merge") && it.name.endsWith("JniLibFolders") }
    .configureEach { dependsOn("compileSwift") }
