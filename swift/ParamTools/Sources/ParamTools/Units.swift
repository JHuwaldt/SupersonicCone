import Foundation

/// A value with a unit. Replaces the Java `Parameter<Q>` for passing values into and out of
/// calculation methods. (Foundation's `Measurement` cannot multiply/divide across dimensions,
/// so methods pull out plain doubles in the units they want and return a new `Quantity`.)
public typealias Quantity = Measurement<Dimension>

public extension Dimension {
    /// True if both units measure the same kind of thing (length vs. length, etc.).
    /// Foundation does NOT check this for you when converting, so always check first.
    ///
    /// Units are compared by the base unit of their class, not by the class itself: Foundation's
    /// own units (`UnitLength.meters`) are instances of a private subclass, so a `UnitLength`
    /// made with `init(symbol:converter:)` has a different class but measures the same thing.
    func isCompatible(with other: Dimension) -> Bool {
        type(of: self).baseUnit() === type(of: other).baseUnit()
    }
}

public extension Measurement where UnitType == Dimension {
    /// The value expressed in `unit`. Caller must make sure the units are compatible.
    func value(in unit: Dimension) -> Double {
        converted(to: unit).value
    }
}

/// Dimensionless quantities (aspect ratio, taper ratio, ...), which Foundation lacks.
public class UnitRatio: Dimension, @unchecked Sendable {
    public static let unity   = UnitRatio(symbol: "", converter: UnitConverterLinear(coefficient: 1))
    public static let percent = UnitRatio(symbol: "%", converter: UnitConverterLinear(coefficient: 0.01))

    public override class func baseUnit() -> Self { unity as! Self }
}

// MARK: - Unit-checked access for calculation methods

/// Thrown when a method is handed a parameter whose units are the wrong kind
/// (e.g. a length where it expects an area). This is a wiring mistake in the parameter setup;
/// the engine reports it as a calculation failure instead of silently producing garbage.
public struct UnitMismatch: Error, LocalizedError {
    public let expected: String
    public let actual: String
    public var errorDescription: String? {
        "Expected a quantity measured in \(expected), but got one measured in \(actual)."
    }
}

public extension Measurement where UnitType == Dimension {

    /// The value in `unit`, or throws `UnitMismatch` if the units measure different things.
    func checked(_ unit: Dimension) throws -> Double {
        guard self.unit.isCompatible(with: unit) else {
            throw UnitMismatch(expected: String(describing: type(of: unit)),
                               actual: String(describing: type(of: self.unit)))
        }
        return value(in: unit)
    }

    // Readers: use these inside `calc` closures (put one `try` at the front of the expression).
    var meters: Double        { get throws { try checked(UnitLength.meters) } }
    var squareMeters: Double  { get throws { try checked(UnitArea.squareMeters) } }
    var radians: Double       { get throws { try checked(UnitAngle.radians) } }
    var dimensionless: Double { get throws { try checked(UnitRatio.unity) } }

    // Builders for a method's result.
    static func length(_ meters: Double) -> Quantity { Quantity(value: meters, unit: UnitLength.meters) }
    static func area(_ squareMeters: Double) -> Quantity { Quantity(value: squareMeters, unit: UnitArea.squareMeters) }
    static func angle(_ radians: Double) -> Quantity { Quantity(value: radians, unit: UnitAngle.radians) }
    static func ratio(_ x: Double) -> Quantity { Quantity(value: x, unit: UnitRatio.unity) }
}
