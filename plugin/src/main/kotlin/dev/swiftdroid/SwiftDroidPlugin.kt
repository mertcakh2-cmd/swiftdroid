package dev.swiftdroid

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.*
import org.gradle.process.ExecOperations
import java.io.File
import java.net.URI
import java.security.MessageDigest
import javax.inject.Inject

private val triples = mapOf(
    "arm64-v8a" to "aarch64-unknown-linux-android",
    "x86_64" to "x86_64-unknown-linux-android",
    "armeabi-v7a" to "armv7-unknown-linux-android",
)

abstract class SwiftDroidExtension {
    abstract val packageDir: DirectoryProperty
    abstract val abis: ListProperty<String>
    abstract val androidApi: Property<Int>
    /** Download + cache the Swift toolchain and Swift Android SDK automatically (default true). */
    abstract val autoProvision: Property<Boolean>
    abstract val swiftVersion: Property<String>
    /** Override if swift.org changes paths. Default is derived from swiftVersion + host OS/arch. */
    abstract val toolchainUrl: Property<String>
    abstract val sdkUrl: Property<String>
    abstract val sdkChecksum: Property<String>
    /** Android NDK dir. Default: $ANDROID_NDK_HOME, else newest under $ANDROID_HOME/ndk. */
    abstract val ndkDir: Property<String>
    abstract val jniLibsDir: DirectoryProperty
}

private fun File.sha256(): String {
    val md = MessageDigest.getInstance("SHA-256")
    inputStream().use { i -> val b = ByteArray(1 shl 16); while (true) { val n = i.read(b); if (n < 0) break; md.update(b, 0, n) } }
    return md.digest().joinToString("") { "%02x".format(it) }
}

private fun download(url: String, to: File) {
    if (to.exists()) return
    to.parentFile.mkdirs()
    val tmp = File(to.path + ".part")
    URI(url).toURL().openStream().use { i -> tmp.outputStream().use { o -> i.copyTo(o) } }
    tmp.renameTo(to)
}

abstract class ProvisionSwiftTask : DefaultTask() {
    @get:Input abstract val swiftVersion: Property<String>
    @get:Input abstract val toolchainUrl: Property<String>
    @get:Input abstract val sdkUrl: Property<String>
    @get:Input abstract val sdkChecksum: Property<String>
    @get:Input abstract val ndkDir: Property<String>
    @get:Internal abstract val cacheDir: DirectoryProperty
    @get:Inject abstract val exec: ExecOperations

    @TaskAction
    fun provision() {
        val root = cacheDir.get().asFile.also { it.mkdirs() }
        val ready = File(root, ".ready")
        if (ready.exists()) return
        val os = System.getProperty("os.name").lowercase()
        if (!os.contains("linux")) throw GradleException(
            "SwiftDroid auto-provisioning supports Linux hosts. On macOS install Swift via swiftly and set swiftDroid.autoProvision = false.")

        logger.lifecycle("SwiftDroid: downloading Swift ${swiftVersion.get()} toolchain (first run only)…")
        val tc = File(root, "toolchain.tar.gz"); download(toolchainUrl.get(), tc)
        File(root, "toolchain").mkdirs()
        exec.exec { commandLine("tar", "-xzf", tc.path, "-C", File(root, "toolchain").path, "--strip-components=1") }
        tc.delete()

        logger.lifecycle("SwiftDroid: downloading Swift SDK for Android…")
        val sdk = File(root, "sdk.tar.gz"); download(sdkUrl.get(), sdk)
        val got = sdk.sha256()
        if (!got.equals(sdkChecksum.get(), true)) throw GradleException("Swift Android SDK checksum mismatch: $got")
        val swift = File(root, "toolchain/usr/bin/swift").path
        exec.exec { commandLine(swift, "sdk", "install", sdk.path, "--swift-sdks-path", File(root, "sdks").path) }
        sdk.delete()

        val setup = File(root, "sdks").walkTopDown().firstOrNull { it.name == "setup-android-sdk.sh" }
            ?: throw GradleException("setup-android-sdk.sh not found in the Swift Android SDK bundle")
        exec.exec {
            environment("ANDROID_NDK_HOME", ndkDir.get())
            commandLine("bash", setup.path)
        }
        ready.writeText("ok")
    }
}

abstract class CompileSwiftTask : DefaultTask() {
    @get:InputDirectory abstract val packageDir: DirectoryProperty
    @get:Input abstract val abi: Property<String>
    @get:Input abstract val androidApi: Property<Int>
    @get:Input abstract val autoProvision: Property<Boolean>
    @get:Internal abstract val cacheDir: DirectoryProperty
    @get:OutputDirectory abstract val outputDir: DirectoryProperty
    @get:Inject abstract val exec: ExecOperations

    @TaskAction
    fun compile() {
        val sdk = "${triples.getValue(abi.get())}${androidApi.get()}"
        val scratch = temporaryDir
        val root = cacheDir.get().asFile
        val swift = if (autoProvision.get()) File(root, "toolchain/usr/bin/swift").path else "swift"
        exec.exec {
            val cmd = mutableListOf(swift, "build", "-c", "release",
                "--package-path", packageDir.get().asFile.absolutePath,
                "--scratch-path", scratch.absolutePath, "--swift-sdk", sdk,
                "-Xswiftc", "-static-stdlib")
            if (autoProvision.get()) cmd += listOf("--swift-sdks-path", File(root, "sdks").path)
            commandLine(cmd)
        }
        val out = outputDir.dir(abi.get()).get().asFile.apply { mkdirs() }
        scratch.walkTopDown().filter { it.isFile && it.extension == "so" && "release" in it.path }
            .forEach { it.copyTo(File(out, it.name), overwrite = true) }
    }
}

class SwiftDroidPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val ext = project.extensions.create("swiftDroid", SwiftDroidExtension::class.java)
        ext.abis.convention(listOf("arm64-v8a", "x86_64"))
        ext.androidApi.convention(28)
        ext.autoProvision.convention(true)
        ext.swiftVersion.convention("6.4.3")
        ext.packageDir.convention(project.layout.projectDirectory.dir("swift"))
        ext.jniLibsDir.convention(project.layout.buildDirectory.dir("swiftdroid/jniLibs"))
        ext.sdkChecksum.convention("a78839edf4ec161e03b9f1e22a0ef94e565ece3f3ce5c03e3c79246c6b71f0a9")
        ext.sdkUrl.convention(ext.swiftVersion.map {
            "https://download.swift.org/swift-$it-release/android-sdk/swift-$it-RELEASE/swift-$it-RELEASE_android.artifactbundle.tar.gz" })
        ext.toolchainUrl.convention(ext.swiftVersion.map {
            val arch = if (System.getProperty("os.arch").contains("aarch64")) "-aarch64" else ""
            "https://download.swift.org/swift-$it-release/ubuntu2404$arch/swift-$it-RELEASE/swift-$it-RELEASE-ubuntu24.04$arch.tar.gz" })
        ext.ndkDir.convention(project.provider {
            System.getenv("ANDROID_NDK_HOME")
                ?: System.getenv("ANDROID_HOME")?.let { File(it, "ndk").listFiles()?.maxOrNull()?.path }
                ?: throw GradleException("Android NDK not found. Set ANDROID_NDK_HOME or swiftDroid.ndkDir.")
        })

        val cache = project.gradle.gradleUserHomeDir.resolve("swiftdroid")
        val provision = project.tasks.register("provisionSwift", ProvisionSwiftTask::class.java) {
            group = "swiftdroid"; description = "Download/cache Swift toolchain + Android SDK (no manual install)"
            swiftVersion.set(ext.swiftVersion); toolchainUrl.set(ext.toolchainUrl)
            sdkUrl.set(ext.sdkUrl); sdkChecksum.set(ext.sdkChecksum); ndkDir.set(ext.ndkDir)
            cacheDir.set(project.layout.dir(ext.swiftVersion.map { File(cache, it) }))
            onlyIf { ext.autoProvision.get() }
        }
        val all = project.tasks.register("compileSwift") { group = "swiftdroid"; description = "Compile Swift for all Android ABIs" }
        project.afterEvaluate {
            ext.abis.get().forEach { abi ->
                val t = project.tasks.register(
                    "compileSwift" + abi.split('-', '_').joinToString("") { it.replaceFirstChar(Char::uppercase) },
                    CompileSwiftTask::class.java) {
                    group = "swiftdroid"
                    packageDir.set(ext.packageDir); this.abi.set(abi); androidApi.set(ext.androidApi)
                    autoProvision.set(ext.autoProvision); outputDir.set(ext.jniLibsDir)
                    cacheDir.set(project.layout.dir(ext.swiftVersion.map { File(cache, it) }))
                    dependsOn(provision)
                }
                all.configure { dependsOn(t) }
            }
        }
    }
}
