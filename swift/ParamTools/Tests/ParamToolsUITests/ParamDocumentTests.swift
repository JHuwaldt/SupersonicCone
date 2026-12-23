import XCTest
import ParamTools
@testable import ParamToolsUI

/// The undo steps `ParamDocument` gives every app. A small network: a and b are the same
/// quantity in different units (equivalents), c = 2a.
final class ParamDocumentTests: XCTestCase {

    private final class TestDocument: ParamDocument {
        let db = ParamDatabase()
        let a: Param, b: Param, c: Param

        init() throws {
            let m = UnitLength.meters
            a = Param(label: "a", unit: m, methods: [
                ClosureParamMethod(inputs: ["b"]) { q in .length(try q[0].meters) },
                ClosureParamMethod(inputs: ["c"]) { q in .length(try q[0].meters / 2) },
            ], in: db)
            b = Param(label: "b", unit: m, methods: [
                ClosureParamMethod(inputs: ["a"]) { q in .length(try q[0].meters) },
            ], in: db)
            c = Param(label: "c", unit: m, methods: [
                ClosureParamMethod(inputs: ["a"]) { q in .length(try q[0].meters * 2) },
            ], in: db)
            Param.makeEquivalent([a, b])
            try db.linkAll()
        }
    }

    private func makeUndoManager() -> UndoManager {
        let manager = UndoManager()
        manager.groupsByEvent = false          // no run loop in a unit test: we group by hand
        return manager
    }

    /// One user action = one undo group.
    private func action(_ manager: UndoManager, _ body: () throws -> Void) rethrows {
        manager.beginUndoGrouping()
        defer { manager.endUndoGrouping() }
        try body()
    }

    func testEditCanBeUndoneAndRedone() throws {
        let doc = try TestDocument()
        let undo = makeUndoManager()

        try action(undo) { try doc.enter(10, into: doc.a, undoManager: undo) }
        XCTAssertEqual(doc.a.value, 10)
        XCTAssertEqual(try XCTUnwrap(doc.c.value), 20, accuracy: 1e-9)
        XCTAssertTrue(undo.canUndo)

        undo.undo()
        XCTAssertNil(doc.a.value)
        XCTAssertNil(doc.c.value)
        XCTAssertTrue(undo.canRedo)

        undo.redo()
        XCTAssertEqual(doc.a.value, 10)
        XCTAssertEqual(try XCTUnwrap(doc.c.value), 20, accuracy: 1e-9)
    }

    func testUndoNamesTheParameter() throws {
        let doc = try TestDocument()
        let undo = makeUndoManager()
        try action(undo) { try doc.enter(3, into: doc.c, undoManager: undo) }
        XCTAssertEqual(undo.undoActionName, "Change c")
    }

    func testToggleManualIsUndoable() throws {
        let doc = try TestDocument()
        let undo = makeUndoManager()
        try action(undo) { try doc.enter(5, into: doc.a, undoManager: undo) }
        XCTAssertTrue(doc.c.isDefined)
        XCTAssertFalse(doc.c.isManuallyInput)

        try action(undo) { try doc.setManual(true, for: doc.c, undoManager: undo) }
        XCTAssertTrue(doc.c.isManuallyInput)

        undo.undo()
        XCTAssertFalse(doc.c.isManuallyInput)
        undo.redo()
        XCTAssertTrue(doc.c.isManuallyInput)
    }

    func testUndoRestoresAReleasedEquivalent() throws {
        let doc = try TestDocument()
        let undo = makeUndoManager()
        try action(undo) { try doc.enter(4, into: doc.a, undoManager: undo) }
        XCTAssertTrue(doc.a.isManuallyInput)

        // Typing b releases a (they are the same quantity).
        try action(undo) { try doc.enter(6, into: doc.b, undoManager: undo) }
        XCTAssertFalse(doc.a.isManuallyInput)
        XCTAssertEqual(try XCTUnwrap(doc.a.value), 6, accuracy: 1e-9)

        undo.undo()
        XCTAssertTrue(doc.a.isManuallyInput)
        XCTAssertEqual(try XCTUnwrap(doc.a.value), 4, accuracy: 1e-9)
    }

    func testWorksWithoutAnUndoManager() throws {
        let doc = try TestDocument()
        try doc.enter(2, into: doc.a, undoManager: nil)
        XCTAssertEqual(doc.a.value, 2)
    }
}
