import SwiftUI
import ConeUI
import ParamToolsUI

@main
struct SupersonicConeApp: App {
    var body: some Scene {
        WindowGroup("Supersonic Cone") {
            #if os(iOS)
            NavigationStack { ConeView() }
            #else
            ConeView()
            #endif
        }
        #if os(macOS)
        .defaultSize(width: 720, height: 780)       // Room for all the results.
        .commands { ConeCommands() }                // About menu item
        #endif

        #if os(macOS)
        Window("About Supersonic Cone", id: AboutView.windowID) {
            AboutView(info: ConeInfo.about)
        }
        .windowResizability(.contentSize)
        #endif
    }
}
