import SwiftUI
import ParamTools
import ParamToolsUI
import Cone

/// One window: the three angles and Mach number, gamma, the diagram and then the results.
/// Three columns as in the Java window (one column on an iPhone).
public struct ConeView: View {
    @StateObject private var document = ConeDocument()
    @Environment(\.undoManager) private var undoManager
    @Environment(\.colorScheme) private var colorScheme
    @State private var alert: AlertInfo?
    #if os(iOS)
    @State private var showAbout = false
    @Environment(\.horizontalSizeClass) private var sizeClass
    private var columnCount: Int { sizeClass == .compact ? 1 : 3 }
    #else
    private var columnCount: Int { 3 }
    #endif

    private let diagram = Self.loadDiagram()

    public init() {}

    public var body: some View {
        ScrollView {
            VStack(spacing: 0) {
                header
                Divider()
                grid(ConeDatabase.inputs, readOnly: false)
                if let diagram {
                    diagram
                        .resizable()
                        .scaledToFit()
                        .inverted(colorScheme == .dark)     // White lines on a dark background.
                        .frame(maxWidth: 451)
                        .padding(.horizontal, 20)
                        .accessibilityLabel("A semi-infinite cone with its conical shock wave")
                }
                grid(ConeDatabase.outputs, readOnly: true)
            }
        }
        .background(panelColor)
        .environment(\.paramSymbols, ConeSymbols.table)
        #if os(iOS)
        .toolbar {
            ToolbarItem {
                Button { showAbout = true } label: { Label("About", systemImage: "info.circle") }
            }
        }
        .sheet(isPresented: $showAbout) { AboutView(info: ConeInfo.about) }
        #else
        .frame(minWidth: 640, idealWidth: 700, minHeight: 360, idealHeight: 600)
        #endif
        .alert(alert?.title ?? "", isPresented: Binding(get: { alert != nil }, set: { if !$0 { alert = nil } }),
               presenting: alert) { _ in
            Button("OK", role: .cancel) {}
        } message: { info in
            Text(info.message)
        }
    }

    private func grid(_ labels: [String], readOnly: Bool) -> some View {
        LazyVGrid(columns: Array(repeating: GridItem(.flexible(), spacing: 12, alignment: .top),
                                 count: columnCount),
                  alignment: .leading, spacing: 10) {
            ForEach(labels, id: \.self) { label in
                if let param = document.database[label] {
                    ParamRowView(param: param, document: document, isReadOnly: readOnly, report: report)
                }
            }
        }
        .padding(.horizontal, 20)
        .padding(.vertical, 10)
    }

    /// Light grey behind the fields, as in the Java window.
    private var panelColor: Color {
        colorScheme == .dark ? Color(white: 0.17) : Color(white: 0.925)
    }

    private var header: some View {
        HStack(alignment: .top) {
            VStack(alignment: .leading, spacing: 5) {
                Text(ConeInfo.name).font(.headline)
                Text("Version \(ConeInfo.version)")
            }
            if columnCount > 1 {                // An iPhone leaves these to the About screen.
                VStack(alignment: .leading, spacing: 5) {
                    Text("Written by: \(ConeInfo.author)")
                    Text(ConeInfo.modDate)
                }
                .padding(.leading, 40)
            }
            Spacer()
            Button("Clear All") { clearAll() }
                .help("Resets all the parameters in this window.")
        }
        .font(.callout)
        .padding(.horizontal, 20)
        .padding(.vertical, 10)
    }

    /// The diagram comes from `shared/resources/images`, which the app includes.
    private static func loadDiagram() -> Image? {
        let bundle = Bundle.main
        guard let url = bundle.url(forResource: "illustration@2x", withExtension: "png")
                ?? bundle.url(forResource: "illustration@2x", withExtension: "png", subdirectory: "images")
        else { return nil }
        #if os(macOS)
        return NSImage(contentsOf: url).map { Image(nsImage: $0) }
        #else
        return UIImage(contentsOfFile: url.path).map { Image(uiImage: $0) }
        #endif
    }

    private func clearAll() {
        do {
            try document.clearAll(undoManager: undoManager)
        } catch {
            report("Update Error", error.localizedDescription)
        }
    }

    private func report(_ title: String, _ message: String) {
        alert = AlertInfo(title: title, message: message)
    }
}

private extension View {
    /// Swaps black and white, keeping what is transparent.
    @ViewBuilder func inverted(_ isInverted: Bool) -> some View {
        if isInverted { colorInvert() } else { self }
    }
}

struct AlertInfo: Identifiable {
    let id = UUID()
    let title: String
    let message: String
}

#if os(macOS)
/// Replaces the standard About menu item with our About window. Attach with `.commands { ConeCommands() }`.
public struct ConeCommands: Commands {
    @Environment(\.openWindow) private var openWindow

    public init() {}

    public var body: some Commands {
        CommandGroup(replacing: .appInfo) {
            Button("About \(ConeInfo.name)") { openWindow(id: AboutView.windowID) }
        }
    }
}
#endif
