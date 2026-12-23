import XCTest
@testable import ParamTools

final class GeneralNumberFormatTests: XCTestCase {

    private let us = GeneralNumberFormat(locale: Locale(identifier: "en_US"))
    private let de = GeneralNumberFormat(locale: Locale(identifier: "de_DE"))

    func testFormatsWithTrailingZerosTrimmed() {
        XCTAssertEqual(us.string(from: 10), "10")
        XCTAssertEqual(us.string(from: -3), "-3")
        XCTAssertEqual(us.string(from: 0), "0")
        XCTAssertEqual(us.string(from: 0.5), "0.5")
        XCTAssertEqual(us.string(from: 0.25), "0.25")
        XCTAssertEqual(us.string(from: 100.5), "100.5")
        XCTAssertEqual(us.string(from: -0.1), "-0.1")
        XCTAssertEqual(us.string(from: 15.000000000000002), "15")          // Java showed "15.0000"
        XCTAssertEqual(us.string(from: 1.10000001), "1.1")
        XCTAssertEqual(us.string(from: 6.666666666666666), "6.66667")       // all six digits are needed
        XCTAssertEqual(us.string(from: 1.5555555555555554), "1.55556")
        XCTAssertEqual(us.string(from: 0.4444444444444444), "0.444444")
        XCTAssertEqual(us.string(from: 39.10585823311065), "39.1059")
        XCTAssertEqual(us.string(from: 123456.7), "123457")                  // no decimal point: untouched
        XCTAssertEqual(us.string(from: 0.000123456789), "0.000123457")
    }

    func testScientificNotationIsTrimmedToo() {
        XCTAssertEqual(us.string(from: 1234567.8), "1.23457e+06")
        XCTAssertEqual(us.string(from: 0.00001234), "1.234e-05")
        XCTAssertEqual(us.string(from: 0.00001), "1e-05")
        XCTAssertEqual(us.string(from: 999999.5), "1e+06")                    // rounds up into the next decade
    }

    func testTheJavaLookIsStillAvailable() {
        var java = us
        java.trimsTrailingZeros = false
        XCTAssertEqual(java.string(from: 0.5), "0.500000")
        XCTAssertEqual(java.string(from: 15.000000000000002), "15.0000")
        XCTAssertEqual(java.string(from: 1234567.8), "1.23457e+06")
        XCTAssertEqual(java.string(from: 0.00001234), "1.23400e-05")
    }

    func testNeverInsertsGroupingSeparators() {
        XCTAssertEqual(us.string(from: 123456.7), "123457")
        XCTAssertEqual(us.string(from: 1234.5), "1234.5")
        XCTAssertEqual(us.string(from: 12345), "12345")
        XCTAssertEqual(de.string(from: 1234.5), "1234,5")
        XCTAssertEqual(de.string(from: 123456.7), "123457")
    }

    func testUsesTheLocalesDecimalSeparator() {
        XCTAssertEqual(de.string(from: 0.5), "0,5")
        XCTAssertEqual(de.string(from: 6.666666666666666), "6,66667")
        XCTAssertEqual(de.number(from: "6,5"), 6.5)
        XCTAssertEqual(us.number(from: "6.5"), 6.5)
    }

    func testParsesTheNotationsTheJavaParserAccepted() throws {
        XCTAssertEqual(try XCTUnwrap(us.number(from: "+1.0000000000000001e-01")), 0.1, accuracy: 1e-15)
        XCTAssertEqual(try XCTUnwrap(us.number(from: "7.4767D-3")), 0.0074767, accuracy: 1e-15)
        XCTAssertEqual(us.number(from: "  42 "), 42)
        XCTAssertEqual(us.number(from: "-.5"), -0.5)
        XCTAssertEqual(us.number(from: "3."), 3)
    }

    func testRejectsIncompleteOrNonNumbers() {
        for text in ["", "-", ".", "abc", "1.2.3", "e5", "inf", "nan", "0x10", "1e"] {
            XCTAssertNil(us.number(from: text), text)
        }
    }

    func testTypingFilter() {
        for ok in ["", "-", "+", ".", "12", "12.", "-0.5", "1.5e-3", "1.5E", "7.4767D-3", "+1.0e+01"] {
            XCTAssertTrue(us.isAcceptablePartial(ok), ok)
        }
        for bad in ["abc", "1.2.3", "e5", "--1", "1,5", "12a", "1e2.5"] {
            XCTAssertFalse(us.isAcceptablePartial(bad), bad)
        }
        XCTAssertTrue(de.isAcceptablePartial("1,5"))
        XCTAssertFalse(de.isAcceptablePartial("1.5"))
    }

    func testRoundingToWhatTheUserSees() {
        XCTAssertEqual(us.roundedToDisplay(6.666666666666666), 6.66667)
        XCTAssertEqual(us.roundedToDisplay(10), 10)
        XCTAssertEqual(us.roundedToDisplay(15.000000000000002), 15.0)       // shows as 15.0000
    }
}
