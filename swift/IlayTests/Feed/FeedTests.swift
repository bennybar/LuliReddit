import SwiftUI
import UIKit
import XCTest
@testable import Ilay

@MainActor private func eventually(_ condition: () -> Bool) async {
    for _ in 0..<500 where !condition() { try? await Task.sleep(for: .milliseconds(5)) }
    XCTAssertTrue(condition(), "timed out")
}

private func post(_ id: String, type: PostType = .selfPost, sub: String = "pics", title: String = "t", change: (inout Post) -> Void = { _ in }) -> Post {
    var p = Post(
        id: id, fullname: "t3_\(id)", title: title, subreddit: sub, subredditPrefixed: "r/\(sub)", author: "a",
        score: 1, numComments: 0, upvoteRatio: 1, createdUtc: 0, permalink: "/p/\(id)", url: "https://example.com/\(id)", domain: "example.com", type: type
    )
    change(&p)
    return p
}

private func config(_ display: PostDisplay, width: CGFloat = 402, carousel: Bool = true, autoplay: Bool = true) -> FeedRowConfig {
    FeedRowConfig(
        display: display, midResThumbnails: true, blurNsfw: true, autoplayMedia: autoplay, feedGalleryCarousel: carousel,
        subredditIcons: true, trackHistory: true, dimReadTextOnly: false, dimRead: true, seedColor: 0, textScale: 1, width: width, scale: 3
    )
}

/// Port of FabScrollTest.kt.
@MainActor final class FabScrollTests: XCTestCase {
    /// #539: past either end, a list bounces rather than scrolls.
    func testAPageTooShortToScrollStaysWhereItIs() {
        XCTAssertEqual(FabScroll.offset(120, top: 100, bottom: 34, content: 300, height: 800), -100)
        XCTAssertEqual(FabScroll.offset(-180, top: 100, bottom: 34, content: 3000, height: 800), -100)
        XCTAssertEqual(FabScroll.offset(2300, top: 100, bottom: 34, content: 3000, height: 800), 2234)
        XCTAssertEqual(FabScroll.offset(500, top: 100, bottom: 34, content: 3000, height: 800), 500)
    }

    func testFoldsScrollingDownOpensScrollingUpAndIgnoresFlingsAndJitter() {
        let fab = FabScroll()
        XCTAssertTrue(fab.expanded)
        fab.onScroll(available: -60, userInput: true)
        XCTAssertFalse(fab.expanded)
        fab.onScroll(available: 0.5, userInput: true)
        XCTAssertFalse(fab.expanded)
        fab.onScroll(available: 60, userInput: false)
        XCTAssertFalse(fab.expanded)
        fab.onScroll(available: 60, userInput: true)
        XCTAssertTrue(fab.expanded)
    }

    func testANudgeDoesNotFoldItAScrollThatKeepsGoingDoes() {
        // #177
        let fab = FabScroll()
        fab.onScroll(available: -20, userInput: true)
        XCTAssertTrue(fab.expanded)
        fab.onScroll(available: -20, userInput: true)
        XCTAssertTrue(fab.expanded)
        fab.onScroll(available: -20, userInput: true)
        XCTAssertFalse(fab.expanded)
        // Turning around starts the count again.
        fab.onScroll(available: 30, userInput: true)
        XCTAssertFalse(fab.expanded)
        fab.onScroll(available: -10, userInput: true)
        fab.onScroll(available: 30, userInput: true)
        XCTAssertFalse(fab.expanded)
        fab.onScroll(available: 30, userInput: true)
        XCTAssertTrue(fab.expanded)
    }
}

/// Port of PagedSourceTest.kt.
@MainActor final class PagedSourceTests: XCTestCase {
    func testAPageFetchedBeforeARefreshDoesNotLandOnTheRefreshedList() async {
        var firstPages = 0
        var oldSecond: CheckedContinuation<Listing<String>, Never>?
        let source = PagedSource<String> { @MainActor after in
            if after == nil {
                firstPages += 1
                return firstPages == 1 ? Listing(items: ["old-first"], after: "p2") : Listing(items: ["fresh-first"], after: "p2-fresh")
            }
            return await withCheckedContinuation { oldSecond = $0 }
        }
        source.start()
        await eventually { !source.state.loading }
        source.loadMore() // page two of the old list, still in flight…
        await eventually { oldSecond != nil }
        let refresh = source.load() // …when the list is refreshed
        oldSecond?.resume(returning: Listing(items: ["old-second"], after: "p3"))
        await refresh.value
        try? await Task.sleep(for: .milliseconds(20))

        XCTAssertEqual(source.state.items, ["fresh-first"])
        XCTAssertEqual(source.state.after, "p2-fresh")
        XCTAssertFalse(source.state.loadingMore)
    }

    func testASilentRefreshFailingKeepsTheList() async {
        var fail = false
        let source = PagedSource<String> { @MainActor _ in
            if fail { throw URLError(.notConnectedToInternet) }
            return Listing(items: ["a"], after: nil)
        }
        source.start()
        await eventually { !source.state.loading }
        fail = true
        await source.load(silent: true).value
        XCTAssertEqual(source.state.items, ["a"])
        XCTAssertNil(source.state.error)
    }

    func testARefreshThatFailsKeepsTheRowsTheErrorViewIsForAnEmptyList() async {
        var fail = false
        let source = PagedSource<String> { @MainActor _ in
            if fail { throw URLError(.notConnectedToInternet) }
            return Listing(items: ["a"], after: nil)
        }
        source.start()
        await eventually { !source.state.loading }
        fail = true
        await source.load().value
        XCTAssertEqual(source.state.items, ["a"])
        XCTAssertNil(source.state.error)
        XCTAssertFalse(source.state.loading)

        let empty = PagedSource<String> { @MainActor _ in throw URLError(.notConnectedToInternet) }
        await empty.load().value
        XCTAssertNotNil(empty.state.error)
    }
}

/// SwipeActionsTest.kt tested a hand-made gesture state machine. Swipes are UIKit's list
/// swipes here, as in Mail, which handle dragging, thresholds, the haptic and right-to-left
/// mirroring. What's ours is what each side means.
final class PostSwipeTests: XCTestCase {
    func testASideWithNoActionDoesNothing() {
        XCTAssertNil(PostSwipe.effective(.none, dismissible: true, frontpage: true))
        XCTAssertNil(PostSwipe.effective(.collapse, dismissible: true, frontpage: true))
    }

    func testDismissOnlyInHomeAndForYou() {
        XCTAssertEqual(PostSwipe.effective(.dismiss, dismissible: true, frontpage: true), .dismiss)
        XCTAssertNil(PostSwipe.effective(.dismiss, dismissible: false, frontpage: true))
    }

    func testHideSubredditOnlyOnTheFrontPage() {
        XCTAssertEqual(PostSwipe.effective(.hideSub, dismissible: false, frontpage: true), .hideSub)
        XCTAssertNil(PostSwipe.effective(.hideSub, dismissible: true, frontpage: false))
    }

    func testTheRestApplyEverywhere() {
        for action: SwipeAction in [.upvote, .downvote, .save, .reply, .hide, .translate] {
            XCTAssertEqual(PostSwipe.effective(action, dismissible: false, frontpage: false), action)
        }
    }
}

final class FeedPagingTests: XCTestCase {
    func testNearEnd() {
        XCTAssertFalse(PostListCoordinator.isNearEnd(lastVisible: 3, total: 26, fromEnd: 11))
        XCTAssertTrue(PostListCoordinator.isNearEnd(lastVisible: 15, total: 26, fromEnd: 11))
        XCTAssertFalse(PostListCoordinator.isNearEnd(lastVisible: 0, total: 0, fromEnd: 11))
    }

    func testAMultiredditKey() {
        XCTAssertEqual(FeedController.multi("m::me::cats")?.user, "me")
        XCTAssertEqual(FeedController.multi("m::me::cats")?.name, "cats")
        XCTAssertNil(FeedController.multi("m::broken"))
        XCTAssertNil(FeedController.multi("cats"))
    }
}

final class VisibilityDwellTests: XCTestCase {
    func testOnlyASecondAtSixtyPercentCountsAndOnlyOnce() {
        var d = VisibilityDwell()
        XCTAssertEqual(d.update(fractions: ["a": 0.7, "b": 0.5], now: 0), [])
        XCTAssertEqual(d.update(fractions: ["a": 0.7, "b": 0.5], now: 0.5), [])
        XCTAssertEqual(d.update(fractions: ["a": 0.7, "b": 0.5], now: 1), ["a"])
        XCTAssertEqual(d.update(fractions: ["a": 0.7, "b": 0.5], now: 3), [])
    }

    func testAFlungPastCardDoesNotCountAndComingBackCountsAgain() {
        var d = VisibilityDwell()
        _ = d.update(fractions: ["a": 1], now: 0)
        XCTAssertEqual(d.update(fractions: [:], now: 0.5), [])
        XCTAssertEqual(d.update(fractions: ["a": 1], now: 1), [])
        XCTAssertEqual(d.update(fractions: ["a": 1], now: 2), ["a"])
        _ = d.update(fractions: [:], now: 3)
        _ = d.update(fractions: ["a": 1], now: 4)
        XCTAssertEqual(d.update(fractions: ["a": 1], now: 5), ["a"])
    }
}

final class FeedVisibilityTests: XCTestCase {
    private func visible(_ posts: [Post], seen: Set<String>? = nil, hidden: Set<String> = [], dismissed: Set<String> = [], subs: Set<String> = [], filters: ContentFilters = ContentFilters(), viewing: String? = nil) -> [String] {
        FeedVisibility(posts: posts, seen: seen, hiddenIds: hidden, dismissedIds: dismissed, hiddenSubs: subs, filters: filters, viewing: viewing).visible().map(\.id)
    }

    func testHiddenDismissedAndHiddenSubreddits() {
        let posts = [post("a"), post("b"), post("c", sub: "Cats"), post("d")]
        XCTAssertEqual(visible(posts, hidden: ["a"], dismissed: ["b"], subs: ["cats"]), ["d"])
    }

    func testAutoHideOnlyDropsPostsWithAReason() {
        let posts = [post("a"), post("b") { $0.feedReason = "why" }, post("c") { $0.feedReason = "why" }]
        XCTAssertEqual(visible(posts, seen: ["a", "b"]), ["a", "c"])
    }

    func testAFilteredSubredditStillShowsOnItsOwnPage() {
        let posts = [post("a", sub: "cats"), post("b", sub: "dogs")]
        let filters = ContentFilters(subreddits: ["cats"])
        XCTAssertEqual(visible(posts, filters: filters), ["b"])
        XCTAssertEqual(visible(posts, filters: filters, viewing: "cats"), ["a", "b"])
    }

    func testAPageBoundaryRepeatingAPostKeepsIdsUnique() {
        XCTAssertEqual(visible([post("a"), post("b"), post("a")]), ["a", "b"])
    }
}

/// Port of HideReadTest.kt: For You hides read posts at the next load (#490); the Hide read posts button (#493).
final class HideReadTests: XCTestCase {
    private func ids(_ s: String...) -> [Post] { s.map { id in post(id) { $0.feedReason = "For you" } } }

    private func shown(_ state: FeedState) -> [String] {
        let v = FeedVisibility(posts: state.posts, seen: state.readAtLoad, hiddenIds: [], dismissedIds: [], hiddenSubs: [], filters: ContentFilters(), viewing: nil)
        return state.posts.filter { v.why($0) == nil }.map(\.id)
    }

    func testAPostReadAfterTheListLoadedStaysUntilTheNextLoad() {
        var loaded = FeedState(posts: ids("a", "b", "c"), sort: .hot, time: .day, readAtLoad: ["a"])
        // b read meanwhile (Mark read on scroll): still there.
        XCTAssertEqual(shown(loaded), ["b", "c"])
        // The next load sees it read.
        loaded.readAtLoad = ["a", "b"]
        XCTAssertEqual(shown(loaded), ["c"])
    }

    func testANewPageHidesItsReadPostsButNotOnesAlreadyInTheList() {
        let loaded = FeedState(posts: ids("a", "b", "c"), sort: .hot, time: .day, after: "t3_c")
        // b and d read by now; b was shown before, d is new; c comes again at the page boundary.
        let more = loaded.plusPage(ids("c", "d", "e"), after: "t3_e", read: ["b", "c", "d"])
        XCTAssertEqual(more.readAtLoad, ["d"])
        XCTAssertEqual(shown(more), ["a", "b", "c", "c", "e"])
        XCTAssertEqual(more.after, "t3_e")
    }

    func testHidingReadPostsGoesToTheFirstPostLeftBelowTheOneOnTop() {
        // The issue's example: 1–3 read, 3 on top; 4 onward unread.
        let before = ids("1", "2", "3", "4", "5", "6", "7")
        XCTAssertEqual(firstLeftFrom(before, read: ["1", "2", "3"], top: "3"), "4")
        // Read posts below the top are skipped too.
        XCTAssertEqual(firstLeftFrom(before, read: ["3", "4", "5"], top: "3"), "6")
    }

    func testNoScrollWhenTheTopPostStaysIsUnknownOrNothingIsLeftBelow() {
        let before = ids("1", "2", "3")
        XCTAssertNil(firstLeftFrom(before, read: ["1"], top: "2"))
        XCTAssertNil(firstLeftFrom(before, read: ["1"], top: nil))
        XCTAssertNil(firstLeftFrom(before, read: ["2", "3"], top: "2"))
    }
}

/// Slots are fixed from the post's dimensions, so a cell never resizes when images arrive.
@MainActor final class PostRowTests: XCTestCase {
    private func image(_ w: Int?, _ h: Int?) -> Post {
        post("i", type: .image) {
            $0.previewUrl = "https://example.com/full.jpg"
            $0.previewMedUrl = "https://example.com/mid.jpg"
            $0.previewWidth = w
            $0.previewHeight = h
        }
    }

    private func slot(_ row: PostRow) -> (url: URL?, height: CGFloat, pixels: Int, play: Bool, pill: MediaPillInfo?)? {
        if case let .image(url, height, pixels, play, pill) = row.media { (url, height, pixels, play, pill) } else { nil }
    }

    func testDefaultKeepsTheShapeClampedOneToTwo() {
        let width = config(.large).mediaWidth
        XCTAssertEqual(slot(PostRow(image(1000, 1000), config: config(.large)))?.height, width.rounded())
        XCTAssertEqual(slot(PostRow(image(100, 1000), config: config(.large)))?.height, (width * 2).rounded())
        XCTAssertEqual(slot(PostRow(image(4000, 1000), config: config(.large)))?.height, (width / 2).rounded())
        XCTAssertEqual(slot(PostRow(image(nil, nil), config: config(.large)))?.height, (width * 9 / 16).rounded())
    }

    func testCardsIsAFixedBanner() {
        XCTAssertEqual(slot(PostRow(image(100, 1000), config: config(.card)))?.height, 180)
    }

    func testCalmFallsBackToSixteenByTen() {
        let width = config(.calm).mediaWidth
        XCTAssertEqual(slot(PostRow(image(nil, nil), config: config(.calm)))?.height, (width * 10 / 16).rounded())
    }

    func testCalmCardsMediaRunsEdgeToEdgeOfTheCard() {
        XCTAssertEqual(config(.calmCards, width: 400).mediaWidth, 376)
        XCTAssertEqual(config(.calm, width: 400).mediaWidth, 354)
        XCTAssertEqual(config(.large, width: 400).mediaWidth, 368)
    }

    func testMidResWhenTheDataSaverIsOnAndADirectLinkUsesItsUrl() {
        XCTAssertEqual(slot(PostRow(image(10, 10), config: config(.large)))?.url?.absoluteString, "https://example.com/mid.jpg")
        let direct = post("d", type: .image)
        XCTAssertEqual(slot(PostRow(direct, config: config(.large)))?.url?.absoluteString, direct.url)
    }

    func testTheCardAsksForWhatThePrefetcherWarmed() {
        let row = PostRow(image(1000, 500), config: config(.large))
        XCTAssertEqual(row.prefetch.first?.pixels, slot(row)?.pixels)
        XCTAssertEqual(row.prefetch.first?.url, slot(row)?.url)
    }

    func testMiniWarmsNothingButItsAvatar() {
        XCTAssertTrue(PostRow(image(10, 10), config: config(.mini)).prefetch.isEmpty)
        if case .thumbnail = PostRow(image(10, 10), config: config(.mini)).media {} else { XCTFail() }
    }

    func testABlurredMiniThumbnailShowsNoImage() {
        let p = post("n", type: .image) {
            $0.over18 = true
            $0.previewUrl = "https://example.com/x.jpg"
        }
        if case let .thumbnail(url, _, symbol, _) = PostRow(p, config: config(.mini)).media {
            XCTAssertNil(url)
            XCTAssertEqual(symbol, "eye.slash")
        } else {
            XCTFail()
        }
    }

    func testVideoPlaysInlineUnlessBlurredOffOrExternal() {
        let v = post("v", type: .video) {
            $0.hlsUrl = "https://v.redd.it/x/HLSPlaylist.m3u8"
            $0.previewWidth = 16
            $0.previewHeight = 9
        }
        if case .video = PostRow(v, config: config(.calm)).media {} else { XCTFail("inline") }
        if case .image = PostRow(v, config: config(.calm, autoplay: false)).media {} else { XCTFail("autoplay off") }
        var nsfw = v
        nsfw.over18 = true
        if case .image = PostRow(nsfw, config: config(.calm)).media {} else { XCTFail("blurred") }
        let external = post("y", type: .video) { $0.url = "https://youtube.com/watch?v=x"; $0.domain = "youtube.com" }
        let row = PostRow(external, config: config(.large))
        XCTAssertEqual(slot(row)?.pill?.label, "YouTube")
        XCTAssertEqual(row.externalVideoLabel, "YouTube")
    }

    func testGalleryCarouselHeightIsClampedAndOneImageIsNoCarousel() {
        let images = (0..<3).map { GalleryImage(url: "https://example.com/\($0).jpg", width: 1000, height: 1000) }
        let g = post("g", type: .gallery) { $0.gallery = images }
        if case let .gallery(carousel, _) = PostRow(g, config: config(.large)).media { XCTAssertEqual(carousel, 300) } else { XCTFail() }
        if case let .gallery(carousel, _) = PostRow(g, config: config(.card)).media { XCTAssertEqual(carousel, 220) } else { XCTFail() }
        if case let .gallery(carousel, _) = PostRow(g, config: config(.large, carousel: false)).media { XCTAssertNil(carousel) } else { XCTFail() }
        let one = post("o", type: .gallery) { $0.gallery = [images[0]] }
        if case let .gallery(carousel, _) = PostRow(one, config: config(.large)).media { XCTAssertNil(carousel) } else { XCTFail() }
    }

    func testBlurLabelsAndCalmReason() {
        let n = PostRow(post("n") { $0.over18 = true }, config: config(.calm))
        XCTAssertTrue(n.blur)
        XCTAssertEqual(n.blurLabel, "NSFW")
        let s = PostRow(post("s") { $0.spoiler = true }, config: config(.calm))
        XCTAssertEqual(s.blurLabel, "Spoiler")
        let r = PostRow(post("r") { $0.feedReason = "Popular · r/pics" }, config: config(.calm))
        XCTAssertEqual(r.calmReason, "Popular")
    }

    func testDecodeSizeCoversTheSlotInWholeSteps() {
        let slotSize = CGSize(width: 100, height: 100)
        XCTAssertEqual(feedDecodePixels(slot: slotSize, scale: 3, imageWidth: 100, imageHeight: 100), 320)
        // A 2:1 image: its height has to cover 100pt, so its long side is 200pt.
        XCTAssertEqual(feedDecodePixels(slot: slotSize, scale: 3, imageWidth: 2000, imageHeight: 1000), 640)
        // Unknown shape: half as much again as the slot, like RemoteImage.
        XCTAssertEqual(feedDecodePixels(slot: slotSize, scale: 3), 512)
        // A sliver of a very long image isn't worth a huge decode.
        XCTAssertEqual(feedDecodePixels(slot: slotSize, scale: 3, imageWidth: 100, imageHeight: 10_000), 640)
    }
}

@MainActor final class FeedControllerTests: XCTestCase {
    private final class Stub {
        var pages: [String?: Result<Listing<Post>, Error>] = [:]
        var cached: Listing<Post>?
        var cachedIsOld = false // saved longer ago than any age limit asked for
        var calls: [String?] = []
        var limits: [Int] = []
        var gate: CheckedContinuation<Void, Never>?
        var holdNext = false

        var source: FeedSource {
            FeedSource(
                posts: { @MainActor [self] _, _, after, limit in
                    limits.append(limit)
                    calls.append(after)
                    if holdNext {
                        holdNext = false
                        await withCheckedContinuation { gate = $0 }
                    }
                    return try pages[after, default: .success(Listing(items: []))].get()
                },
                cached: { @MainActor [self] _, _, maxAge in maxAge != nil && cachedIsOld ? nil : cached }
            )
        }
    }

    private func ids(_ c: FeedController) -> [String] { c.ui.state?.posts.map(\.id) ?? [] }

    func testPaintsTheCachedPageThenTheFreshOne() async {
        let stub = Stub()
        stub.cached = Listing(items: [post("old")], after: "c")
        stub.holdNext = true
        stub.pages[nil] = .success(Listing(items: [post("new")], after: "n"))
        let c = FeedController(key: "cats", source: stub.source)
        c.start()
        await eventually { ids(c) == ["old"] && stub.gate != nil }
        // Paging off a cached page would be overwritten by the fresh one.
        c.loadMore()
        XCTAssertEqual(c.ui.state?.loadingMore, false)
        stub.gate?.resume()
        await eventually { ids(c) == ["new"] }
        XCTAssertEqual(c.ui.state?.after, "n")
    }

    func testRetriesOnceThenKeepsTheCachedPageRatherThanAnError() async {
        let stub = Stub()
        stub.cached = Listing(items: [post("old")])
        stub.pages[nil] = .failure(URLError(.notConnectedToInternet))
        let c = FeedController(key: "cats", source: stub.source)
        // A pull, not start(): that one waits 3 s and 10 s between its tries (#393).
        await c.refresh()
        XCTAssertEqual(stub.calls.count, 2)
        XCTAssertEqual(ids(c), ["old"])
    }

    // #512: a page saved days ago isn't painted as if it were the feed...
    func testASavedPageTooOldIsNotPaintedWhileTheFeedLoads() async {
        let stub = Stub()
        stub.cached = Listing(items: [post("old")])
        stub.cachedIsOld = true
        stub.holdNext = true
        stub.pages[nil] = .success(Listing(items: [post("new")]))
        let c = FeedController(key: "cats", source: stub.source)
        let done = Task { await c.refresh() }
        await eventually { stub.gate != nil }
        XCTAssertEqual(ids(c), [], "the loading view, not the old page")
        stub.gate?.resume()
        await done.value
        XCTAssertEqual(ids(c), ["new"])
    }

    // ...but with nothing else to show, it still beats an error.
    func testASavedPageTooOldToPaintStillBeatsAnError() async {
        let stub = Stub()
        stub.cached = Listing(items: [post("old")])
        stub.cachedIsOld = true
        stub.pages[nil] = .failure(URLError(.notConnectedToInternet))
        let c = FeedController(key: "cats", source: stub.source)
        await c.refresh()
        XCTAssertEqual(ids(c), ["old"])
    }

    // #492: the list counts the posts it looked through, so it can stop and ask.
    func testCountsThePostsItLookedThroughAndLooksFurtherWhenAsked() async {
        let stub = Stub()
        stub.pages[nil] = .success(Listing(items: [post("a"), post("b"), post("c")], after: "p2"))
        stub.pages["p2"] = .success(Listing(items: [post("d"), post("e")], after: "p3"))
        let c = FeedController(key: "cats", source: stub.source)
        await c.refresh()
        XCTAssertEqual(c.ui.state?.lookedAt, 3)
        c.loadMore()
        await eventually { c.ui.state?.lookedAt == 5 }
        XCTAssertEqual(c.ui.state?.lookedAt, 5)
        XCTAssertEqual(c.ui.state?.lookedEnough, false)
        c.lookFurther()
        XCTAssertEqual(c.ui.state?.lookUntil, 5 + 1000)
        // Each tap looks twice as far, up to 4,000 posts.
        c.lookFurther()
        XCTAssertEqual(c.ui.state?.lookUntil, 5 + 2000)
        c.lookFurther()
        c.lookFurther()
        XCTAssertEqual(c.ui.state?.lookUntil, 5 + 4000)
    }

    func testAFailedFirstLoadWithNoCacheIsAnError() async {
        let stub = Stub()
        stub.pages[nil] = .failure(URLError(.notConnectedToInternet))
        let c = FeedController(key: "cats", source: stub.source)
        // A pull, not start(): that one waits 3 s and 10 s between its tries (#393).
        await c.refresh()
        XCTAssertTrue(c.ui.isError)
    }

    func testAPageInFlightForTheOldListIsDropped() async {
        let stub = Stub()
        stub.pages[nil] = .success(Listing(items: [post("a")], after: "p2"))
        stub.pages["p2"] = .success(Listing(items: [post("stale")], after: "p3"))
        let c = FeedController(key: "cats", source: stub.source)
        c.start()
        await eventually { ids(c) == ["a"] && !c.isBuilding }
        stub.holdNext = true
        c.loadMore()
        await eventually { stub.gate != nil }
        stub.pages[nil] = .success(Listing(items: [post("b")], after: "p9"))
        await c.refresh()
        stub.gate?.resume()
        try? await Task.sleep(for: .milliseconds(20))
        XCTAssertEqual(ids(c), ["b"])
        XCTAssertEqual(c.ui.state?.after, "p9")
    }

    func testLoadMoreAppendsAndAFailureClearsTheSpinner() async {
        let stub = Stub()
        stub.pages[nil] = .success(Listing(items: [post("a")], after: "p2"))
        stub.pages["p2"] = .success(Listing(items: [post("b")], after: nil))
        let c = FeedController(key: "cats", source: stub.source)
        c.start()
        await eventually { !c.isBuilding }
        c.loadMore()
        await eventually { ids(c) == ["a", "b"] }
        XCTAssertEqual(c.ui.state?.hasMore, false)

        let failing = Stub()
        failing.pages[nil] = .success(Listing(items: [post("a")], after: "p2"))
        failing.pages["p2"] = .failure(URLError(.timedOut))
        let d = FeedController(key: "cats", source: failing.source)
        d.start()
        await eventually { !d.isBuilding }
        d.loadMore()
        await eventually { failing.calls.count == 2 && d.ui.state?.loadingMore == false }
        XCTAssertEqual(ids(d), ["a"])
    }

    func testAStaleFeedStagesNewPostsBehindThePill() async {
        let stub = Stub()
        stub.pages[nil] = .success(Listing(items: [post("a")], after: "p2"))
        let c = FeedController(key: "cats", source: stub.source)
        c.start()
        await eventually { !c.isBuilding }
        stub.pages[nil] = .success(Listing(items: [post("new"), post("a")], after: "q2"))
        c.refreshIfStale(maxAgeMillis: 0)
        await eventually { c.ui.state?.hasPending == true }
        XCTAssertEqual(ids(c), ["a"]) // not yanked out from under the user
        c.applyPending()
        XCTAssertEqual(ids(c), ["new", "a"])
        XCTAssertEqual(c.ui.state?.after, "q2")
        XCTAssertEqual(c.ui.state?.hasPending, false)
    }

    func testNothingNewStagesNothing() async {
        let stub = Stub()
        stub.pages[nil] = .success(Listing(items: [post("a")]))
        let c = FeedController(key: "cats", source: stub.source)
        c.start()
        await eventually { !c.isBuilding }
        c.refreshIfStale(maxAgeMillis: 0)
        await eventually { stub.calls.count == 2 }
        try? await Task.sleep(for: .milliseconds(20))
        XCTAssertEqual(c.ui.state?.hasPending, false)
    }

    // A page was loading when a quiet reload began and then failed: the list stays, without
    // the spinner of the page that was dropped, and pages again.
    func testAReloadThatFailsClearsTheSpinnerOfThePageItDropped() async {
        let stub = Stub()
        stub.pages[nil] = .success(Listing(items: [post("a")], after: "p2"))
        stub.pages["p2"] = .success(Listing(items: [post("b")], after: nil))
        let c = FeedController(key: "cats", source: stub.source)
        await c.refresh()
        stub.holdNext = true
        c.loadMore()
        await eventually { stub.gate != nil }
        XCTAssertEqual(c.ui.state?.loadingMore, true)
        stub.pages[nil] = .failure(URLError(.notConnectedToInternet))
        await c.refresh()
        XCTAssertEqual(ids(c), ["a"])
        XCTAssertEqual(c.ui.state?.loadingMore, false)
        stub.gate?.resume()
        try? await Task.sleep(for: .milliseconds(20))
        XCTAssertEqual(ids(c), ["a"])
        c.loadMore()
        await eventually { ids(c) == ["a", "b"] }
    }

    // The saved page painted for one sort isn't what a failed load of another sort falls back to.
    func testASortChangeOverThePaintedSavedPageDoesNotKeepItsPosts() async {
        let stub = Stub()
        stub.cached = Listing(items: [post("old")], after: "c")
        stub.holdNext = true
        let c = FeedController(key: "cats", source: stub.source)
        c.start()
        await eventually { ids(c) == ["old"] && stub.gate != nil }
        stub.cached = nil // the new sort has no saved page
        stub.pages[nil] = .failure(URLError(.notConnectedToInternet))
        c.changeSort(.top, time: .week)
        await eventually { c.ui.isError }
        XCTAssertEqual(ids(c), [])
        stub.gate?.resume()
    }

    // #408: a list showing few of its posts asks for the next ones 100 at a time.
    func testCatchingUpAsksForBigPages() async {
        let stub = Stub()
        stub.pages[nil] = .success(Listing(items: [post("a")], after: "p2"))
        stub.pages["p2"] = .success(Listing(items: [post("b")], after: "p3"))
        let c = FeedController(key: "cats", source: stub.source)
        await c.refresh()
        c.loadMore(catchUp: true)
        await eventually { ids(c) == ["a", "b"] }
        XCTAssertEqual(stub.limits, [25, 100])
    }

    // A page staged behind "New posts" doesn't keep an old list from loading anew.
    func testAnOldListWithAStagedPageStillLoadsAnew() async {
        let stub = Stub()
        stub.pages[nil] = .success(Listing(items: [post("a")], after: "p2"))
        let c = FeedController(key: "cats", source: stub.source)
        await c.refresh()
        stub.pages[nil] = .success(Listing(items: [post("new"), post("a")], after: "q2"))
        c.refreshIfStale(maxAgeMillis: 0)
        await eventually { c.ui.state?.hasPending == true }
        stub.pages[nil] = .success(Listing(items: [post("newer")], after: "r2"))
        c.reloadIfOld(maxAgeMillis: 0)
        await eventually { ids(c) == ["newer"] }
        XCTAssertEqual(c.ui.state?.hasPending, false)
    }

    func testASortChangeCancelsTheSlowerOlderBuild() async {
        let stub = Stub()
        stub.pages[nil] = .success(Listing(items: [post("a")]))
        let c = FeedController(key: "cats", source: stub.source)
        c.start()
        await eventually { !c.isBuilding }
        stub.holdNext = true
        stub.pages[nil] = .success(Listing(items: [post("slow")]))
        c.changeSort(.top, time: .week)
        XCTAssertTrue(c.ui.isLoading)
        await eventually { stub.gate != nil }
        stub.pages[nil] = .success(Listing(items: [post("fresh")]))
        c.changeSort(.newest)
        await eventually { ids(c) == ["fresh"] }
        stub.gate?.resume()
        try? await Task.sleep(for: .milliseconds(20))
        XCTAssertEqual(ids(c), ["fresh"])
        XCTAssertEqual(c.sort, .newest)
        XCTAssertEqual(c.time, .week)
    }
}

/// The floating chips (#73, #80, #81).
final class FloatingChipsTests: XCTestCase {
    private let top: CGFloat = 100

    private func tracker(at offset: CGFloat = 0) -> FloatingChipsTracker {
        var t = FloatingChipsTracker()
        t.scrolled(to: offset, min: 0, max: 5000)
        return t
    }

    func testAtTheTopItSitsInItsPlace() {
        let t = tracker()
        XCTAssertEqual(t.y(rowY: 150, top: top, floats: true), 150)
        XCTAssertEqual(t.alpha(y: 150, top: top), 1)
    }

    func testScrollingDownCarriesItAwayWithTheListThenItStaysGone() {
        var t = tracker()
        t.scrolled(to: 20, min: 0, max: 5000)
        // Its place has gone under the bar by as much as it moved: they stay together.
        XCTAssertEqual(t.y(rowY: top - 20, top: top, floats: true), top - 20)
        t.scrolled(to: 900, min: 0, max: 5000)
        XCTAssertEqual(t.shift, -t.height)
        XCTAssertEqual(t.alpha(y: t.y(rowY: nil, top: top, floats: true), top: top), 0)
        t.scrolled(to: 1500, min: 0, max: 5000)
        XCTAssertEqual(t.alpha(y: t.y(rowY: nil, top: top, floats: true), top: top), 0)
    }

    func testScrollingUpBringsItBackFollowingTheFingerAndDownSendsItAway() {
        var t = tracker()
        t.scrolled(to: 900, min: 0, max: 5000)
        t.scrolled(to: 880, min: 0, max: 5000)
        XCTAssertEqual(t.y(rowY: nil, top: top, floats: true), top - t.height + 20)
        t.scrolled(to: 800, min: 0, max: 5000)
        XCTAssertEqual(t.y(rowY: nil, top: top, floats: true), top)
        XCTAssertEqual(t.alpha(y: top, top: top), 1)
        t.scrolled(to: 860, min: 0, max: 5000)
        XCTAssertEqual(t.shift, -t.height)
    }

    func testBackAtTheTopThereIsNoJump() {
        var t = tracker()
        t.scrolled(to: 900, min: 0, max: 5000)
        t.scrolled(to: 800, min: 0, max: 5000)
        // Floating at the bar; its place arrives from above and takes over at the same spot.
        XCTAssertEqual(t.y(rowY: top - 3, top: top, floats: true), top)
        XCTAssertEqual(t.y(rowY: top, top: top, floats: true), top)
        XCTAssertEqual(t.y(rowY: top + 3, top: top, floats: true), top + 3)
    }

    func testOffItNeverFloats() {
        var t = tracker()
        t.scrolled(to: 900, min: 0, max: 5000)
        t.scrolled(to: 800, min: 0, max: 5000)
        XCTAssertEqual(t.alpha(y: t.y(rowY: nil, top: top, floats: false), top: top), 0)
        XCTAssertEqual(t.y(rowY: 150, top: top, floats: false), 150)
    }

    func testRubberBandingAtTheEndDoesNotBringItOut() {
        var t = tracker()
        t.scrolled(to: 1000, min: 0, max: 1000)
        t.scrolled(to: 1080, min: 0, max: 1000) // Past the end…
        t.scrolled(to: 1000, min: 0, max: 1000) // …and bouncing back.
        XCTAssertEqual(t.shift, -t.height)
    }

    func testStoppingHalfWayFinishesWhicheverWayIsNearer() {
        // #504: a few points down no longer put it all away.
        var little = tracker(at: 900)
        little.scrolled(to: 910, min: 0, max: 5000)
        XCTAssertTrue(little.settle(past: true))
        XCTAssertEqual(little.shift, 0)
        XCTAssertFalse(little.settle(past: true))

        var most = tracker(at: 900)
        most.scrolled(to: 900 + most.height * 0.75, min: 0, max: 5000)
        XCTAssertTrue(most.settle(past: true))
        XCTAssertEqual(most.shift, -most.height)

        // Not past its place in the list: it comes back out, however far it went.
        var top = tracker(at: 900)
        top.scrolled(to: 900 + top.height * 0.75, min: 0, max: 5000)
        XCTAssertTrue(top.settle(past: false))
        XCTAssertEqual(top.shift, 0)
    }
}

final class AvatarColorTests: XCTestCase {
    // The same picks as Kotlin's AvatarColorTest: a name keeps its colour on both apps.
    func testANameKeepsItsColourPickedLikeTheCommentAuthorDots() {
        XCTAssertEqual(avatarColor("AskReddit"), Color(argb: 0xFFC46A96))
        XCTAssertEqual(avatarColor("pics"), Color(argb: 0xFF5FA85A))
        XCTAssertEqual(avatarColor("spez"), Color(argb: 0xFF7C5CE0))
        XCTAssertNotEqual(avatarColor("pics"), avatarColor("spez"))
    }
}

/// A small banner near its box's shape fills it, status bar and all (#305); Reddit's desktop
/// sliver still becomes a wash with it sharp across (#294).
final class BannerWashTests: XCTestCase {
    func testABannerNearTheBoxsShapeFillsIt() {
        let box = CGSize(width: 402, height: 196)
        XCTAssertFalse(needsWash(image: CGSize(width: 540, height: 250), box: box, upscale: 2.4))
        XCTAssertTrue(needsWash(image: CGSize(width: 4000, height: 128), box: box, upscale: 4.6))
        XCTAssertFalse(needsWash(image: CGSize(width: 1920, height: 640), box: box, upscale: 0.9))
    }
}

/// A profile's Comments list (#321): only the vote swipes act there, and the same vote again takes it back.
final class ProfileCommentSwipeTests: XCTestCase {
    func testOnlyTheVoteSwipesAct() {
        XCTAssertEqual(profileSwipeVote(.upvote), 1)
        XCTAssertEqual(profileSwipeVote(.downvote), -1)
        for a in SwipeAction.allCases where a != .upvote && a != .downvote {
            XCTAssertNil(profileSwipeVote(a), a.rawValue)
        }
    }

    func testTheSameVoteAgainTakesItBack() {
        XCTAssertEqual(nextVote(current: 0, dir: 1), 1)
        XCTAssertEqual(nextVote(current: 1, dir: 1), 0)
        XCTAssertEqual(nextVote(current: 1, dir: -1), -1)
        XCTAssertEqual(nextVote(current: -1, dir: -1), 0)
        XCTAssertEqual(nextVote(current: -1, dir: 1), 1)
    }
}

/// #535: an open NSFW community's posts aren't blurred with "Also in NSFW communities" off.
@MainActor final class NsfwBlurTests: XCTestCase {
    func testAnOpenNsfwCommunitysPostsAreNotBlurred() {
        let p = post("p", sub: "NsfwSub") { $0.over18 = true }
        var c = config(.card)
        XCTAssertTrue(PostRow(p, config: c).blur)
        c.openNsfw = ["nsfwsub"]
        XCTAssertFalse(PostRow(p, config: c).blur)
        c.openNsfw = ["other"]
        XCTAssertTrue(PostRow(p, config: c).blur)
    }

    func testRefreshCoversRevealedMediaAgain() {
        RevealedMedia.shared.insert("p1")
        XCTAssertTrue(RevealedMedia.shared.contains("p1"))
        RevealedMedia.shared.clear()
        XCTAssertFalse(RevealedMedia.shared.contains("p1"))
    }
}
