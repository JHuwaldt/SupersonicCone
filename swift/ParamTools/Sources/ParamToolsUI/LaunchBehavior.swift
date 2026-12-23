import Foundation
#if os(macOS)
import AppKit
#endif

/// What the app does when it starts.
public enum LaunchBehavior {

    /// The setting macOS's document system reads at launch. When true (the default for document
    /// apps), it shows an Open panel if no document is being restored; when false it opens a new
    /// untitled document instead, which is what the Java version did. `LaunchDelegate` holds that
    /// new document back while the documents from the last quit are being restored.
    static let showOpenPanelKey = "NSShowAppCentricOpenPanelInsteadOfUntitledFile"

    /// Call once as the app starts (from the App's `init()`).
    /// On iPhone and iPad this does nothing: those systems always start at the document browser.
    public static func openUntitledDocumentAtLaunch() {
        #if os(macOS)
        UserDefaults.standard.set(false, forKey: showOpenPanelKey)
        #endif
    }
}

#if os(macOS)
/// Stops an empty window appearing beside the documents restored from the last quit.
///
/// Restoring takes a moment. If the app is activated during it (as Xcode does, or a second click
/// on the icon), there are no windows yet, so macOS treats that as a request to open one and
/// makes an untitled document. Those requests are ignored until restoring has finished.
public final class LaunchDelegate: NSObject, NSApplicationDelegate {

    private var isRestored = false

    public func applicationWillFinishLaunching(_ notification: Notification) {
        NotificationCenter.default.addObserver(
            self, selector: #selector(didFinishRestoringWindows),
            name: NSApplication.didFinishRestoringWindowsNotification, object: nil)
    }

    public func applicationShouldHandleReopen(_ sender: NSApplication,
                                              hasVisibleWindows: Bool) -> Bool {
        isRestored
    }

    /// Posted once per launch, also when there was nothing to restore.
    @objc private func didFinishRestoringWindows(_ notification: Notification) {
        isRestored = true
    }
}
#endif
