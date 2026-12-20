import SwiftDroidKit   // re-exports Foundation (+ Dispatch)

@_cdecl("Java_dev_swiftdroid_sample_Greeter_hello")
public func hello(_ env: UnsafeMutableRawPointer?, _ thiz: UnsafeMutableRawPointer?) {
    print("Hello from Swift on \(SwiftDroid.platform) at \(Date())")
}
