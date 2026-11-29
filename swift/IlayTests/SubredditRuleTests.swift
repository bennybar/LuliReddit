import XCTest
@testable import Ilay

/// Port of Kotlin's SubredditRuleTest (#325).
final class SubredditRuleTests: XCTestCase {
    private let json = parseJsonOrNull("""
        {"rules":[
            {"kind":"link","short_name":"No self-promotion ","description":"x","violation_reason":"Self promo","priority":0},
            {"kind":"comment","short_name":"Be civil","priority":1},
            {"kind":"all","short_name":"No spam","priority":2},
            {"kind":"all","short_name":"  "},
            "junk"
        ],"site_rules":["Spam"]}
        """)

    func testParsesRulesSkippingBlanks() {
        XCTAssertEqual(SubredditRule.list(from: json), [
            SubredditRule(shortName: "No self-promotion", kind: "link"),
            SubredditRule(shortName: "Be civil", kind: "comment"),
            SubredditRule(shortName: "No spam", kind: "all"),
        ])
    }

    func testPostsAndCommentsGetTheirKinds() {
        let rules = SubredditRule.list(from: json)
        XCTAssertEqual(SubredditRule.forThing(rules, "t3_abc").map(\.shortName), ["No self-promotion", "No spam"])
        XCTAssertEqual(SubredditRule.forThing(rules, "t1_abc").map(\.shortName), ["Be civil", "No spam"])
    }

    func testMissingOrOddResponsesGiveNoRules() {
        XCTAssertEqual(SubredditRule.list(from: nil), [])
        XCTAssertEqual(SubredditRule.list(from: parseJsonOrNull(#"{"rules":{}}"#)), [])
    }

    func testSubRuleReportSendsRuleReasonAndSub() {
        let p = reportParams("t3_x", reason: "No spam", subreddit: "androidapps", subRule: true)
        XCTAssertEqual(p.map(\.0), ["thing_id", "reason", "rule_reason", "sr_name", "api_type"])
        XCTAssertEqual(p.map(\.1), ["t3_x", "No spam", "No spam", "androidapps", "json"])
    }

    func testSiteReasonReportIsUnchanged() {
        let p = reportParams("t3_x", reason: "Spam", subreddit: "androidapps")
        XCTAssertEqual(p.map(\.0), ["thing_id", "reason"])
        XCTAssertEqual(reportParams("t1_x", reason: "x", subRule: true).map(\.0), ["thing_id", "reason"])
    }
}
