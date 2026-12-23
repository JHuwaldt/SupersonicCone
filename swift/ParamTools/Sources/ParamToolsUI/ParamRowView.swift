import SwiftUI
import ParamTools

/// One parameter: symbol, text field, unit menu, "Manually Input" check box and Help button.
/// A read-only row, for a result the user never types, has just the symbol, value, unit and
/// Help button. (Java: `AutoParamInput`.)
public struct ParamRowView: View {
    @ObservedObject var param: Param
    let document: any ParamDocument
    /// Shows an alert (title, message).
    let report: (String, String) -> Void
    let isReadOnly: Bool

    public init(param: Param, document: any ParamDocument, isReadOnly: Bool = false,
                report: @escaping (String, String) -> Void) {
        self.param = param
        self.document = document
        self.isReadOnly = isReadOnly
        self.report = report
    }

    @Environment(\.undoManager) private var undoManager
    @State private var text = ""
    @State private var lastValid = ""
    /// The text as last set from the parameter; anything else was typed.
    @State private var lastShown = ""
    #if os(iOS)
    @State private var showHelp = false
    #endif
    @FocusState private var focused: Bool

    private let format = GeneralNumberFormat()

    public var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            HStack(spacing: 4) {
                SymbolLabel(label: param.label)
                    .frame(minWidth: 40, alignment: .trailing)
                Text("=")
                if isReadOnly {
                    valueText
                } else {
                TextField("", text: $text)
                    .textFieldStyle(.roundedBorder)
                    .multilineTextAlignment(.trailing)
                    .focused($focused)
                    .onSubmit { commit() }
                    .onChange(of: focused) { isFocused in
                        if !isFocused { commit() }
                    }
                    .onChange(of: text) { newText in
                        if format.isAcceptablePartial(newText) { lastValid = newText } else { text = lastValid }
                    }
                    #if os(iOS)
                    .keyboardType(.numbersAndPunctuation)
                    #endif
                }
                unitView
            }
            HStack(spacing: 6) {
                if !isReadOnly { manualToggle }
                Spacer()
                if let page = param.helpPage {
                    Button {
                        #if os(macOS)
                        HelpWindow.show(title: param.summary ?? param.label, page: page)
                        #else
                        showHelp = true
                        #endif
                    } label: {
                        Image(systemName: "questionmark.circle")
                            .font(.system(size: 15))
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel("Help")
                    .help("Displays information/help on this parameter.")
                    #if os(iOS)
                    .sheet(isPresented: $showHelp) {
                        HelpSheet(title: param.summary ?? param.label, page: page)
                    }
                    #endif
                }
            }
        }
        .help(param.summary ?? "")
        .onAppear { resetText() }
        // Switching tabs removes the field without moving the focus, so keep what was typed.
        .onDisappear { if text != lastShown { commit() } }
        .onChange(of: param.value) { _ in resetText() }
        .onChange(of: param.unit) { _ in resetText() }
    }

    // MARK: Pieces

    /// A calculated value: it can be selected and copied, but not edited.
    private var valueText: some View {
        Text(param.value.map { format.string(from: $0) } ?? " ")
            .textSelection(.enabled)
            .lineLimit(1)
            .frame(maxWidth: .infinity, alignment: .trailing)
            .padding(.horizontal, 6)
            .padding(.vertical, 3)
            .overlay(RoundedRectangle(cornerRadius: 5).stroke(Color.secondary.opacity(0.35)))
    }

    @ViewBuilder private var unitView: some View {
        if param.availableUnits.count > 1 {
            Picker("", selection: Binding(get: { param.unit }, set: { param.changeUnit(to: $0) })) {
                ForEach(param.availableUnits, id: \.self) { unit in
                    Text(unit.symbol).tag(unit)
                }
            }
            .labelsHidden()
            .pickerStyle(.menu)
            .fixedSize()
            .help("Used to change the units of the parameter.")
        } else {
            Text(param.unit.symbol)
                .frame(minWidth: 20, alignment: .leading)
        }
    }

    private var manualToggle: some View {
        Toggle("Manually Input", isOn: Binding(get: { param.isManuallyInput }, set: { setManual($0) }))
            .font(.caption2)
            .disabled(param.isManualOnly)
            #if os(macOS)
            .toggleStyle(.checkbox)
            #endif
            .help("If checked, then the parameter is not auto-calculated.")
    }

    // MARK: Behavior (Java: AutoParamInput.handleInput and friends)

    private func resetText() {
        text = param.value.map { format.string(from: $0) } ?? ""
        lastValid = text
        lastShown = text
    }

    /// The user finished editing (Return, or focus left the field).
    private func commit() {
        let trimmed = text.trimmingCharacters(in: .whitespaces)

        if trimmed.isEmpty {                       // blank: becomes undefined and manual
            if param.isDefined { apply(nil) } else { resetText() }
            return
        }
        guard let entered = format.number(from: trimmed) else {
            resetText()
            return
        }
        // Only a real change counts: compare as the user sees the numbers, rounded to the display format.
        if let old = param.value.map({ format.roundedToDisplay($0) }),
           old == format.roundedToDisplay(entered) {
            resetText()
            return
        }
        apply(entered)
    }

    private func apply(_ value: Double?) {
        do {
            if let message = try document.enter(value, into: param, undoManager: undoManager) {
                report("Out of Range", message)
            }
        } catch {
            report("Update Error", error.localizedDescription)
        }
        resetText()
    }

    private func setManual(_ manual: Bool) {
        do {
            try document.setManual(manual, for: param, undoManager: undoManager)
        } catch {
            report("Update Error", error.localizedDescription)
        }
        resetText()
    }
}
