import Foundation

/// A collection of `Param`s keyed by label (Java: `ParamDatabase`). Keeps insertion order,
/// so iteration order is stable. The database does not retain-cycle with its params
/// (params hold it weakly), so keep a strong reference to it for as long as you use them.
public final class ParamDatabase: Sequence {
    private var table: [String: Param] = [:]
    private var order: [String] = []

    public init() {}

    public var count: Int { table.count }
    public var isEmpty: Bool { table.isEmpty }
    public var labels: [String] { order }

    public subscript(label: String) -> Param? { table[label] }

    /// Adds (or replaces) a param under its label. Labels must be unique and never change.
    public func add(_ param: Param) {
        if table.updateValue(param, forKey: param.label) == nil {
            order.append(param.label)
        }
    }

    public func remove(_ label: String) {
        if table.removeValue(forKey: label) != nil {
            order.removeAll { $0 == label }
        }
    }

    public func removeAll() {
        table.removeAll()
        order.removeAll()
    }

    public func makeIterator() -> IndexingIterator<[Param]> {
        order.compactMap { table[$0] }.makeIterator()
    }

    /// Call once after all params have been created (Java: `AutoParam.linkAllParams`).
    /// Verifies every method input exists, then wires up the dependency links.
    public func linkAll() throws {
        for p in self { try p.validateMethods() }
        for p in self { p.linkToParents() }
    }

    /// Makes every param undefined and auto-calculating again (Java: `clearAllParams`).
    public func clearAll() throws {
        for p in self { try p.clear() }
    }
}
