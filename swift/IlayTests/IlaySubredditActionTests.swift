import XCTest
@testable import Ilay

/// What's new's r/IlayFR button (#372): Join only when it would join.
final class IlaySubredditActionTests: XCTestCase {
    func testJoinOnlyWhenSignedInAndNotAMember() {
        XCTAssertEqual(ilaySubredditAction(signedIn: true, member: false), "Join")
        XCTAssertEqual(ilaySubredditAction(signedIn: true, member: true), "Open")
        XCTAssertEqual(ilaySubredditAction(signedIn: false, member: false), "Open")
    }
}
