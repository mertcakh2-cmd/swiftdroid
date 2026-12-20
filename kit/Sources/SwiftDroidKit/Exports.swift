// One import for the Apple-style APIs that exist on Android.
// Not available on Android: SwiftUI, UIKit, AppKit, Combine, CoreData (use Kotlin/Compose UI via JNI).
@_exported import Foundation
#if canImport(Dispatch)
@_exported import Dispatch
#endif
#if canImport(FoundationNetworking)
@_exported import FoundationNetworking
#endif

public enum SwiftDroid {
    public static let platform = "android"
    public static var isAndroid: Bool {
        #if os(Android)
        true
        #else
        false
        #endif
    }
}
