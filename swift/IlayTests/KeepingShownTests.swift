import XCTest
@testable import Ilay

/// The post page keeps the feed's picture and icon through the thread's load.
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

    func testKeepsTheFeedsPictureAndIcon() {
        var fetched = image("a", preview: "https://preview.redd.it/x.jpg?width=1080", w: 1080, h: 720, icon: nil)
        fetched.score = 99
        let shown = image("a", preview: "https://preview.redd.it/x.jpg?width=640&format=pjpg", w: 640, h: 427, icon: "https://styles.redditmedia.com/i.png")
        let merged = fetched.keepingShown(shown)
        XCTAssertEqual(merged.previewUrl, shown.previewUrl)
        XCTAssertEqual(merged.previewWidth, 640)
        XCTAssertEqual(merged.previewHeight, 427)
        XCTAssertEqual(merged.subredditIcon, shown.subredditIcon)
        XCTAssertEqual(merged.score, 99, "the thread's newer data stays")
    }

    func testKeepsTheThreadsSizeWhenTheFeedHadNone() {
        let fetched = image("a", preview: "https://api/x.jpg", w: 1080, h: 720)
        let shown = image("a", preview: "https://page/x.jpg", w: nil, h: nil)
        let merged = fetched.keepingShown(shown)
        XCTAssertEqual(merged.previewUrl, "https://page/x.jpg")
        XCTAssertEqual(merged.previewWidth, 1080)
        XCTAssertEqual(merged.previewHeight, 720)
    }

    func testLeavesOtherPostsAndTypesAlone() {
        let fetched = image("a", preview: "https://api/x.jpg", icon: "https://api/icon.png")
        XCTAssertEqual(fetched.keepingShown(image("b", preview: "https://page/x.jpg")), fetched)
        XCTAssertEqual(fetched.keepingShown(nil), fetched)
        var gallery = image("a", preview: "https://page/x.jpg")
        gallery.type = .gallery
        XCTAssertEqual(fetched.keepingShown(gallery).previewUrl, "https://api/x.jpg")
        // No icon on the feed's copy: the thread's stays.
        XCTAssertEqual(fetched.keepingShown(image("a", preview: nil)).subredditIcon, "https://api/icon.png")
    }
}
