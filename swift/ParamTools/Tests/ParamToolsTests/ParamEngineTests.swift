import XCTest
@testable import ParamTools

/// A tiny wing network with the same shape as the real app's:
///   span b [length], area S [area], aspect ratio AR [ratio], mean chord c [length]
/// where AR = b²/S, c = S/b, and each parameter can be solved from any two of the others.
final class ParamEngineTests: XCTestCase {

    // Units
    private let L = UnitLength.meters
    private let A = UnitArea.squareMeters
    private let R = UnitRatio.unity

    private func len(_ x: Double) -> Quantity { Quantity(value: x, unit: UnitLength.meters) }
    private func area(_ x: Double) -> Quantity { Quantity(value: x, unit: UnitArea.squareMeters) }
    private func ratio(_ x: Double) -> Quantity { Quantity(value: x, unit: UnitRatio.unity) }

    private func m(_ q: Quantity) -> Double { q.value(in: UnitLength.meters) }
    private func a(_ q: Quantity) -> Double { q.value(in: UnitArea.squareMeters) }
    private func r(_ q: Quantity) -> Double { q.value(in: UnitRatio.unity) }

    private struct Wing {
        let db: ParamDatabase
        let b: Param, S: Param, AR: Param, c: Param
    }

    private func makeWing() throws -> Wing {
        let db = ParamDatabase()

        let b = Param(label: "b", unit: L,
                      availableUnits: [UnitLength.meters, UnitLength.feet, UnitLength.inches],
                      methods: [
                        ClosureParamMethod(inputs: ["AR", "S"]) { [self] q in len((r(q[0]) * a(q[1])).squareRoot()) },
                        ClosureParamMethod(inputs: ["S", "c"])  { [self] q in len(a(q[0]) / m(q[1])) },
                      ], in: db)

        let S = Param(label: "S", unit: A,
                      availableUnits: [UnitArea.squareMeters, UnitArea.squareFeet],
                      methods: [
                        ClosureParamMethod(inputs: ["b", "AR"]) { [self] q in area(m(q[0]) * m(q[0]) / r(q[1])) },
                        ClosureParamMethod(inputs: ["b", "c"])  { [self] q in area(m(q[0]) * m(q[1])) },
                      ], in: db)

        let AR = Param(label: "AR", unit: R,
                       methods: [
                        ClosureParamMethod(inputs: ["b", "S"]) { [self] q in ratio(m(q[0]) * m(q[0]) / a(q[1])) },
                        ClosureParamMethod(inputs: ["b", "c"]) { [self] q in ratio(m(q[0]) / m(q[1])) },
                       ], in: db)

        let c = Param(label: "c", unit: L,
                      methods: [
                        ClosureParamMethod(inputs: ["S", "b"])  { [self] q in len(a(q[0]) / m(q[1])) },
                        ClosureParamMethod(inputs: ["b", "AR"]) { [self] q in len(m(q[0]) / r(q[1])) },
                      ], in: db)

        try db.linkAll()
        return Wing(db: db, b: b, S: S, AR: AR, c: c)
    }

    // MARK: Tests

    func testDerivesRemainingParametersFromTwoInputs() throws {
        let w = try makeWing()
        try w.b.enter(10)
        XCTAssertNil(w.AR.value, "one input is not enough")
        try w.S.enter(20)

        XCTAssertEqual(try XCTUnwrap(w.AR.value), 5, accuracy: 1e-9)
        XCTAssertEqual(try XCTUnwrap(w.c.value), 2, accuracy: 1e-9)
        XCTAssertTrue(w.b.isManuallyInput)
        XCTAssertFalse(w.AR.isManuallyInput)
    }

    func testDifferentPairOfInputsGivesSameAnswer() throws {
        let w = try makeWing()
        try w.b.enter(10)
        try w.c.enter(2)

        XCTAssertEqual(try XCTUnwrap(w.S.value), 20, accuracy: 1e-9)
        XCTAssertEqual(try XCTUnwrap(w.AR.value), 5, accuracy: 1e-9)
    }

    func testBlankingAnInputCascadesUndefinedToDependents() throws {
        let w = try makeWing()
        try w.b.enter(10)
        try w.S.enter(20)

        try w.b.enter(nil)

        XCTAssertNil(w.b.value)
        XCTAssertNil(w.AR.value)
        XCTAssertNil(w.c.value)
        XCTAssertEqual(try XCTUnwrap(w.S.value), 20, accuracy: 1e-9, "manual values are left alone")
    }

    func testChangingAnInputRecalculatesDependents() throws {
        let w = try makeWing()
        try w.b.enter(10)
        try w.S.enter(20)

        try w.b.enter(20)

        XCTAssertEqual(try XCTUnwrap(w.AR.value), 20, accuracy: 1e-9)   // 400 / 20
        XCTAssertEqual(try XCTUnwrap(w.c.value), 1, accuracy: 1e-9)     // 20 / 20
    }

    func testUnitChangeConvertsDisplayValueWithoutRecalculating() throws {
        let w = try makeWing()
        try w.b.enter(10)
        try w.S.enter(20)

        w.b.changeUnit(to: UnitLength.feet)

        XCTAssertEqual(try XCTUnwrap(w.b.value), 32.8084, accuracy: 1e-3)
        XCTAssertEqual(try XCTUnwrap(w.AR.value), 5, accuracy: 1e-9)
        XCTAssertTrue(w.b.isManuallyInput)
    }

    func testEnteringInDifferentUnitsFeedsDependentsCorrectly() throws {
        let w = try makeWing()
        w.b.changeUnit(to: UnitLength.feet)
        try w.b.enter(32.8084)        // ≈ 10 m
        try w.S.enter(20)

        XCTAssertEqual(try XCTUnwrap(w.AR.value), 5, accuracy: 1e-3)
    }

    func testUncheckingManualWhenValueCannotBeDerivedLeavesItUndefined() throws {
        let w = try makeWing()
        try w.b.enter(10)
        try w.S.enter(20)

        try w.S.setManual(false)

        XCTAssertNil(w.S.value)
        XCTAssertNil(w.AR.value)
        XCTAssertNil(w.c.value)
        XCTAssertFalse(w.S.isManuallyInput)
        XCTAssertEqual(try XCTUnwrap(w.b.value), 10, accuracy: 1e-9)
    }

    func testRejectedValueIsDiscardedAndMessageReturned() throws {
        let w = try makeWing()
        w.b.verifier = { [self] q in m(q) < 0 ? .rejected(message: "Span must be positive.") : .valid }

        let message = try w.b.enter(-5)

        XCTAssertEqual(message, "Span must be positive.")
        XCTAssertNil(w.b.value)
    }

    func testCorrectedValueIsStoredAndMessageReturned() throws {
        let w = try makeWing()
        w.b.verifier = { [self] q in
            m(q) > 100 ? .corrected(len(100), message: "Limited to 100 m.") : .valid
        }

        let message = try w.b.enter(250)

        XCTAssertEqual(message, "Limited to 100 m.")
        XCTAssertEqual(try XCTUnwrap(w.b.value), 100, accuracy: 1e-9)
    }

    func testSnapshotRestoreUndoesAndRedoesAnEdit() throws {
        let w = try makeWing()
        try w.S.enter(20)

        let before = w.b.snapshot()
        try w.b.enter(10)
        let after = w.b.snapshot()
        XCTAssertEqual(try XCTUnwrap(w.AR.value), 5, accuracy: 1e-9)

        try w.b.restore(before)                       // undo
        XCTAssertNil(w.b.value)
        XCTAssertNil(w.AR.value)

        try w.b.restore(after)                        // redo
        XCTAssertEqual(try XCTUnwrap(w.b.value), 10, accuracy: 1e-9)
        XCTAssertEqual(try XCTUnwrap(w.AR.value), 5, accuracy: 1e-9)
    }

    func testCalculationErrorRollsBackTheEdit() throws {
        let db = ParamDatabase()
        struct Boom: Error {}
        let x = Param(label: "x", unit: UnitRatio.unity, in: db)
        _ = Param(label: "y", unit: UnitRatio.unity,
                  methods: [ClosureParamMethod(inputs: ["x"]) { _ in throw Boom() }], in: db)
        try db.linkAll()

        XCTAssertThrowsError(try x.enter(3))
        XCTAssertNil(x.value, "the edit that triggered the failure is rolled back")
    }

    func testMissingInputLabelIsReportedAtLinkTime() {
        let db = ParamDatabase()
        _ = Param(label: "y", unit: UnitRatio.unity,
                  methods: [ClosureParamMethod(inputs: ["nope"]) { _ in Quantity(value: 0, unit: UnitRatio.unity) }],
                  in: db)
        XCTAssertThrowsError(try db.linkAll())
    }

    func testClearAllResetsEverythingToAuto() throws {
        let w = try makeWing()
        try w.b.enter(10)
        try w.S.enter(20)

        try w.db.clearAll()

        for p in w.db { XCTAssertNil(p.value, p.label) }
        XCTAssertFalse(w.b.isManuallyInput)

        // And the network still works afterwards.
        try w.b.enter(10)
        try w.S.enter(20)
        XCTAssertEqual(try XCTUnwrap(w.AR.value), 5, accuracy: 1e-9)
    }

    // MARK: Equivalent parameters and two-way links

    /// Two parameters for one length, in different units, each calculated from the other.
    private func linkedPair() throws -> (ParamDatabase, Param, Param) {
        let db = ParamDatabase()
        func copy(_ input: String) -> ClosureParamMethod { ClosureParamMethod(inputs: [input]) { $0[0] } }
        let a = Param(label: "a", unit: UnitLength.feet, methods: [copy("b")], in: db)
        let b = Param(label: "b", unit: UnitLength.meters, methods: [copy("a")], in: db)
        try db.linkAll()
        Param.makeEquivalent([a, b])
        return (db, a, b)
    }

    func testEnteringOneEquivalentReleasesTheOther() throws {
        let (db, a, b) = try linkedPair()
        try a.enter(10.1)
        try b.enter(2)
        XCTAssertTrue(b.isManuallyInput)
        XCTAssertFalse(a.isManuallyInput)
        XCTAssertEqual(try XCTUnwrap(a.value), 2 / 0.3048, accuracy: 1e-9)

        try a.enter(10.1)                                 // and back again, without looping
        XCTAssertFalse(b.isManuallyInput)
        XCTAssertEqual(try XCTUnwrap(b.value), 10.1 * 0.3048, accuracy: 1e-9)
        withExtendedLifetime(db) {}
    }

}
