import XCTest
@testable import Ilay

/// Profile pictures in comments: Pictures / Initials / None (#364, #369).
final class CommentPicturesTests: XCTestCase {
    func testPicturesByDefaultAsBefore() {
        let s = Settings()
        XCTAssertTrue(s.showsCommentPictures)
        XCTAssertFalse(s.commentAvatarsHidden)
    }

    func testInitialsKeepTheOldOff() {
        var s = Settings()
        s.commentAvatars = false
        XCTAssertFalse(s.showsCommentPictures)
    }

    func testNoneShowsNoPicturesWhateverTheOldSwitchSays() {
        var s = Settings()
        s.commentAvatarsHidden = true
        XCTAssertFalse(s.showsCommentPictures)
    }
}
