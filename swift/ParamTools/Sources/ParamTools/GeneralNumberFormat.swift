import Foundation

/// Port of Java's `GeneralFormat` plus the typing checks `DecimalField` relied on.
///
/// Display: whole numbers print as integers ("10"); everything else prints with up to 6
/// significant digits, switching to scientific notation for very small or large values.
/// Unlike Java's `%g`, trailing zeros are trimmed, so 0.5 shows as "0.5" and
/// 15.000000000000002 shows as "15". Set `trimsTrailingZeros` to false for the Java look
/// ("0.500000", "15.0000").
public struct GeneralNumberFormat {
    public var locale: Locale
    public var precision = 6
    public var trimsTrailingZeros = true

    public init(locale: Locale = .current) {
        self.locale = locale
    }

    private var decimalSeparator: String { locale.decimalSeparator ?? "." }

    // MARK: Formatting

    public func string(from x: Double) -> String {
        if x.isNaN { return "NaN" }
        if x.isInfinite { return x < 0 ? "-Infinity" : "Infinity" }
        if abs(x) < 9.2e18, x.rounded(.towardZero) == x { return String(Int64(x)) }

        // Round to `precision` significant digits and look at the exponent of the rounded value
        // (Java: decimal notation if 1e-4 <= rounded < 10^precision, else scientific).
        let scientific = String(format: "%.\(precision - 1)e", x)
        let exponent = Int(scientific.split(separator: "e")[1]) ?? 0
        // Format with plain C rules, then swap in the locale's decimal separator ourselves.
        // (Passing the locale to String(format:) also inserts grouping separators: "123,457".)
        var text: String
        if exponent >= -4 && exponent < precision {
            text = String(format: "%.\(precision - 1 - exponent)f", x)
        } else {
            text = scientific
        }
        if decimalSeparator != "." {
            text = text.replacingOccurrences(of: ".", with: decimalSeparator)
        }
        return trimsTrailingZeros ? trimmed(text) : text
    }

    /// "0.500000" -> "0.5", "15.0000" -> "15", "1.23400e-05" -> "1.234e-05", "1.00000e+06" -> "1e+06".
    /// Text with no decimal separator (e.g. "123457") is left alone.
    private func trimmed(_ text: String) -> String {
        let separator = decimalSeparator
        var mantissa = text
        var exponent = ""
        if let e = text.firstIndex(of: "e") {
            mantissa = String(text[..<e])
            exponent = String(text[e...])
        }
        guard mantissa.contains(separator) else { return text }
        while mantissa.hasSuffix("0") { mantissa.removeLast() }
        if mantissa.hasSuffix(separator) { mantissa.removeLast(separator.count) }
        return mantissa + exponent
    }

    // MARK: Parsing

    /// Accepts "+" signs, "E" or "D" exponents and the locale's decimal separator.
    /// Returns nil for anything that isn't a complete number (including a lone "-" or ".").
    public func number(from text: String) -> Double? {
        var s = text.trimmingCharacters(in: .whitespaces)
        s = s.replacingOccurrences(of: "+", with: "")
        s = s.replacingOccurrences(of: "D", with: "E").replacingOccurrences(of: "d", with: "E")
        if decimalSeparator != "." { s = s.replacingOccurrences(of: decimalSeparator, with: ".") }
        guard !s.isEmpty,
              s.range(of: "^[0-9eE.-]+$", options: .regularExpression) != nil,
              let v = Double(s), v.isFinite else { return nil }
        return v
    }

    /// True if `text` could still become a valid number as the user keeps typing
    /// (what Java's FormattedDocument enforced keystroke by keystroke).
    public func isAcceptablePartial(_ text: String) -> Bool {
        let sep = NSRegularExpression.escapedPattern(for: decimalSeparator)
        let plain = "^[+-]?[0-9]*(\(sep)[0-9]*)?$"
        let withExponent = "^[+-]?([0-9]+(\(sep)[0-9]*)?|\(sep)[0-9]+)[eEdD][+-]?[0-9]*$"
        return text.range(of: plain, options: .regularExpression) != nil
            || text.range(of: withExponent, options: .regularExpression) != nil
    }

    /// The value as the user sees it: formatted, then parsed back. The Java input panel compares
    /// values in this rounded form to tell whether the user really changed a field.
    public func roundedToDisplay(_ x: Double) -> Double {
        number(from: string(from: x)) ?? x
    }
}
