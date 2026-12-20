// Jelly-spring physics for the Liquid Glass button, written in Swift, called from Kotlin via JNI.
// Only primitive types cross the JNI boundary, so no JNIEnv handling is needed.

nonisolated(unsafe) private var position: Float = 0
nonisolated(unsafe) private var velocity: Float = 0
nonisolated(unsafe) private var target: Float = 0

@_cdecl("Java_dev_swiftdroid_testapp_SwiftGlass_nPress")
public func nPress(_ env: UnsafeMutableRawPointer?, _ thiz: UnsafeMutableRawPointer?, _ t: Float) {
    target = t
}

@_cdecl("Java_dev_swiftdroid_testapp_SwiftGlass_nTick")
public func nTick(_ env: UnsafeMutableRawPointer?, _ thiz: UnsafeMutableRawPointer?, _ dt: Float) -> Float {
    let stiffness: Float = 260
    let damping: Float = 14          // under-damped on purpose: gives the wobble
    var remaining = min(dt, 0.05)
    let step: Float = 1.0 / 240.0
    while remaining > 0 {
        let h = min(step, remaining)
        let accel = -stiffness * (position - target) - damping * velocity
        velocity += accel * h
        position += velocity * h
        remaining -= h
    }
    return position
}

@_cdecl("Java_dev_swiftdroid_testapp_SwiftGlass_nVelocity")
public func nVelocity(_ env: UnsafeMutableRawPointer?, _ thiz: UnsafeMutableRawPointer?) -> Float {
    return velocity
}
