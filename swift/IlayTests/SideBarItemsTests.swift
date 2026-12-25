import XCTest
@testable import Ilay

/// Port of SideBarItemsTest.kt (#109).
final class SideBarItemsTests: XCTestCase {
    private func ids(_ entries: [SideBarEntry]) -> [String] { SideBarItem.toPrefs(entries) }

    func testNeverSetItIsTheSideBarFromBefore() {
        XCTAssertEqual(ids(SideBarItem.parse(nil)), ["saved", "customFeeds", "history", "offline", "drafts", "settings", "recentlyVisited", "favorites"])
        XCTAssertEqual(SideBarItem.parse(nil), Settings().sideBarItems)
    }

    func testStoredOrderAndHiddenEntriesAreKeptMissingOnesAppendedInDefaultOrder() {
        XCTAssertEqual(
            ids(SideBarItem.parse(["favorites", "-history", "settings"])),
            ["favorites", "-history", "settings", "saved", "customFeeds", "offline", "drafts", "recentlyVisited"]
        )
    }

    func testUnknownAndRepeatedIdsAreDropped() {
        XCTAssertEqual(
            ids(SideBarItem.parse(["someday", "drafts", "-drafts", "-gone"])),
            ["drafts", "saved", "customFeeds", "history", "offline", "settings", "recentlyVisited", "favorites"]
        )
    }

    func testSettingsCantBeHidden() {
        XCTAssertEqual(SideBarItem.parse(["-settings"]).first { $0.item == .settings }?.shown, true)
    }

    func testPrefsRoundTrip() {
        let stored = ["history", "-saved", "settings", "-favorites", "customFeeds", "offline", "drafts", "recentlyVisited"]
        XCTAssertEqual(SideBarItem.toPrefs(SideBarItem.parse(stored)), stored)
    }

    /// The feeds' floating button is stored by index: Android's order (`HomeFab` in Settings.kt).
    func testFloatingButtonKindsKeepAndroidsIndexes() {
        XCTAssertEqual(HomeFab.allCases.map(\.rawValue), [0, 1, 2, 3, 4, 5, 6])
        XCTAssertEqual(HomeFab.allCases.map(\.label), ["Off", "New post", "Search", "Scroll to top", "Refresh", "Hide read posts", "Browse media"])
    }
}
