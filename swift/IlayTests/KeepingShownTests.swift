import XCTest
@testable import Ilay

/// The post page keeps the feed's community icon through the thread's load; the picture
/// is the thread's (the card's is only drawn under it while it loads).
final class KeepingShownTests: XCTestCase {
    private func image(_ id: String, preview: String?, w: Int? = 1080, h: Int? = 720, icon: String? = nil) -> Post {
        var p = post(id)
        p.type = .image
        p.previewUrl = preview
        p.previewWidth = w
        p.previewHeight = h
        p.subredditIcon = icon
        return p
    }

    func testKeepsTheFeedsIconAndTheThreadsPicture() {
        var fetched = image("a", preview: "https://preview.redd.it/x.jpg?width=1080", w: 1080, h: 720, icon: nil)
        fetched.score = 99
        let shown = image("a", preview: "https://preview.redd.it/x.jpg?width=640&format=pjpg", w: 640, h: 427, icon: "https://styles.redditmedia.com/i.png")
        let merged = fetched.keepingShown(shown)
        XCTAssertEqual(merged.previewUrl, fetched.previewUrl, "full size on the post page and in the viewer")
        XCTAssertEqual(merged.previewWidth, 1080)
        XCTAssertEqual(merged.previewHeight, 720)
        XCTAssertEqual(merged.subredditIcon, shown.subredditIcon)
        XCTAssertEqual(merged.score, 99, "the thread's newer data stays")
    }

    func testLeavesOtherPostsAlone() {
        let fetched = image("a", preview: "https://api/x.jpg", icon: "https://api/icon.png")
        XCTAssertEqual(fetched.keepingShown(image("b", preview: "https://page/x.jpg", icon: "https://page/icon.png")), fetched)
        XCTAssertEqual(fetched.keepingShown(nil), fetched)
        // No icon on the feed's copy: the thread's stays.
        XCTAssertEqual(fetched.keepingShown(image("a", preview: nil)).subredditIcon, "https://api/icon.png")
    }
}
