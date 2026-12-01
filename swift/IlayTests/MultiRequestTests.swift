import XCTest
@testable import Ilay

/// Custom feed requests (#368): a feed's `path` from Reddit ends in "/".
final class MultiRequestTests: XCTestCase {
    func testPathLosesItsSlashes() {
        XCTAssertEqual(multiPath("/user/bob/m/news/"), "/user/bob/m/news")
        XCTAssertEqual(multiPath("/user/bob/m/news"), "/user/bob/m/news")
        XCTAssertEqual(multiPath("user/bob/m/news/"), "/user/bob/m/news")
    }

    func testAddingFromTheManageScreenHasNoDoubleSlash() {
        let request = addToMultiRequest("/user/bob/m/news/", subreddit: "r/Android")
        XCTAssertEqual(request.path, "/api/multi/user/bob/m/news/r/Android")
        let form = Dictionary(uniqueKeysWithValues: request.form.map { ($0.0, $0.1 ?? "") })
        XCTAssertEqual(form["model"], #"{"name":"Android"}"#)
        XCTAssertEqual(form["multipath"], "/user/bob/m/news")
        XCTAssertEqual(form["srname"], "Android")
        XCTAssertEqual(form["api_type"], "json")
    }
}
