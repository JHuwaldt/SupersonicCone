import Foundation
import Combine

/// A single parameter. Merges Java's `Param` + `AdvParam` + `AutoParam`.
///
/// State model (same as the Java):
///  - a parameter is either *defined* (has a value) or *undefined* (`value == nil`);
///  - it is either *manually input* or *auto-calculated* from other parameters via one of its `methods`;
///  - when a parameter changes, the parameters that depend on it are told to recompute,
///    and so on down the chain (`updateChildren`).
///
/// SwiftUI observes `value`, `unit` and `isManuallyInput` through `ObservableObject`.
/// Keep all access on the main thread.
public final class Param: ObservableObject, Identifiable {

    // MARK: Identity and metadata

    public let label: String
    public var id: String { label }
    /// Java `AdvParam.description`; used for tooltips and undo names.
    public var summary: String?
    /// Name of an image asset to show in place of the text label.
    public var symbolName: String?
    /// Name of the bundled HTML help file for this parameter, if any.
    public var helpPage: String?
    /// Optional check run on every user-entered value.
    public var verifier: ParamVerifier?

    // MARK: State

    /// Value in the current `unit`; `nil` means undefined (Java used NaN plus a flag).
    @Published public private(set) var value: Double? = nil
    @Published public private(set) var unit: Dimension
    @Published private var manualFlag = false

    public let availableUnits: [Dimension]
    public let methods: [any ParamMethod]

    // MARK: Dependency graph

    private var currentMethodIndex: Int?
    private weak var database: ParamDatabase?
    private var observers: [WeakParam] = []
    private struct WeakParam { weak var param: Param? }
    /// Params that always have a value directly tied to this one's (see `makeEquivalent`).
    private var equivalentLinks: [WeakParam] = []

    // MARK: Init

    /// Creates the parameter and registers it in `database`.
    /// Call `database.linkAll()` once all parameters exist.
    public init(label: String,
                unit: Dimension,
                availableUnits: [Dimension]? = nil,
                methods: [any ParamMethod] = [],
                in database: ParamDatabase) {
        precondition(!label.isEmpty, "Param requires a label")
        let units = availableUnits ?? [unit]
        precondition(units.allSatisfy { $0.isCompatible(with: unit) },
                     "Param(\(label)): available units must all measure the same quantity")
        self.label = label
        // Java `useListedUnit`: the unit must be one the pop-up menu offers, so the menu and the
        // displayed value agree. Otherwise use the first listed unit.
        self.unit = units.contains(unit) ? unit : units[0]
        self.availableUnits = units
        self.methods = methods
        self.database = database
        database.add(self)
    }

    // MARK: Read-only state

    public var isDefined: Bool { value != nil }

    /// The params declared equivalent to this one. Entering a value here releases any of them
    /// that was an input.
    public var equivalents: [Param] { equivalentLinks.compactMap { $0.param } }

    /// Declares that the params are different forms of the same quantity (such as a full wing
    /// span and a wing panel span). When any one of them is manually input, the others are
    /// switched back to being automatically calculated. Each should have a method that
    /// calculates it from the others. (Java: `AutoParam.makeEquivalent`.)
    public static func makeEquivalent(_ params: [Param]) {
        for param in params {
            for other in params where other !== param {
                param.equivalentLinks.append(WeakParam(param: other))
            }
        }
    }

    public var quantity: Quantity? {
        value.map { Quantity(value: $0, unit: unit) }
    }

    /// No methods at all: the user is the only possible source of this value.
    public var isManualOnly: Bool { methods.isEmpty }

    /// Drives the "Manually Input" check box.
    public var isManuallyInput: Bool { manualFlag || isManualOnly }

    // MARK: Public actions (what the UI calls)

    /// The user typed a value (`nil` = they blanked the field).
    /// Returns a message to show the user if the verifier corrected or rejected the value.
    /// On a calculation error the parameter is rolled back to undefined/auto and the error is thrown.
    ///
    /// The UI should decide whether the text really changed (Java compared the old and new
    /// values rounded to the display format) and only call this when it did.
    @discardableResult
    public func enter(_ newValue: Double?) throws -> String? {
        // Blank (or NaN): becomes undefined and manual.
        guard let entered = newValue, !entered.isNaN else {
            if isDefined {
                try makeManuallyInput()
                try makeUndefined()
            }
            return nil
        }

        var accepted = entered
        var notice: String?

        if let verifier {
            switch verifier(Quantity(value: entered, unit: unit)) {
            case .valid:
                break
            case let .corrected(q, message):
                guard unit.isCompatible(with: q.unit) else {
                    throw ParamError.incompatibleUnits(param: label)
                }
                accepted = q.value(in: unit)
                notice = message
            case let .rejected(message):
                // Java cleared the parameter here but left an auto parameter unlinked from
                // its inputs (looks like an oversight). We fall back to the calculated value.
                try makeUndefined()
                if !isManuallyInput { try makeAutoAndUpdate() }
                return message
            }
        }

        value = accepted
        do {
            try makeManuallyInput()
            try updateChildren()
        } catch {
            try? makeUndefined()
            makeAuto()
            throw error
        }
        return notice
    }

    /// The "Manually Input" check box was toggled.
    public func setManual(_ manual: Bool) throws {
        guard !isManualOnly else { return }
        if manual {
            try makeManuallyInput()
        } else {
            try makeUndefined()
            try makeAutoAndUpdate()
        }
    }

    /// The units pop-up changed. Converts the displayed value; physical value is unchanged,
    /// so dependents are not recalculated.
    public func changeUnit(to newUnit: Dimension) {
        guard newUnit != unit, availableUnits.contains(newUnit), newUnit.isCompatible(with: unit) else { return }
        if let v = value {
            value = Quantity(value: v, unit: unit).value(in: newUnit)
        }
        unit = newUnit
    }

    /// Make undefined and return to auto-calculation (used by `ParamDatabase.clearAll`).
    public func clear() throws {
        if isDefined {
            try makeUndefined()
            try makeAutoAndUpdate()
        }
    }

    /// Loads a value read from a saved file (Java: `makeManuallyInput(); set(p); updateChildren()`).
    /// The parameter becomes manually input and the value is converted into the parameter's
    /// CURRENT unit. No verifier is run, as in the Java file reader.
    public func load(_ quantity: Quantity) throws {
        guard unit.isCompatible(with: quantity.unit) else {
            throw ParamError.incompatibleUnits(param: label)
        }
        let v = quantity.value(in: unit)
        try makeManuallyInput()
        if v.isNaN {
            try makeUndefined()
        } else {
            value = v
        }
        try updateChildren()
    }

    // MARK: Undo / redo support

    /// Captured state for undo/redo. Take one before an edit and one after; undo restores
    /// the first, redo restores the second. Replaces Java's `AutoParamEdit`.
    public struct Snapshot {
        fileprivate let quantity: Quantity?
        fileprivate let wasManual: Bool
    }

    public func snapshot() -> Snapshot {
        Snapshot(quantity: quantity, wasManual: isManuallyInput)
    }

    public func restore(_ s: Snapshot) throws {
        if s.wasManual {
            try makeManuallyInput()
            if let q = s.quantity, unit.isCompatible(with: q.unit) {
                value = q.value(in: unit)
            } else {
                try makeUndefined()
            }
            try updateChildren()
        } else {
            try makeUndefined()
            try makeAutoAndUpdate()
        }
    }

    // MARK: State transitions (ports of the AutoParam methods)

    func makeUndefined() throws {
        guard isDefined else { return }
        value = nil
        try updateChildren()                     // tell dependents we're undefined
        if currentMethodIndex != nil { clearCurrentMethod() }
    }

    private func makeManuallyInput() throws {
        manualFlag = true
        clearCurrentMethod()                     // a manual parameter depends on nothing

        // An equivalent parameter may not also be an input, or the two could disagree.
        for other in equivalents where other.manualFlag {
            try other.makeUndefined()
            try other.makeAutoAndUpdate()
        }
    }

    private func makeAuto() {
        guard !isManualOnly else { return }
        manualFlag = false
        linkToParents()
    }

    private func makeAutoAndUpdate() throws {
        makeAuto()
        try updateValue()
        try updateChildren()
    }

    // MARK: Calculation

    /// Finds a usable method, preferring the current one (Java: `isAvailable`).
    /// Side effect: switches `currentMethodIndex` and relinks if it picks a different method.
    private func selectMethod() -> Bool {
        guard let db = database, !db.isEmpty else { return false }

        func ready(_ m: any ParamMethod) -> Bool {
            m.inputLabels.allSatisfy { db[$0]?.isDefined == true } && m.validInputs(db)
        }

        if let idx = currentMethodIndex, ready(methods[idx]) { return true }

        for (j, m) in methods.enumerated() where j != currentMethodIndex {
            if ready(m) {
                clearCurrentMethod()
                currentMethodIndex = j
                linkToParents()
                return true
            }
        }
        return false
    }

    private func updateValue() throws {
        guard !isManuallyInput else { return }

        guard selectMethod(), let idx = currentMethodIndex, let db = database else {
            // Auto parameter whose inputs aren't available: it must be undefined.
            if isDefined {
                try makeUndefined()
                makeAuto()
            }
            return
        }

        let method = methods[idx]
        let inputs = method.inputLabels.compactMap { db[$0]?.quantity }

        let result: Quantity
        do {
            result = try method.calc(inputs)
        } catch {
            try? makeUndefined()
            makeAuto()
            throw ParamError.calculationFailed(param: label, underlying: error)
        }

        guard unit.isCompatible(with: result.unit) else {
            try? makeUndefined()
            makeAuto()
            throw ParamError.incompatibleUnits(param: label)
        }

        let newValue = result.value(in: unit)
        guard newValue.isFinite else {
            // e.g. divide by zero: treat as "can't be calculated".
            if isDefined {
                try makeUndefined()
                makeAuto()
            }
            return
        }

        if !isSameValue(newValue) {
            value = newValue
            try updateChildren()
        }
    }

    /// True if `newValue` is the current value to within round-off. Parameters that are linked
    /// both ways, possibly in different units, rely on this to stop updating each other.
    private func isSameValue(_ newValue: Double) -> Bool {
        guard let old = value else { return false }
        return abs(old - newValue) <= 1e-12 * max(1, abs(old), abs(newValue))
    }

    // MARK: Observer plumbing (replaces java.util.Observable / Observer)

    private func addObserver(_ child: Param) {
        guard !observers.contains(where: { $0.param === child }) else { return }
        observers.append(WeakParam(param: child))
    }

    private func removeObserver(_ child: Param) {
        observers.removeAll { $0.param === child || $0.param == nil }
    }

    /// Tell everything that depends on this parameter to recompute.
    /// java.util.Observable notifies in REVERSE order of registration; we match that so
    /// results can be compared against the Java version. Don't write methods that rely on order.
    private func updateChildren() throws {
        let snapshot = observers.reversed().compactMap { $0.param }
        for child in snapshot {
            try child.parentChanged(self)
        }
    }

    /// Java: `AutoParam.update(Observable, Object)`.
    private func parentChanged(_ parent: Param) throws {
        if !parent.isDefined && isDefined {
            try makeUndefined()                  // an input vanished, so we can't be valid
            makeAuto()
        }
        try updateValue()
    }

    // MARK: Linking

    /// A parameter observes its current method's inputs; with no current method it observes
    /// the inputs of ALL its methods (so it hears about any that might make it calculable).
    /// Manual parameters observe nothing.
    func linkToParents() { setLinks(add: true) }
    private func clearCurrentMethod() {
        setLinks(add: false)
        currentMethodIndex = nil
    }

    private func setLinks(add: Bool) {
        let labels: [String]
        if let idx = currentMethodIndex {
            labels = methods[idx].inputLabels
        } else {
            labels = methods.flatMap { $0.inputLabels }
        }
        var seen = Set<String>()
        for input in labels where seen.insert(input).inserted {
            guard let parent = database?[input] else { continue }
            if add { parent.addObserver(self) } else { parent.removeObserver(self) }
        }
    }

    /// Java: `checkMethods`. Every input label must exist in the database.
    func validateMethods() throws {
        for m in methods {
            for input in m.inputLabels where database?[input] == nil {
                throw ParamError.inputNotFound(input: input,
                                               method: String(describing: type(of: m)),
                                               param: label)
            }
        }
    }
}
