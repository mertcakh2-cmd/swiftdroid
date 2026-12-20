package dev.swiftdroid.glass

/**
 * Design tokens approximating Apple's "Liquid Glass" look on Android.
 * Apply with RenderEffect blur (API 31+) + a translucent tint + a 1dp highlight stroke.
 * This is an approximation: Apple's SwiftUI glassEffect() is not available on Android.
 */
data class GlassStyle(
    val blurRadiusPx: Float = 32f,
    val tintArgb: Long = 0x33FFFFFF,
    val highlightArgb: Long = 0x80FFFFFF,
    val cornerDp: Int = 28,
    val saturation: Float = 1.6f,
) {
    companion object { val Regular = GlassStyle(); val Clear = GlassStyle(blurRadiusPx = 16f, tintArgb = 0x14FFFFFF) }
}
