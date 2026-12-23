import Foundation
import ParamTools
import ParamToolsUI
import Cone

/// The contents of one window: its parameter database, plus undo. Nothing is saved to a file.
public final class ConeDocument: ObservableObject, ParamDocument {

    public let database: ParamDatabase

    public init() {
        do {
            database = try ConeDatabase.make()
        } catch {
            preconditionFailure("The parameter database could not be set up: \(error)")
        }
    }

    // `enter` and `setManual` come from `ParamDocument`.

    /// The "Clear All" button: everything is cleared and gamma goes back to that of air. Undoable.
    public func clearAll(undoManager: UndoManager?) throws {
        // Only what had been typed needs restoring; the rest is calculated from it.
        let inputs = ConeDatabase.inputs.compactMap { database[$0] }.filter { $0.isManuallyInput }
        let previous = inputs.map { $0.snapshot() }
        try reset()
        registerClearUndo(inputs, previous, undoManager: undoManager)
    }

    private func reset() throws {
        try database.clearAll()
        try database["gamma"]?.enter(ConeDatabase.defaultGamma)
    }

    private func registerClearUndo(_ inputs: [Param], _ previous: [Param.Snapshot],
                                   undoManager: UndoManager?) {
        guard let undoManager else { return }
        undoManager.registerUndo(withTarget: self) { document in
            for (param, snapshot) in zip(inputs, previous) {
                try? param.restore(snapshot)
            }
            undoManager.registerUndo(withTarget: document) { document in
                try? document.reset()
                document.registerClearUndo(inputs, previous, undoManager: undoManager)
            }
            undoManager.setActionName("Clear All")
        }
        undoManager.setActionName("Clear All")
    }
}
