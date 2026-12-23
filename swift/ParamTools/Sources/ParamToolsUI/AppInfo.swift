import SwiftUI

/// What the About window says about an app (Java: appName, appVersion, appAuthor, appModDate and
/// `AboutBoxText.html`).
public struct AppInfo {
    public var name: String
    /// Keep equal to MARKETING_VERSION in the Xcode project.
    public var version: String
    public var modDate: String
    public var author: String
    public var authorEmail: String
    /// One line saying what the program does.
    public var tagline: String
    /// The source code's home page, shown without its "https://".
    public var homepage: URL
    public var homepageText: String
    /// The license's text, one paragraph each.
    public var licenseParagraphs: [String]
    public var licensePage: URL
    public var licensePageText: String
    /// The splash picture, if the app has one (see `PackageImage`).
    public var splash: Image?

    public init(name: String, version: String, modDate: String, author: String, authorEmail: String,
                tagline: String, homepage: URL, homepageText: String,
                licenseParagraphs: [String]? = nil,
                licensePage: URL = URL(string: "https://www.gnu.org/licenses/gpl-3.0.html")!,
                licensePageText: String = "gnu.org/licenses/gpl-3.0.html",
                splash: Image? = nil) {
        self.name = name
        self.version = version
        self.modDate = modDate
        self.author = author
        self.authorEmail = authorEmail
        self.tagline = tagline
        self.homepage = homepage
        self.homepageText = homepageText
        self.licenseParagraphs = licenseParagraphs ?? Self.gplParagraphs(appName: name)
        self.licensePage = licensePage
        self.licensePageText = licensePageText
        self.splash = splash
    }

    /// The usual GNU General Public License, version 3 or later, notice.
    public static func gplParagraphs(appName: String) -> [String] {
        [
            """
            \(appName) is free software; you can redistribute it and/or modify it under \
            the terms of the GNU General Public License as published by the Free Software \
            Foundation; either version 3 of the License, or (at your option) any later version.
            """,
            """
            This program is distributed in the hope that it will be useful, but WITHOUT ANY \
            WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A \
            PARTICULAR PURPOSE. See the GNU General Public License for more details.
            """,
            """
            You should have received a copy of the GNU General Public License along with this \
            program. If not, see the Free Software Foundation's web site:
            """,
        ]
    }
}
