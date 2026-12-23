import Foundation
import ParamTools

/// A document that owns a `ParamDatabase` and applies the user's edits to it. `ParamRowView`
/// talks to its document only through this protocol, so every app shares the same rows.
///
/// Conforming types get `enter` and `setManual` for free: each makes the change and registers
/// one undo step, which also marks the document edited.
public protocol ParamDocument: AnyObject {

    /// The user typed a value (`nil` = blanked the field). Returns a message to show if the
    /// verifier corrected or rejected the value. Throws if a calculation failed (already rolled back).
    @discardableResult
    func enter(_ value: Double?, into param: Param, undoManager: UndoManager?) throws -> String?

    /// The "Manually Input" check box was toggled.
    func setManual(_ manual: Bool, for param: Param, undoManager: UndoManager?) throws
}

public extension ParamDocument {

    @discardableResult
    func enter(_ value: Double?, into param: Param, undoManager: UndoManager?) throws -> String? {
        try recordEdit(of: param, undoManager: undoManager) { try param.enter(value) }
    }

    func setManual(_ manual: Bool, for param: Param, undoManager: UndoManager?) throws {
        _ = try recordEdit(of: param, undoManager: undoManager) {
            try param.setManual(manual)
            return nil
        }
    }

    /// Runs `change` and registers an undo step that puts `param` back (and any equivalent
    /// parameter the change released).
    func recordEdit(of param: Param, undoManager: UndoManager?,
                    _ change: () throws -> String?) throws -> String? {
        // Entering a value also releases an equivalent input (bw when bp is typed, say), so
        // that one has to be remembered too.
        let params = [param] + param.equivalents.filter { $0.isManuallyInput }
        let before = params.map { $0.snapshot() }
        let notice = try change()
        let after = params.map { $0.snapshot() }
        registerUndo(of: params, restoring: before, otherwise: after,
                     actionName: "Change \(param.label)", undoManager: undoManager)
        return notice
    }

    /// Registers "put `params` back to `target`"; when that runs it registers the opposite, so
    /// undo and redo alternate. The edited param comes first, so its equivalents are restored
    /// after it.
    func registerUndo(of params: [Param], restoring target: [Param.Snapshot],
                      otherwise opposite: [Param.Snapshot], actionName: String,
                      undoManager: UndoManager?) {
        guard let undoManager else { return }
        undoManager.registerUndo(withTarget: self) { document in
            for (param, snapshot) in zip(params, target) { try? param.restore(snapshot) }
            document.registerUndo(of: params, restoring: opposite, otherwise: target,
                                  actionName: actionName, undoManager: undoManager)
        }
        undoManager.setActionName(actionName)
    }
}
