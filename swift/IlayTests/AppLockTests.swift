import XCTest
@testable import Ilay

final class AppLockTests: XCTestCase {
    func testLocksAgainOnlyAfterAMinuteAway() {
        let left = ContinuousClock.now
        XCTAssertFalse(AppLock.expired(nil, now: left), "never left")
        XCTAssertFalse(AppLock.expired(left, now: left + .seconds(59)))
        XCTAssertTrue(AppLock.expired(left, now: left + .seconds(60)))
    }

    func testATranslationFitsOnlyTheTextItWasMadeFrom() {
        var p = post("a", title: "Hallo")
        p.selftext = "Guten Tag"
        let t = PostTranslation(from: p, title: "Hello", body: "Good day")
        XCTAssertTrue(t.fits(p))
        XCTAssertEqual(String(t.snippet.characters), "Good day")
        p.selftext = "Guten Abend"
        XCTAssertFalse(t.fits(p))
    }
}
