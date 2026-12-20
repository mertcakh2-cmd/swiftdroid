import Foundation

/// Liquid-Glass-style parameters shared with Kotlin's `dev.swiftdroid.glass.GlassStyle`.
/// On iOS 26 use SwiftUI's glassEffect(); on Android, pass these to the Compose layer.
public struct GlassStyle: Sendable, Equatable {
    public var blurRadius: Double = 32
    public var tint: UInt32 = 0x33FFFFFF
    public var highlight: UInt32 = 0x80FFFFFF
    public var cornerRadius: Double = 28
    public static let regular = GlassStyle()
    public static let clear = GlassStyle(blurRadius: 16, tint: 0x14FFFFFF)
}
