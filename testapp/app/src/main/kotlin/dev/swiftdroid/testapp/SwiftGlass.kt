package dev.swiftdroid.testapp

/** Bridge to the Swift library (libGlassPhysics.so built by the SwiftDroid plugin). */
object SwiftGlass {
    val isNative: Boolean = try {
        System.loadLibrary("GlassPhysics"); true
    } catch (e: UnsatisfiedLinkError) { false }

    private external fun nPress(target: Float)
    private external fun nTick(dt: Float): Float
    private external fun nVelocity(): Float

    // Kotlin fallback so the app still runs if the Swift library is missing.
    private var kPos = 0f
    private var kVel = 0f
    private var kTarget = 0f

    fun press(target: Float) { if (isNative) nPress(target) else kTarget = target }

    fun tick(dt: Float): Float {
        if (isNative) return nTick(dt)
        var remaining = minOf(dt, 0.05f)
        while (remaining > 0f) {
            val h = minOf(1f / 240f, remaining)
            val a = -260f * (kPos - kTarget) - 14f * kVel
            kVel += a * h; kPos += kVel * h; remaining -= h
        }
        return kPos
    }

    fun velocity(): Float = if (isNative) nVelocity() else kVel
}
