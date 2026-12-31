import XCTest
@testable import Ilay

/// Home's row of favorites (#311), as Kotlin's HomeFavoritesTest.
final class HomeFavoritesTests: XCTestCase {
    private func sub(_ name: String, _ fav: Bool) -> Subreddit {
        Subreddit(name: name, namePrefixed: "r/\(name)", title: name, description: "", subscribers: 0, userHasFavorited: fav)
    }

    private func multi(_ name: String, _ fav: Bool) -> Multireddit {
        Multireddit(name: name, displayName: name.uppercased(), path: "/user/me/m/\(name)/", subreddits: [], isFavorited: fav)
    }

    func testFavoriteFeedsComeFirstThenFavoriteCommunities() {
        let got = homeFavorites(
            multis: [multi("tech", true), multi("news", false)],
            subs: [sub("Ninjago", true), sub("AskReddit", false), sub("u_someone", true), sub("CozyPlaces", true)]
        ) { _ in "me" }
        XCTAssertEqual(got, [
            HomeFavorite(key: "m::me::tech", name: "TECH", multi: true),
            HomeFavorite(key: "Ninjago", name: "Ninjago", multi: false),
            HomeFavorite(key: "CozyPlaces", name: "CozyPlaces", multi: false),
        ])
    }

    /// A custom feed can only be starred on Reddit's site: the one Ilay opens with is there anyway (#559).
    func testAFeedWithoutAStarCanBeThereToo() {
        let got = homeFavorites(multis: [multi("tech", false), multi("news", false)], subs: [], feedToo: { $0 == "m::me::tech" }) { _ in "me" }
        XCTAssertEqual(got, [HomeFavorite(key: "m::me::tech", name: "TECH", multi: true)])
    }

    /// Settings › Open Ilay with (#559): there before the lists are, gone once it isn't a favorite.
    func testOpensWithAFavorite() {
        let feed = HomeFavorite(key: "m::me::tech", name: "TECH", multi: true)
        let sub = HomeFavorite(key: "Ninjago", name: "Ninjago", multi: false)
        XCTAssertEqual(shownFavorite(feed.key, HomeFavorites(feeds: nil, communities: nil), opensWith: feed), feed)
        XCTAssertEqual(shownFavorite(feed.key, HomeFavorites(feeds: nil, communities: [sub]), opensWith: feed), feed)
        XCTAssertNil(shownFavorite(feed.key, HomeFavorites(feeds: [], communities: nil), opensWith: feed))
        XCTAssertNil(shownFavorite(nil, HomeFavorites(feeds: nil, communities: nil), opensWith: feed)) // Back to the main feed
        XCTAssertEqual(shownFavorite(sub.key, HomeFavorites(feeds: nil, communities: [sub]), opensWith: feed), sub)
    }

    func testNoFavoritesNoRow() {
        XCTAssertTrue(homeFavorites(multis: [multi("a", false)], subs: [sub("b", false)]) { _ in "me" }.isEmpty)
    }

    func testACustomFeedReadsRedditsFavoriteFlag() {
        let starred = Multireddit.fromData(parseJsonOrNull(#"{"name":"gpt","display_name":"GPT","path":"/user/me/m/gpt/","is_favorited":true}"#)!)
        let plain = Multireddit.fromData(parseJsonOrNull(#"{"name":"x","path":"/user/me/m/x/"}"#)!)
        XCTAssertTrue(starred.isFavorited)
        XCTAssertFalse(plain.isFavorited)
    }
}
