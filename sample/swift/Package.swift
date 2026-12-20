// swift-tools-version:6.0
import PackageDescription
let package = Package(
    name: "Greeter",
    products: [.library(name: "Greeter", type: .dynamic, targets: ["Greeter"])],
    dependencies: [.package(path: "../../kit")],
    targets: [.target(name: "Greeter", dependencies: [.product(name: "SwiftDroidKit", package: "kit")])]
)
