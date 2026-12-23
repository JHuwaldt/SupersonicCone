import XCTest
import Cone
@testable import ConeUI

/// Tests of the geometry of the diagram.
final class ConeDrawingTests: XCTestCase {

    private func radians(_ degrees: Double) -> Double { degrees * .pi / 180 }

    private func drawing(_ thetaC: Double?, _ thetaS: Double?) -> ConeDrawing {
        ConeDrawing(thetaC: thetaC.map(radians), thetaS: thetaS.map(radians))
    }

    func testAgreesWithTheJavaVersion() {
        for row in javaDrawings {
            let d = drawing(row.thetaC, row.thetaS)
            let name = "cone \(String(describing: row.thetaC)), shock \(String(describing: row.thetaS))"
            XCTAssertEqual(d.lines.count, row.lines.count, name)
            for (line, expected) in zip(d.lines, row.lines) {
                for (value, reference) in zip([line.x1, line.y1, line.x2, line.y2], expected) {
                    XCTAssertEqual(value, reference, accuracy: 1e-5, name)
                }
            }
            XCTAssertEqual(d.labels.map { "\($0.text)" }, row.labels.map { $0.0 }, name)
            for (label, expected) in zip(d.labels, row.labels) {
                XCTAssertEqual(label.x, expected.1, accuracy: 1e-5, "\(name), \(expected.0)")
                XCTAssertEqual(label.y, expected.2, accuracy: 1e-5, "\(name), \(expected.0)")
            }
        }
    }

    func testAnglesAreTrueToScale() {
        for (thetaC, thetaS) in [(5.0, 12.0), (20, 37.8), (55, 62), (10, 90), (1, 4), (75, 80)] {
            let fromTip = drawing(thetaC, thetaS).lines.filter {
                $0.x1 == ConeDrawing.tipX && $0.y1 == ConeDrawing.tipY
            }
            XCTAssertEqual(fromTip.count, 2)
            let angles = fromTip.map { atan2($0.y1 - $0.y2, $0.x2 - $0.x1) * 180 / .pi }
            XCTAssertEqual(angles[0], thetaC, accuracy: 1e-9)
            XCTAssertEqual(angles[1], thetaS, accuracy: 1e-9)
        }
    }

    func testExampleUntilBothAnglesAreKnownAndPossible() {
        let cases: [(Double?, Double?)] = [(nil, nil), (20, nil), (nil, 40), (40, 20), (-1, 20),
                                           (90, 90), (10, 95)]
        for (thetaC, thetaS) in cases {
            let d = drawing(thetaC, thetaS)
            XCTAssertTrue(d.isExample)
            XCTAssertEqual(d.thetaC, ConeDrawing.exampleThetaC)
            XCTAssertEqual(d.thetaS, ConeDrawing.exampleThetaS)
        }
        for text in ConeDrawing.TextItem.allCases {
            XCTAssertNotNil(drawing(nil, nil).label(text), "\(text)")
        }
    }

    func testZeroConeAngleIsJustAShock() {
        let d = drawing(0, 19.47)
        XCTAssertFalse(d.isExample)
        XCTAssertTrue(d.cone.isEmpty)
        XCTAssertTrue(d.hatching.isEmpty)
        XCTAssertEqual(d.arcs.count, 1)
        XCTAssertNil(d.label(.thetaC))
        XCTAssertNil(d.label(.halfCone))
        XCTAssertNotNil(d.label(.thetaS))
    }

    func testLabelsNeverOverlapForRealFlows() throws {
        let machs = [1.05, 1.1, 1.2, 1.35, 1.5, 1.75, 2, 2.5, 3, 4, 5, 6, 8, 10, 15, 20, 30, 50]
        for gamma in [1.1, 1.4, 1.67] {
            let shock = ConicalShock(gamma: gamma)
            for mach in machs {
                let largest = try shock.maxConeAngle(mach)
                for i in 0...40 {
                    let thetaC = largest * min(Double(i) / 40, 0.999)
                    let thetaS = try shock.shockAngle(mach, thetaC)
                    check(ConeDrawing(thetaC: thetaC, thetaS: thetaS),
                          "gamma \(gamma), M \(mach), cone \(thetaC)")
                }
            }
        }
    }

    func testLabelsNeverOverlapForAnyAngles() {
        // Every pair of angles with the shock at least 2 degrees off the cone.
        for thetaC in 0...86 {
            for thetaS in stride(from: thetaC + 2, through: 90, by: 1) {
                check(drawing(Double(thetaC), Double(thetaS)), "cone \(thetaC), shock \(thetaS)")
            }
        }
    }

    /// No label is off the drawing or on top of anything, and the angles are always labeled.
    private func check(_ d: ConeDrawing, _ name: String,
                       file: StaticString = #filePath, line: UInt = #line) {
        for (i, label) in d.labels.enumerated() {
            let box = label.corners(0)
            XCTAssert(box.allSatisfy { (0...ConeDrawing.width).contains($0.x)
                && (0...ConeDrawing.height).contains($0.y) },
                      "\(name): \(label.text) is outside", file: file, line: line)
            XCTAssertFalse(d.obstacles.contains { ConeDrawing.touches(box, $0) },
                           "\(name): \(label.text) is on a line", file: file, line: line)
            XCTAssertFalse(d.labels.dropFirst(i + 1).contains { ConeDrawing.overlap(box, $0.corners(0)) },
                           "\(name): \(label.text) is on another label", file: file, line: line)
        }
        if d.thetaS > radians(1) {
            XCTAssertNotNil(d.label(.thetaS), "\(name): no shock angle label", file: file, line: line)
        }
        if d.thetaC > radians(1) {
            XCTAssertNotNil(d.label(.thetaC), "\(name): no cone angle label", file: file, line: line)
        }
    }
}
