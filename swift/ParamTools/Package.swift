// swift-tools-version:5.9
import PackageDescription

let package = Package(
    name: "ParamTools",
    platforms: [.macOS(.v13), .iOS(.v16)],
    products: [
        .library(name: "ParamTools", targets: ["ParamTools"]),
        .library(name: "ParamToolsUI", targets: ["ParamToolsUI"]),
        .library(name: "Cone", targets: ["Cone"]),
        .library(name: "ConeUI", targets: ["ConeUI"]),
    ],
    targets: [
        // Generic parameter engine (no app knowledge, no UI). Shared with Atmos76 and Wing Geometry.
        .target(name: "ParamTools"),
        // Generic SwiftUI pieces: parameter row, help, About, launch behavior. Shared with the same.
        .target(name: "ParamToolsUI", dependencies: ["ParamTools"]),
        // The conical shock solver and the parameter database.
        .target(name: "Cone", dependencies: ["ParamTools"]),
        // SwiftUI views for Supersonic Cone (macOS and iOS).
        .target(name: "ConeUI", dependencies: ["Cone", "ParamTools", "ParamToolsUI"]),
        .testTarget(name: "ParamToolsTests", dependencies: ["ParamTools"]),
        .testTarget(name: "ParamToolsUITests", dependencies: ["ParamToolsUI", "ParamTools"]),
        .testTarget(name: "ConeTests", dependencies: ["ConeUI", "Cone", "ParamTools"]),
    ]
)
