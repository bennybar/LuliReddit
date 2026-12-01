import XCTest
@testable import Ilay

/// Photos and videos in a text post's body: their lines, and where they go.
final class InlineMediaTests: XCTestCase {
    func testKindFollowsTheFile() {
        XCTAssertEqual(InlineMedia.kind(mimeType: "image/jpeg"), "img")
        XCTAssertEqual(InlineMedia.kind(mimeType: "image/png"), "img")
        XCTAssertEqual(InlineMedia.kind(mimeType: "image/gif"), "gif")
        XCTAssertEqual(InlineMedia.kind(mimeType: "video/mp4"), "video")
    }

    func testLineIsPrawsFormat() {
        // PRAW's InlineMedia.__str__: ![{TYPE}]({media_id} "{caption}")
        XCTAssertEqual(InlineMedia.markdown(kind: "img", assetId: "abc123"), #"![img](abc123 "")"#)
        XCTAssertEqual(InlineMedia.markdown(kind: "video", assetId: "x9", caption: #"a "b""#), #"![video](x9 "a 'b'")"#)
    }

    func testDetectsOnlyUploadedFiles() {
        XCTAssertTrue(InlineMedia.contains("Hi\n\n![img](abc123 \"\")\n\nbye"))
        XCTAssertTrue(InlineMedia.contains("![video](q1w2e3)"))
        XCTAssertTrue(InlineMedia.contains("![gif](rte_images/zz9 \"cap\")"))
        XCTAssertFalse(InlineMedia.contains("plain text"))
        XCTAssertFalse(InlineMedia.contains("![a picture](https://i.redd.it/x.png)"), "an ordinary Markdown image is just text")
        XCTAssertFalse(InlineMedia.contains("![gif](giphy|abc)"), "Giphy GIFs go as plain text, as before")
    }

    func testConvertParams() {
        let p = InlineMedia.convertParams("t ![img](a \"\")")
        XCTAssertEqual(p.map(\.0), ["output_mode", "markdown_text"])
        XCTAssertEqual(p[0].1, "rtjson")
        XCTAssertEqual(p[1].1, "t ![img](a \"\")")
    }

    func testInsertBlockAtTheCaretAsItsOwnParagraph() {
        // Mid-line: blank lines around it, caret after it.
        let e = mdInsertBlock("hello world", 5, 5, "![img](a \"\")")
        XCTAssertEqual(e.text, "hello\n\n![img](a \"\")\n\n world")
        XCTAssertEqual(e.selStart, ("hello\n\n![img](a \"\")\n\n" as NSString).length)
        // Empty body: no leading blank line.
        XCTAssertEqual(mdInsertBlock("", -1, -1, "X").text, "X\n\n")
        // At the end (no selection): after a blank line.
        XCTAssertEqual(mdInsertBlock("para", -1, -1, "X").text, "para\n\nX\n\n")
        // Existing line breaks are reused, not doubled.
        XCTAssertEqual(mdInsertBlock("a\n\nb", 3, 3, "X").text, "a\n\nX\n\nb")
        XCTAssertEqual(mdInsertBlock("a\nb", 2, 2, "X").text, "a\n\nX\n\nb")
        // A selection is replaced.
        XCTAssertEqual(mdInsertBlock("a SEL b", 2, 5, "X").text, "a \n\nX\n\n b")
    }
}
