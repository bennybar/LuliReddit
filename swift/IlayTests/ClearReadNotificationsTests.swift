import XCTest
@testable import Ilay

/// #366: notifications of items read since (in Ilay or elsewhere) are taken down.
final class ClearReadNotificationsTests: XCTestCase {
    private func item(_ id: String, new: Bool, replies: [InboxItem] = []) -> InboxItem {
        InboxItem(fullname: id, kind: .message, author: "a", subject: "s", body: "b", createdUtc: 0, isNew: new, replies: replies)
    }

    func testReadItemsAndRepliesInAListing() {
        let items = [
            item("t1_unread", new: true),
            item("t1_read", new: false),
            item("t4_thread", new: true, replies: [item("t4_r1", new: false), item("t4_r2", new: true)]),
        ]
        XCTAssertEqual(readIn(items), ["t1_read", "t4_r1"])
    }

    func testClearsShownInboxNotificationsNoLongerUnread() {
        let shown = ["inbox_t1_a", "inbox_t1_b", "digest_daily", "inbox_t4_c"]
        XCTAssertEqual(InboxNotifications.idsToClear(shown, unread: ["t1_a", "t4_c", "t1_new"]), ["inbox_t1_b"])
        XCTAssertEqual(InboxNotifications.idsToClear(shown, unread: []), ["inbox_t1_a", "inbox_t1_b", "inbox_t4_c"], "only inbox notifications")
    }
}
