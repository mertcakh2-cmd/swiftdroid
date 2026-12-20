// swift-tools-version:6.0
import PackageDescription
let package = Package(
    name: "GlassPhysics",
    products: [.library(name: "GlassPhysics", type: .dynamic, targets: ["GlassPhysics"])],
    targets: [.target(name: "GlassPhysics")]
)
