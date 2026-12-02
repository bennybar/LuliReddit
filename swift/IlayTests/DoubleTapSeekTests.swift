import XCTest
@testable import Ilay

final class DoubleTapSeekTests: XCTestCase {
    func testThirdsPickTheZone() {
        XCTAssertEqual(TapZone(x: 10, width: 900), .back)
        XCTAssertEqual(TapZone(x: 299, width: 900), .back)
        XCTAssertEqual(TapZone(x: 450, width: 900), .middle)
        XCTAssertEqual(TapZone(x: 601, width: 900), .forward)
        XCTAssertEqual(TapZone(x: 5, width: 0), .middle)
    }

    func testTapsInARowAddUp() {
        let t0 = Date(timeIntervalSince1970: 1000)
        let a = nextSeek(nil, .forward, now: t0)
        XCTAssertEqual(a.seconds, 10)
        let b = nextSeek(a, .forward, now: t0.addingTimeInterval(0.5))
        XCTAssertEqual(b.seconds, 20)
        XCTAssertEqual(nextSeek(b, .forward, now: t0.addingTimeInterval(1.2)).seconds, 30)
    }

    func testAnotherSideOrAPauseStartsOver() {
        let t0 = Date(timeIntervalSince1970: 1000)
        let a = nextSeek(nil, .forward, now: t0)
        XCTAssertEqual(nextSeek(a, .back, now: t0.addingTimeInterval(0.2)).seconds, 10)
        XCTAssertEqual(nextSeek(a, .forward, now: t0.addingTimeInterval(seekChain + 0.01)).seconds, 10)
    }

    func testASingleTapCarriesOnlyAFreshRunOnItsSide() {
        let t0 = Date(timeIntervalSince1970: 1000)
        let a = nextSeek(nil, .back, now: t0)
        XCTAssertTrue(continuesSeek(a, .back, now: t0.addingTimeInterval(0.4)))
        XCTAssertFalse(continuesSeek(a, .forward, now: t0.addingTimeInterval(0.4)))
        XCTAssertFalse(continuesSeek(a, .middle, now: t0.addingTimeInterval(0.4)))
        XCTAssertFalse(continuesSeek(a, .back, now: t0.addingTimeInterval(seekChain + 0.01)))
        XCTAssertFalse(continuesSeek(nil, .back, now: t0))
    }
}
