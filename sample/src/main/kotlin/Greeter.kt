package dev.swiftdroid.sample
object Greeter {
    init { System.loadLibrary("Greeter") }
    external fun hello()
}
