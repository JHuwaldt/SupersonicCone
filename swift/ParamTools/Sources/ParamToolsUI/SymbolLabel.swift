import SwiftUI

/// How one parameter's symbol is written: italic serif letters with an optional subscript and an
/// upright suffix that may have its own subscript, like \(b_w\), \(b_e/2\) or \(P_c/P_o\).
/// (Java: `SymbolIcon`.)
public struct ParamSymbol: Equatable {
    public var symbol: String
    public var sub: String
    public var suffix: String
    public var suffixSub: String

    public init(_ symbol: String, _ sub: String = "", suffix: String = "", suffixSub: String = "") {
        self.symbol = symbol
        self.sub = sub
        self.suffix = suffix
        self.suffixSub = suffixSub
    }
}

/// An app's symbols, keyed by parameter label. A label with no entry is shown as plain text.
public typealias ParamSymbolTable = [String: ParamSymbol]

private struct ParamSymbolTableKey: EnvironmentKey {
    static let defaultValue: ParamSymbolTable = [:]
}

public extension EnvironmentValues {
    /// The symbols `ParamRowView` shows beside each field. Set it once, on the app's main view.
    var paramSymbols: ParamSymbolTable {
        get { self[ParamSymbolTableKey.self] }
        set { self[ParamSymbolTableKey.self] = newValue }
    }
}

/// The text shown in front of a parameter's field.
public struct SymbolLabel: View {
    public let label: String
    @Environment(\.paramSymbols) private var table

    public init(label: String) { self.label = label }

    private static let baseFont = Font.system(size: 15, design: .serif).italic()
    private static let subFont = Font.system(size: 11, design: .serif).italic()
    private static let suffixFont = Font.system(size: 15, design: .serif)

    public var body: some View {
        if let entry = table[label] {
            Text(entry.symbol).font(Self.baseFont)
                + Text(entry.sub).font(Self.subFont).baselineOffset(-4)
                + Text(entry.suffix).font(Self.suffixFont)
                + Text(entry.suffixSub).font(Self.subFont).baselineOffset(-4)
        } else {
            Text(label).font(Self.baseFont)
        }
    }
}
