import SwiftUI
#if canImport(AppKit)
import AppKit
#endif
#if canImport(UIKit)
import UIKit
#endif

/// Loads an image file bundled with a package (not from an asset catalog). Pass the package
/// target's own `Bundle.module`.
public enum PackageImage {
    public static func load(_ name: String, ext: String, bundle: Bundle) -> Image? {
        guard let url = bundle.url(forResource: name, withExtension: ext)
                ?? bundle.url(forResource: name, withExtension: ext, subdirectory: "Resources") else { return nil }
        #if os(macOS)
        guard let image = NSImage(contentsOf: url) else { return nil }
        return Image(nsImage: image)
        #else
        guard let image = UIImage(contentsOfFile: url.path) else { return nil }
        return Image(uiImage: image)
        #endif
    }
}

/// The About window: splash picture, version, author and license (Java: AboutBoxText.html).
public struct AboutView: View {
    /// Identifier of the Mac About window scene (see the app's `...App.swift`).
    public static let windowID = "about"

    public let info: AppInfo

    public init(info: AppInfo) { self.info = info }

    public var body: some View {
        ScrollView {
            VStack(spacing: 10) {
                if let splash = info.splash {
                    splash
                        .resizable()
                        .scaledToFit()
                        .frame(maxWidth: 300)
                        .accessibilityLabel(info.name)
                }
                Text("\(info.name) \(info.version)")
                    .font(.title2.bold())
                Text(info.modDate)
                    .foregroundStyle(.secondary)

                Text(info.tagline)
                    .font(.headline)
                    .multilineTextAlignment(.center)
                    .padding(.top, 6)
                Link(info.homepageText, destination: info.homepage)

                VStack(spacing: 2) {
                    Text("Author:").bold()
                    Text(info.author)
                    if let mail = URL(string: "mailto:\(info.authorEmail)") {
                        Link(info.authorEmail, destination: mail)
                    }
                }
                .padding(.top, 6)

                VStack(spacing: 10) {
                    ForEach(info.licenseParagraphs, id: \.self) { Text($0) }
                    Link(info.licensePageText, destination: info.licensePage)
                }
                .font(.callout)
                .multilineTextAlignment(.center)
                .padding(.top, 6)

                VStack(spacing: 2) {
                    Text("The source code for \(info.name) is available at:")
                    Link(info.homepageText, destination: info.homepage)
                }
                .font(.callout)
                .padding(.top, 6)
            }
            .padding(20)
            .frame(maxWidth: .infinity)
        }
        #if os(macOS)
        .frame(width: 460, height: 640)
        #endif
    }
}
