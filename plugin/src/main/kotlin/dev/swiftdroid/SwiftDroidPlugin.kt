package dev.swiftdroid

import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputDirectory
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.TaskAction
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
    abstract val autoProvision: Property<Boolean>
    abstract val swiftVersion: Property<String>
    abstract val toolchainUrl: Property<String>
    abstract val sdkUrl: Property<String>
    abstract val sdkChecksum: Property<String>
    abstract val ndkDir: Property<String>
    abstract val jniLibsDir: DirectoryProperty
}

private fun sha256Of(f: File): String {
    val md = MessageDigest.getInstance("SHA-256")
    f.inputStream().use { input ->
        val buf = ByteArray(1 shl 16)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            md.update(buf, 0, n)
        }
    }
    return md.digest().joinToString("") { b -> "%02x".format(b) }
}

private fun download(url: String, to: File) {
    if (to.exists()) return
    to.parentFile.mkdirs()
    val tmp = File(to.path + ".part")
    URI(url).toURL().openStream().use { input -> tmp.outputStream().use { out -> input.copyTo(out) } }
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
        val root = cacheDir.get().asFile
        root.mkdirs()
        val ready = File(root, ".ready")
        if (ready.exists()) return
        if (!System.getProperty("os.name").lowercase().contains("linux")) {
            throw GradleException("SwiftDroid auto-provisioning supports Linux hosts. Elsewhere install Swift and set swiftDroid.autoProvision = false.")
        }
        logger.lifecycle("SwiftDroid: downloading Swift ${swiftVersion.get()} toolchain (first run only)...")
        val tc = File(root, "toolchain.tar.gz")
        download(toolchainUrl.get(), tc)
        val tcDir = File(root, "toolchain")
        tcDir.mkdirs()
        exec.exec { spec -> spec.commandLine("tar", "-xzf", tc.path, "-C", tcDir.path, "--strip-components=1") }
        tc.delete()

        logger.lifecycle("SwiftDroid: downloading Swift SDK for Android...")
        val sdk = File(root, "sdk.tar.gz")
        download(sdkUrl.get(), sdk)
        val got = sha256Of(sdk)
        if (!got.equals(sdkChecksum.get(), ignoreCase = true)) {
            throw GradleException("Swift Android SDK checksum mismatch: $got")
        }
        val swift = File(root, "toolchain/usr/bin/swift").path
        val sdksDir = File(root, "sdks")
        exec.exec { spec -> spec.commandLine(swift, "sdk", "install", sdk.path, "--swift-sdks-path", sdksDir.path) }
        sdk.delete()

        val setup = sdksDir.walkTopDown().firstOrNull { f -> f.name == "setup-android-sdk.sh" }
            ?: throw GradleException("setup-android-sdk.sh not found in the Swift Android SDK bundle")
        exec.exec { spec ->
            spec.environment("ANDROID_NDK_HOME", ndkDir.get())
            spec.commandLine("bash", setup.path)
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
        val sdk = triples.getValue(abi.get()) + androidApi.get()
        val scratch = temporaryDir
        val root = cacheDir.get().asFile
        val auto = autoProvision.get()
        val swift = if (auto) File(root, "toolchain/usr/bin/swift").path else "swift"
        val cmd = mutableListOf(
            swift, "build", "-c", "release",
            "--package-path", packageDir.get().asFile.absolutePath,
            "--scratch-path", scratch.absolutePath,
            "--swift-sdk", sdk,
            "-Xswiftc", "-static-stdlib",
        )
        if (auto) cmd.addAll(listOf("--swift-sdks-path", File(root, "sdks").path))
        exec.exec { spec -> spec.commandLine(cmd) }
        val out = outputDir.dir(abi.get()).get().asFile
        out.mkdirs()
        scratch.walkTopDown()
            .filter { f -> f.isFile && f.extension == "so" && f.path.contains("release") }
            .forEach { f -> f.copyTo(File(out, f.name), overwrite = true) }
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
        ext.sdkUrl.convention(ext.swiftVersion.map { v ->
            "https://download.swift.org/swift-$v-release/android-sdk/swift-$v-RELEASE/swift-$v-RELEASE_android.artifactbundle.tar.gz"
        })
        ext.toolchainUrl.convention(ext.swiftVersion.map { v ->
            val arch = if (System.getProperty("os.arch").contains("aarch64")) "-aarch64" else ""
            "https://download.swift.org/swift-$v-release/ubuntu2404$arch/swift-$v-RELEASE/swift-$v-RELEASE-ubuntu24.04$arch.tar.gz"
        })
        ext.ndkDir.convention(project.provider {
            System.getenv("ANDROID_NDK_HOME")
                ?: System.getenv("ANDROID_HOME")?.let { home -> File(home, "ndk").listFiles()?.maxOrNull()?.path }
                ?: throw GradleException("Android NDK not found. Set ANDROID_NDK_HOME or swiftDroid.ndkDir.")
        })

        val cache = project.gradle.gradleUserHomeDir.resolve("swiftdroid")
        val cacheFor = ext.swiftVersion.map { v -> File(cache, v) }

        val provision = project.tasks.register("provisionSwift", ProvisionSwiftTask::class.java) { t ->
            t.group = "swiftdroid"
            t.description = "Download/cache Swift toolchain + Android SDK (no manual install)"
            t.swiftVersion.set(ext.swiftVersion)
            t.toolchainUrl.set(ext.toolchainUrl)
            t.sdkUrl.set(ext.sdkUrl)
            t.sdkChecksum.set(ext.sdkChecksum)
            t.ndkDir.set(ext.ndkDir)
            t.cacheDir.set(project.layout.dir(cacheFor))
            t.onlyIf { ext.autoProvision.get() }
        }
        val all = project.tasks.register("compileSwift") { t ->
            t.group = "swiftdroid"
            t.description = "Compile Swift for all Android ABIs"
        }
        project.afterEvaluate {
            ext.abis.get().forEach { abiName ->
                val taskName = "compileSwift" + abiName.split('-', '_').joinToString("") { s -> s.replaceFirstChar { c -> c.uppercase() } }
                val compile = project.tasks.register(taskName, CompileSwiftTask::class.java) { t ->
                    t.group = "swiftdroid"
                    t.packageDir.set(ext.packageDir)
                    t.abi.set(abiName)
                    t.androidApi.set(ext.androidApi)
                    t.autoProvision.set(ext.autoProvision)
                    t.outputDir.set(ext.jniLibsDir)
                    t.cacheDir.set(project.layout.dir(cacheFor))
                    t.dependsOn(provision)
                }
                all.configure { t -> t.dependsOn(compile) }
            }
        }
    }
}
