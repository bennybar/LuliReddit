import XCTest
@testable import Ilay

final class QuoteTextTests: XCTestCase {
    func testOneLine() { XCTAssertEqual(quoteForReply("hello there"), "> hello there\n\n") }

    func testLinesTrimmedAndBlankLinesKeptInTheQuote() {
        XCTAssertEqual(quoteForReply("first   \n\nsecond\t"), "> first\n>\n> second\n\n")
    }

    func testBlankLinesAroundDropped() { XCTAssertEqual(quoteForReply("\n\n  \nmid\n\n"), "> mid\n\n") }

    func testWindowsLineEnds() { XCTAssertEqual(quoteForReply("a\r\nb"), "> a\n> b\n\n") }

    func testNothingSelected() { XCTAssertEqual(quoteForReply(" \n "), "") }

    func testNoDraft() {
        XCTAssertEqual(withQuote(nil, "> q\n\n"), "> q\n\n")
        XCTAssertEqual(withQuote("  ", "> q\n\n"), "> q\n\n")
    }

    func testAppendedUnderDraft() { XCTAssertEqual(withQuote("my reply\n", "> q\n\n"), "my reply\n\n> q\n\n") }
}
