import SwiftUI
import ParamToolsUI

/// The program's name, version and credits (Java: appName, appVersion, appAuthor, appModDate and
/// `AboutBoxText.html`).
public enum ConeInfo {
    public static let name = "Supersonic Cone"
    public static let version = "2.0.0" // keep equal to MARKETING_VERSION in the Xcode project
    public static let author = "Joseph A. Huwaldt"
    public static let modDate = "December 23, 2026"

    /// What the About window shows.
    public static var about: AppInfo {
        AppInfo(name: name, version: version, modDate: modDate, author: author,
                authorEmail: "jhuwaldt@mac.com",
                tagline: "Program for computing the properties of a cone in supersonic flow",
                homepage: URL(string: "https://github.com/JHuwaldt/SupersonicCone")!,
                homepageText: "github.com/JHuwaldt/SupersonicCone")
    }
}
