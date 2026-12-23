import XCTest
import ParamTools
import Cone
import ConeUI

final class ConicalShockTests: XCTestCase {

    private func radians(_ degrees: Double) -> Double { degrees * .pi / 180 }
    private func degrees(_ radians: Double) -> Double { radians * 180 / .pi }

    private func check(_ value: Double, _ expected: Double, _ message: String,
                       file: StaticString = #filePath, line: UInt = #line) {
        XCTAssertEqual(value, expected, accuracy: 1e-7 * max(1, abs(expected)), message, file: file, line: line)
    }

    func testAgreesWithTheJavaVersion() throws {
        for row in javaReference {
            let (gamma, M, thetaC) = (row[0], row[1], row[2])
            let name = "gamma \(gamma), M \(M), cone \(thetaC)"
            let shock = ConicalShock(gamma: gamma)
            let thetaS = try shock.shockAngle(M, radians(thetaC))
            check(degrees(thetaS), row[3], "shock angle, \(name)")
            check(try shock.coneTT_T(M, thetaS), row[4], "TT/T, \(name)")
            check(try shock.conePT_P(M, thetaS), row[5], "PT/P, \(name)")
            check(try shock.coneRhoT_Rho(M, thetaS), row[6], "rhoT/rho, \(name)")
            check(try shock.coneT_T0(M, thetaS), row[7], "Tc/T0, \(name)")
            check(try shock.coneP_P0(M, thetaS), row[8], "Pc/P0, \(name)")
            check(try shock.coneRho_Rho0(M, thetaS), row[9], "rhoc/rho0, \(name)")
            check(try shock.coneMach(M, thetaS), row[10], "Mc, \(name)")
            check(degrees(try shock.maxConeAngle(M)), row[11], "largest cone angle, \(name)")
        }
    }

    func testMachAndConeAngleSolveBack() throws {
        for row in javaReference where row[2] > 0 {
            let shock = ConicalShock(gamma: row[0])
            let thetaC = radians(row[2])
            let thetaS = try shock.shockAngle(row[1], thetaC)
            XCTAssertEqual(try shock.coneAngle(row[1], thetaS), thetaC, accuracy: 1e-7)
            XCTAssertEqual(try shock.freeStreamMach(thetaC, thetaS), row[1], accuracy: 1e-5 * row[1])
        }
    }

    func testDetachedShockSaysSo() {
        XCTAssertThrowsError(try ConicalShock().shockAngle(2, radians(45))) { error in
            XCTAssert(error.localizedDescription.contains("detached shock"), error.localizedDescription)
        }
    }

    func testZeroConeLeavesTheFlowAlone() throws {
        let shock = ConicalShock()
        _ = try shock.shockAngle(3, radians(20))
        let thetaS = try shock.shockAngle(3, 0)
        XCTAssertEqual(try shock.coneP_P0(3, thetaS), 1, accuracy: 1e-12)
        XCTAssertEqual(try shock.coneMach(3, thetaS), 3, accuracy: 1e-12)
    }
}

final class ConeNetworkTests: XCTestCase {

    private func value(_ db: ParamDatabase, _ label: String) throws -> Double {
        try XCTUnwrap(db[label]?.value, label)
    }

    private func enter(_ db: ParamDatabase, _ label: String, _ x: Double) throws {
        try XCTUnwrap(db[label]).enter(x)
    }

    func testAnyTwoInputsGiveTheRest() throws {
        let known = ["Mach": 2.0, "thetaC": 20.0, "thetaS": 37.7959386]
        for (first, second) in [("Mach", "thetaC"), ("Mach", "thetaS"), ("thetaC", "thetaS")] {
            let db = try ConeDatabase.make()
            try enter(db, first, known[first]!)
            try enter(db, second, known[second]!)
            for (label, expected) in known {
                XCTAssertEqual(try value(db, label), expected, accuracy: 1e-4, "\(label) from \(first), \(second)")
            }
            for label in ConeDatabase.outputs { XCTAssertNotNil(db[label]?.value, label) }
        }
    }

    func testEveryParameterHasAHelpPage() throws {
        let help = URL(fileURLWithPath: #filePath)
            .appendingPathComponent("../../../../../shared/resources/help").standardized
        let db = try ConeDatabase.make()
        XCTAssertEqual(db.count, 11)
        for label in db.labels {
            let page = try XCTUnwrap(db[label]?.helpPage)
            XCTAssert(FileManager.default.fileExists(atPath: help.appendingPathComponent(page).path), page)
        }
    }

    func testOutOfRangeValues() throws {
        let db = try ConeDatabase.make()
        XCTAssertNotNil(try db["Mach"]?.enter(1))
        XCTAssertNil(db["Mach"]?.value)
        XCTAssertNotNil(try db["gamma"]?.enter(1))
        XCTAssertNotNil(try db["thetaS"]?.enter(0))
        XCTAssertNil(db["thetaS"]?.value)
        XCTAssertNotNil(try db["thetaS"]?.enter(100))
        XCTAssertEqual(try value(db, "thetaS"), 90, accuracy: 1e-9)
        XCTAssertNotNil(try db["thetaC"]?.enter(-1))
        XCTAssertEqual(try value(db, "thetaC"), 0, accuracy: 1e-12)
        XCTAssertNotNil(try db["thetaC"]?.enter(90))
    }

    func testClearAllAndUndo() throws {
        let document = ConeDocument()
        let db = document.database
        let undo = UndoManager()
        undo.groupsByEvent = false
        try enter(db, "gamma", 1.3)
        try enter(db, "Mach", 2)
        try enter(db, "thetaC", 20)
        let thetaS = try value(db, "thetaS")

        undo.beginUndoGrouping()
        try document.clearAll(undoManager: undo)
        undo.endUndoGrouping()
        XCTAssertEqual(db["gamma"]?.value, 1.4)
        for label in ["Mach", "thetaC", "thetaS", "Mc"] { XCTAssertNil(db[label]?.value, label) }

        undo.undo()
        XCTAssertEqual(db["gamma"]?.value, 1.3)
        XCTAssertEqual(try value(db, "thetaS"), thetaS, accuracy: 1e-9)

        undo.redo()
        XCTAssertNil(db["Mach"]?.value)
        XCTAssertEqual(db["gamma"]?.value, 1.4)
    }
}
