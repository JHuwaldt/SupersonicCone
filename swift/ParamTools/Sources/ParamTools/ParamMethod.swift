import Foundation

/// One way of calculating a parameter from other parameters (Java: `ParamMethod`).
public protocol ParamMethod {
    /// Labels of the parameters this method needs, in the order `calc` receives them.
    var inputLabels: [String] { get }

    /// True if the current input values are appropriate for this method
    /// (e.g. within a valid range). Default: always true.
    func validInputs(_ db: ParamDatabase) -> Bool

    /// Calculates the value. Inputs arrive in the same order as `inputLabels`.
    /// Throwing marks the calculation as failed; the error is reported to the caller
    /// that triggered the update.
    func calc(_ inputs: [Quantity]) throws -> Quantity
}

public extension ParamMethod {
    func validInputs(_ db: ParamDatabase) -> Bool { true }
}

/// Convenience for defining a method with a closure instead of a new type.
public struct ClosureParamMethod: ParamMethod {
    public let inputLabels: [String]
    private let validator: ((ParamDatabase) -> Bool)?
    private let body: ([Quantity]) throws -> Quantity

    public init(inputs: [String],
                valid: ((ParamDatabase) -> Bool)? = nil,
                calc: @escaping ([Quantity]) throws -> Quantity) {
        self.inputLabels = inputs
        self.validator = valid
        self.body = calc
    }

    public func validInputs(_ db: ParamDatabase) -> Bool { validator?(db) ?? true }
    public func calc(_ inputs: [Quantity]) throws -> Quantity { try body(inputs) }
}

/// Result of checking a user-entered value (Java: `ParamVerifier.check`).
/// The verifier no longer shows dialogs itself; it returns a message and the UI presents it.
public enum Verification {
    case valid
    case corrected(Quantity, message: String?)
    case rejected(message: String?)
}

public typealias ParamVerifier = (Quantity) -> Verification

public enum ParamError: Error, LocalizedError {
    case inputNotFound(input: String, method: String, param: String)
    case incompatibleUnits(param: String)
    case calculationFailed(param: String, underlying: Error)

    public var errorDescription: String? {
        switch self {
        case let .inputNotFound(input, method, param):
            return "Input \"\(input)\" of method \"\(method)\" of parameter \"\(param)\" was not found."
        case let .incompatibleUnits(param):
            return "The units returned for \"\(param)\" are not compatible with its own units."
        case let .calculationFailed(param, underlying):
            return "The value entered caused an error in calculating \(param). (\(underlying.localizedDescription))"
        }
    }
}
