import Foundation
import Network
import UIKit
import Observation

struct FeedState: Equatable {
    var posts: [Post]
    var sort: PostSort
    var time: TopTime
    var after: String? = nil
    var loadingMore = false
    var moreFailed = false // the last next-page request failed: the footer offers Retry
    var hasPending = false // a fresh page is staged behind a "New posts" pill
    // The posts already read when they were loaded: For You's "Hide opened posts" hides only
    // these, so a post read while the list is up (Mark read on scroll) stays until the next
    // load, and scrolling back up finds it (#490).
    var readAtLoad: Set<String> = []
    // Posts Reddit sent for this list, read and filtered ones included, and how many the
    // list may look through for posts to show before it stops and asks (#492).
    var lookedAt = 0
    var lookUntil = lookStep
    var lookedStep = lookStep // the last step taken

    var hasMore: Bool { after?.isEmpty == false }
    var lookedEnough: Bool { lookedAt >= lookUntil }

    /// `more` appended as the next page; those of them already in `read` count as read when loaded.
    func plusPage(_ more: [Post], after: String?, read: Set<String>) -> FeedState {
        // A post the list already has keeps what it was: read since it showed, it stays.
        let had = Set(posts.map(\.id))
        var next = self
        next.posts += more
        next.after = after
        next.loadingMore = false
        next.readAtLoad.formUnion(more.lazy.map(\.id).filter { read.contains($0) && !had.contains($0) })
        return next
    }
}

/// The Hide read posts button (#493): the post to bring to the top, the first one left at or
/// below `top` (the first post showing when it was pressed). With `top` hidden the list
/// would stay where the posts above it were, and the unread posts that moved up above it
/// were skipped. Nil when `top` stays (the list keeps its place by itself), isn't known, or
/// nothing below it is left.
func firstLeftFrom(_ before: [Post], read: Set<String>, top: String?) -> String? {
    guard let top, read.contains(top), let i = before.firstIndex(where: { $0.id == top }) else { return nil }
    return before[(i + 1)...].first { !read.contains($0.id) }?.id
}

/// When read or filtered posts leave a list (almost) empty, it fetches on to find some, up to
/// this many posts at a time (#492): with everything read it went back through all of them.
let lookStep = 500
let lookStepMax = 4000

/// How old a community's saved first page may be to be shown while it loads (#512).
private let paintSavedPageFor = 3 * 60 * 60_000

/// A plain feed's last try: how long one request may take before it's asked once more (#492).
private let lastTryRequestLimit = 15_000

/// The feed's async state (Riverpod's AsyncValue<FeedState>).
enum FeedUi {
    case loading
    case error(Error)
    case data(FeedState)

    var state: FeedState? {
        if case let .data(s) = self { s } else { nil }
    }

    var isLoading: Bool {
        if case .loading = self { true } else { false }
    }

    var isError: Bool {
        if case .error = self { true } else { false }
    }
}

/// Where a plain (not For You / Home) feed gets its pages; tests replace it.
struct FeedSource {
    let posts: (_ sort: PostSort, _ time: TopTime, _ after: String?, _ limit: Int) async throws -> Listing<Post>
    let cached: (_ sort: PostSort, _ time: TopTime, _ maxAgeMillis: Int?) async -> Listing<Post>?

    /// The Reddit listing for a feed key.
    @MainActor static func reddit(_ key: String) -> FeedSource {
        let repo = app.repository
        if let (user, name) = FeedController.multi(key) {
            return FeedSource(
                posts: { sort, time, after, limit in try await repo.getMultiPosts(username: user, multiname: name, sort: sort, time: time, after: after, limit: limit) },
                cached: { _, _, _ in nil }
            )
        }
        let subreddit = key.isEmpty ? nil : key
        return FeedSource(
            posts: { sort, time, after, limit in try await repo.getPosts(subreddit: subreddit, sort: sort, time: time, after: after, limit: limit) },
            cached: { sort, time, maxAge in await repo.cachedPosts(subreddit: subreddit, sort: sort, time: time, maxAgeMillis: maxAge) }
        )
    }
}

/// Paging cursor of a page restored from disk (it has no real cursor).
private let restoredPage = "restored"

/// Feed for the frontpage (key == ""), a subreddit (key == name) or a multireddit
/// (key == "m::username::multiname"). Owned by `FeedModule`, so it outlives the screen
/// (back navigation repaints instantly).
@MainActor @Observable final class FeedController {
    let key: String
    private(set) var ui: FeedUi = .loading
    private(set) var sort: PostSort
    private(set) var time: TopTime

    @ObservationIgnored private let source: FeedSource
    @ObservationIgnored private var started = false
    @ObservationIgnored private var cacheConsulted = false
    @ObservationIgnored private var showingCache = false // a cached page is on screen, fresh one in flight
    /// The load gave up on Reddit and shows the saved page: it tries again when the network
    /// comes back (#428), rather than waiting for the keep time or a pull.
    @ObservationIgnored private var onSavedCopy = false
    @ObservationIgnored private var network: NWPathMonitor?
    @ObservationIgnored private var paintedCache: Listing<Post>? // that page, kept while the load tries again (#393)
    /// The cached page on screen was scrolled: its fresh page waits behind "New posts"
    /// rather than replacing the list under the finger.
    @ObservationIgnored private var scrolledOverCache = false
    // Bumped whenever the list is replaced (load, refresh, sort, "New posts"),
    // so a page that was in flight for the old list is dropped, not appended.
    @ObservationIgnored private var generation = 0
    // The generation the last next-page request was made in (see rebuild's failure).
    @ObservationIgnored private var moreGeneration = 0
    /// The last page kept under 40% of its posts once read ones were hidden (#408).
    @ObservationIgnored private var thinPages = false
    @ObservationIgnored private var lastLoaded = 0
    @ObservationIgnored private var buildJob: Task<Void, Never>?
    @ObservationIgnored private var buildToken = 0
    @ObservationIgnored private var moreJob: Task<Void, Never>?
    @ObservationIgnored private var staleJob: Task<Void, Never>?
    @ObservationIgnored private(set) var isBuilding = false
    // A freshly-fetched first page staged behind the "New posts" pill.
    @ObservationIgnored private var pending: [Post]?
    @ObservationIgnored private var pendingAfter: String?
    /// Opens the full-screen media browser (#103) from the post at the top of this feed's
    /// list on screen. Set by that list, which knows what's on screen and what's filtered out.
    @ObservationIgnored var browseMedia: (() -> Void)?
    /// What the feed's floating button does to this feed's list on screen: Scroll to top,
    /// Refresh, Hide read posts, Browse media (#90). Set by that list, as `browseMedia`.
    @ObservationIgnored var fabAction: ((HomeFab) -> Void)?

    private var engines: FeedEngines? { app.feed.engines }
    private var isFrontpage: Bool { key.isEmpty }
    private var current: FeedState? { ui.state }

    /// A multireddit feed key looks like `m::username::multiname`.
    nonisolated static func multi(_ key: String) -> (user: String, name: String)? {
        guard key.hasPrefix("m::") else { return nil }
        let parts = key.components(separatedBy: "::")
        return parts.count == 3 ? (parts[1], parts[2]) : nil
    }

    /// How long a loaded frontpage is kept before returning to it loads a new one (Settings → Keep feed for).
    private var keepMillis: Int { app.settings.value.feedKeepMinutes * 60_000 }
    // With the Posts tab on r/all (Settings) the frontpage is a plain pushed page.
    private var forYou: Bool { isFrontpage && !app.settings.value.postsTabAll && app.settings.value.forYouFeed && engines != nil }

    /// For You with your Reddit Home blended in (it reads Home in the hidden browser too).
    private var blendOn: Bool {
        let s = app.settings.value
        return forYou && s.blendHome && s.redditHomeAllowed
    }

    /// Experimental Reddit Home (opt-in after a risk warning in Settings).
    private var redditHome: Bool {
        let s = app.settings.value
        return isFrontpage && !s.postsTabAll && s.redditHomeAllowed && s.redditHomeFeed && engines != nil
    }

    /// Home and For You open with the shuffling deck and deal their cards in,
    /// rather than painting the last saved page and then swapping it out.
    var deckMode: Bool { redditHome || forYou }

    init(key: String, source: FeedSource? = nil) {
        self.key = key
        self.source = source ?? .reddit(key)
        // A subreddit can have its own default (#60), set in its About sheet.
        let own = app.settings.value.subredditSorts[key.lowercased()]
        sort = own?.sort ?? app.settings.value.defaultSort
        time = own?.time ?? .day
        // Every feed, not only the frontpage: with a favorite shown on Home (#311) there may
        // be no frontpage feed, and "Refresh feed on open" never knew the app had left.
        AppAway.watch()
        if key.isEmpty { watchNetwork(true) }
    }

    // The frontpage watches the network all along; another feed only while it shows its saved
    // page (#470: a community feed opened before the network was up kept it until a pull).
    // Not for good: a feed dropped from FeedModule's cache is never disposed.
    private func watchNetwork(_ on: Bool) {
        if on == (network != nil) { return }
        guard on else {
            network?.cancel()
            network = nil
            return
        }
        let monitor = NWPathMonitor()
        // The first report is the network as it is now, not a change: with it up and Reddit
        // failing, loading again at once only failed again (three more tries).
        var first = true
        monitor.pathUpdateHandler = { [weak self] path in
            if first {
                first = false
                return
            }
            guard path.status == .satisfied else { return }
            Task { @MainActor in
                guard let self, self.onSavedCopy, !self.isBuilding, self.current != nil else { return }
                self.rebuild(showLoading: false, retry: true)
            }
        }
        monitor.start(queue: DispatchQueue(label: "ilay.feed.network"))
        network = monitor
    }

    /// First use: builds the feed (Riverpod builds a provider on first watch).
    func start() {
        if started { return }
        started = true
        // Reddit Home deals its cards straight from the page; the full posts (media,
        // video, NSFW…) arrive moments later and replace them in place.
        if isFrontpage {
            engines?.onHomeUpgrades = { [weak self] full in
                guard let self, var cur = self.current else { return }
                let byId = Dictionary(full.map { ($0.id, $0) }, uniquingKeysWith: { a, _ in a })
                if !cur.posts.contains(where: { byId[$0.id] != nil }) { return }
                cur.posts = cur.posts.map { byId[$0.id] ?? $0 }
                self.ui = .data(cur)
            }
        }
        if app.navigator.restoredProcess && deckMode {
            app.navigator.restoredProcess = false // once; a later frontpage (account switch) loads normally
            restoreOrBuild()
        } else {
            // A fresh start tries again too: the network may not be up yet (#393).
            rebuild(showLoading: deckMode, retry: true)
        }
    }

    /// Back after iOS ended the app in the background: Home / For You show the page
    /// saved with the last load if it's younger than the "Keep feed for" time, exactly
    /// as if the app had stayed open; otherwise they load as usual.
    private func restoreOrBuild() {
        ui = .loading
        isBuilding = true
        buildToken += 1
        let token = buildToken
        buildJob = Task { [self] in
            let savedAt = try? await (redditHome ? engines?.homeCachedFirstPageTime() : engines?.forYouCachedFirstPageTime())
            // "Refresh feed on open" (#312): a new feed, painted from the saved page first (build).
            let fresh = !app.settings.value.refreshFeedOnOpen && (savedAt ?? nil).map { nowMillis() - $0 < keepMillis } == true
            let page = fresh ? await cachedFirstPage() : nil
            guard token == buildToken else { return }
            isBuilding = false
            if let page, let savedAt = savedAt ?? nil {
                lastLoaded = savedAt
                if redditHome { engines?.homeStatus = .saved(at: savedAt) }
                // The saved page has no paging cursor: mark it so reaching its
                // end fetches more (see loadMore) instead of stopping there.
                ui = .data(FeedState(posts: page.items, sort: sort, time: time, after: page.after ?? restoredPage, readAtLoad: app.history.ids))
            } else {
                // Tries again too (#442): this is the morning open after iOS ended the app
                // overnight, when the network may not be up yet. With one try, a failure showed
                // last night's saved page as if it were a load, kept for the "Keep feed for" time.
                rebuild(showLoading: true, retry: true)
            }
        }
    }

    /// Returning to the frontpage (from a post, or the app from the background): it
    /// keeps its posts for the "Keep feed for" time; after that it loads anew, as on a
    /// fresh launch. Pull-to-refresh is the way to replace it sooner.
    func refreshIfExpired() {
        if isBuilding || current == nil { return }
        if nowMillis() - lastLoaded < keepMillis, !AppAway.backAfter(lastLoaded) { return }
        rebuild(showLoading: deckMode, retry: true)
    }

    func dispose() {
        watchNetwork(false)
        if isFrontpage {
            engines?.onHomeUpgrades = nil
            engines?.disposeHome()
        }
        buildJob?.cancel()
        moreJob?.cancel()
        staleJob?.cancel()
        generation += 1
    }

    /// "Hide read posts": drops posts already in history as each page arrives.
    /// Filtering when fetched rather than live keeps a post you've just read (or
    /// scrolled past) from vanishing under you; the next load skips it. It covers For You
    /// too (#148); For You's own option hides them at the next load too (FeedState.readAtLoad,
    /// #490). Reddit Home is left as Reddit sends it. Feeds only (front page, custom feeds) unless "Also in
    /// subreddits" is on: browsing one subreddit you often want to see what you've read.
    private func dropRead(_ listing: Listing<Post>) -> Listing<Post> {
        let s = app.settings.value
        if redditHome || !s.hideReadPosts { return listing }
        // The feed the Posts tab shows (r/all with that setting) counts as the front page here.
        let subreddit = !key.isEmpty && !key.hasPrefix("m::") && key != s.postsTabKey
        if subreddit && !s.hideReadInSubreddits { return listing }
        let read = app.history.ids
        if read.isEmpty { return listing }
        return Listing(items: listing.items.filter { !read.contains($0.id) }, after: listing.after, fromCache: listing.fromCache)
    }

    /// The page, and how many posts Reddit sent for it, read ones included (#492).
    /// `big`: the list shows few of the posts it has (filters, hidden communities): the next
    /// pages come 100 at a time rather than 25, one request in place of four (#408).
    private func fetch(after: String? = nil, big: Bool = false, requestLimit: Int? = nil) async throws -> (Listing<Post>, Int) {
        // Only past the first page: the first one's cached copy is filed under 25.
        let limit = after != nil && (big || thinPages) ? 100 : 25
        let raw = try await fetchRaw(after, limit: limit, requestLimit: requestLimit)
        var looked = raw.items.count
        var page = dropRead(raw)
        thinPages = !raw.items.isEmpty && page.items.count * 10 < raw.items.count * 4
        // A page that was all read comes back empty, and an empty page never asks
        // for the next one: try a few more before giving up.
        var tries = 0
        while page.items.isEmpty, let next = page.after, tries < 3 {
            tries += 1
            let more = try await fetchRaw(next, limit: 100, requestLimit: requestLimit)
            looked += more.items.count
            page = dropRead(more)
        }
        // A post you voted on, saved or opened keeps its own copy of the score, comment count
        // and saved state (PostOverrides): Reddit's fresh one replaces it, or the card showed
        // them as they were then. Not For You or Home: a page of theirs can carry a copy
        // fetched with an earlier page, older than a vote made since.
        if !page.fromCache, !deckMode {
            let overridden = app.postOverrides.state
            if !overridden.isEmpty {
                for p in page.items where overridden[p.id] != nil { app.postOverrides.syncFromServer(p) }
            }
        }
        return (page, looked)
    }

    /// `requestLimit`: how long this one request may take, else it fails as too slow (see `rebuild`).
    private func fetchRaw(_ after: String?, limit: Int = 25, requestLimit: Int? = nil) async throws -> Listing<Post> {
        let loaded = current?.posts ?? []
        // Reddit Home (falls back to For You itself, with a notice) and For
        // You are ranked/loaded by the For You module.
        if redditHome, let engines { return try await engines.homePage(after: after, loaded: loaded) }
        if forYou, let engines { return try await engines.forYouPage(after: after, loaded: loaded) }
        let (source, sort, time) = (source, sort, time)
        guard let requestLimit else { return try await source.posts(sort, time, after, limit) }
        if let page = try await withTimeoutOrNil(requestLimit, { try await source.posts(sort, time, after, limit) }) { return page }
        if requestLimit < lastTryRequestLimit { throw URLError(.timedOut) }
        // No answer in that long: asked again, once.
        guard let page = try await withTimeoutOrNil(requestLimit, { try await source.posts(sort, time, after, limit) }) else { throw URLError(.timedOut) }
        return page
    }

    /// `maxAgeMillis`: a community's saved page older than that isn't used (Home's have their own times).
    private func cachedFirstPage(maxAgeMillis: Int? = nil) async -> Listing<Post>? {
        // The last Home / For You page, minus posts opened since, while the
        // fresh one loads.
        if redditHome { return (try? await engines?.homeCachedFirstPage()) ?? nil }
        if forYou { return ((try? await engines?.forYouCachedFirstPage()) ?? nil).map(dropRead) }
        return await source.cached(sort, time, maxAgeMillis).map(dropRead)
    }

    /// `lastTry` false: Reddit's saved copy instead of an answer throws, so `rebuild` tries again (#393).
    private func build(lastTry: Bool = true, requestLimit: Int? = nil) async throws -> FeedState {
        generation += 1
        // Paint the last cached page straight away on a cold open, before the
        // network answers: parsing a page costs milliseconds, the request costs
        // hundreds. Only once per feed — a refresh or sort change already has
        // intent behind it and shouldn't flash an older page.
        var cached: Listing<Post>?
        // In deck mode the saved page is only a fallback for a failed load, so
        // it's read only then (it used to delay every load by a disk read).
        if !cacheConsulted && !deckMode {
            cacheConsulted = true
            // Not a page saved days ago (#512): it looked like the feed, and scrolling it kept
            // the new posts behind "New posts". The loading view shows instead.
            cached = await cachedFirstPage(maxAgeMillis: paintSavedPageFor)
            try Task.checkCancellation()
            paintedCache = cached
            if let cached {
                showingCache = true
                scrolledOverCache = false
                ui = .data(FeedState(posts: cached.items, sort: sort, time: time, after: cached.after, readAtLoad: app.history.ids))
            }
        }
        // A try after the saved page was painted: it's still the one on screen.
        if cached == nil && showingCache { cached = paintedCache }
        // Retry once: a cold-start request can fail while the token is being
        // refreshed for the first time. Not when Reddit said to slow down (429):
        // For You's retry is six or more requests at once, straight back into it.
        let listing: Listing<Post>
        let looked: Int
        do {
            do {
                (listing, looked) = try await fetch(requestLimit: requestLimit)
            } catch {
                try Task.checkCancellation()
                if let e = error as? RedditApiException, e.statusCode == 429 { throw e }
                (listing, looked) = try await fetch(requestLimit: requestLimit)
            }
        } catch {
            try Task.checkCancellation()
            // Keep the cached page rather than replacing it with an error: it's
            // still the most useful thing to show, and pull-to-refresh retries.
            // Painted on a fresh start, it stays up while the load tries again (#393).
            if !lastTry && showingCache && (error as? RedditApiException)?.statusCode != 429 { throw error }
            // With nothing on screen, a page saved too long ago to paint (#512) is still
            // better than an error on the last try.
            if cached == nil && (deckMode || (lastTry && current == nil)) { cached = await cachedFirstPage() }
            guard let cached else { throw error }
            if redditHome, let at = (try? await engines?.homeCachedFirstPageTime()) ?? nil { engines?.homeStatus = .saved(at: at) }
            showingCache = false
            onSavedCopy = true
            if !isFrontpage { watchNetwork(true) }
            // Count the attempt as a load: otherwise every return to the feed
            // (refreshIfExpired) retried at once, swapping in the loading deck
            // and losing the scroll position each time while offline.
            lastLoaded = nowMillis()
            return FeedState(posts: cached.items, sort: sort, time: time, after: cached.after, readAtLoad: app.history.ids)
        }
        try Task.checkCancellation()
        // Reddit couldn't be reached and the client handed back its saved copy: with
        // the network still waking up (a morning open, #393) that looked like a fresh
        // load and nothing tried again. The saved posts stay up while it does.
        if listing.fromCache && !lastTry { throw URLError(.notConnectedToInternet) }
        // The last try, still the saved copy: loaded again once the network is back (#428).
        onSavedCopy = listing.fromCache
        if !isFrontpage { watchNetwork(listing.fromCache) }
        showingCache = false
        lastLoaded = nowMillis()
        // The cached page was being scrolled: the fresh one waits behind "New posts"
        // (it replaced the list under the finger, or threw it back to the top). With that
        // button off in Settings there's nothing to wait behind: the fresh page shows.
        if let cached, scrolledOverCache, app.settings.value.newPostsPill {
            let shown = Set(cached.items.map(\.id))
            var state = FeedState(posts: cached.items, sort: sort, time: time, after: cached.after, readAtLoad: current?.readAtLoad ?? app.history.ids)
            if listing.items.contains(where: { !shown.contains($0.id) }) {
                pending = listing.items
                pendingAfter = listing.after
                state.hasPending = true
            }
            return state
        }
        return FeedState(posts: listing.items, sort: sort, time: time, after: listing.after, readAtLoad: app.history.ids, lookedAt: looked)
    }

    /// The list was scrolled by hand (from the list view).
    func userScrolled() {
        if showingCache { scrolledOverCache = true }
    }

    /// (Re)builds the feed. A newer build cancels an older one still in flight (e.g. a
    /// quick second sort change), so a slow stale page can't land on top of the newer list.
    @discardableResult private func rebuild(showLoading: Bool, retry: Bool = false) -> Task<Void, Never> {
        buildJob?.cancel()
        // Neither Home nor Blend any more (switched to Best, For You…): close the
        // hidden browser now, not only when the feed itself goes away.
        if isFrontpage, !redditHome, !blendOn { engines?.disposeHome() }
        let hadData = current != nil
        if showLoading {
            if !ui.isLoading { ui = .loading }
            // The saved page that was painted is gone with the list (a sort or feed change, Retry):
            // kept, a failed load showed the old sort's posts under the new one.
            showingCache = false
            paintedCache = nil
            scrolledOverCache = false
        }
        isBuilding = true
        buildToken += 1
        let token = buildToken
        let job = Task { [self] in
            defer { if token == buildToken { isBuilding = false } }
            // Starting or coming back to the app (`retry`), the network may still be waking up (#393):
            // after a night away the first try failed and the old posts stayed until a pull.
            var waits = retry ? [3, 10] : []
            var lastError: Error?
            while true {
                do {
                    let lastTry = waits.isEmpty
                    // A try with more to come gets a time limit (#428): a request that hangs rather
                    // than fails held the next try back for up to a minute. The last one takes its time.
                    // A plain feed's last try (a pull to refresh is one) gets a longer limit per request,
                    // with one more ask for a request that stalls (#492): a stalled one could hang for
                    // a minute, more than once in a load.
                    let limit: Int? = redditHome || (lastTry && deckMode) ? nil : lastTry ? lastTryRequestLimit : deckMode ? 15_000 : 8_000
                    // A plain feed's limit is per request (#492): with Hide read posts a load can take
                    // several pages to find unread posts, about 10s in all, and timing the whole load
                    // threw it away and started over, twice (40s). For You / Home rank many requests
                    // at once: the whole load is timed.
                    if let limit, deckMode {
                        guard let state = try await withTimeoutOrNil(limit, { try await self.build(lastTry: lastTry) }) else { throw URLError(.timedOut) }
                        ui = .data(state)
                    } else {
                        ui = .data(try await build(lastTry: lastTry, requestLimit: limit))
                    }
                    return
                } catch {
                    if Task.isCancelled { return }
                    // The list stays, and its next page was dropped when this load began: clear
                    // its spinner, or it stayed for good and nothing paged again.
                    if var cur = current, cur.loadingMore, moreGeneration != generation {
                        cur.loadingMore = false
                        ui = .data(cur)
                    }
                    if !waits.isEmpty {
                        try? await Task.sleep(for: .seconds(waits.removeFirst()))
                        if Task.isCancelled { return }
                        continue
                    }
                    lastError = error
                    break
                }
            }
            if let error = lastError {
                // A failed pull-to-refresh keeps the posts on screen and says why.
                if !showLoading && hadData && current != nil {
                    app.navigator.showSnackbar(friendlyError(error))
                } else {
                    ui = .error(error)
                }
            }
        }
        buildJob = job
        return job
    }

    func changeSort(_ sort: PostSort, time: TopTime? = nil) {
        self.sort = sort
        if let time { self.time = time }
        // Persist the frontpage sort + turn off the For You / Home feeds.
        if isFrontpage {
            let s = app.settings
            s.setDefaultSort(sort)
            s.setForYouFeed(false)
            s.setBlendHome(false)
            s.setRedditHomeFeed(false)
        }
        rebuild(showLoading: true)
    }

    /// Switches the frontpage to the "For You" feed (persisted).
    func selectForYou() {
        app.settings.setForYouFeed(true)
        app.settings.setBlendHome(false)
        rebuild(showLoading: true)
    }

    /// Switches the frontpage to Blend (Beta): For You ranking over your Reddit Home too (persisted).
    func selectBlend() {
        app.settings.setForYouFeed(true)
        app.settings.setBlendHome(true)
        rebuild(showLoading: true)
    }

    /// Switches the frontpage to the experimental Reddit Home (persisted).
    func selectRedditHome() {
        app.settings.setBlendHome(false)
        app.settings.setRedditHomeFeed(true)
        rebuild(showLoading: true)
    }

    /// Pull-to-refresh: reloads with the current list kept on screen. Returns when done.
    func refresh() async {
        started = true
        await rebuild(showLoading: deckMode || (current == nil && !ui.isError)).value
    }

    /// Retry from the error view.
    func retry() {
        rebuild(showLoading: true)
    }

    /// A subreddit or custom feed opened again (#150): its posts are kept in memory
    /// (FeedModule), so it showed the list from last time until a pull. Older than
    /// `maxAgeMillis`, it loads anew; the old list stays up meanwhile.
    func reloadIfOld(maxAgeMillis: Int = 5 * 60_000) {
        // (A page staged behind "New posts" that long ago is old too: it goes with the list.)
        if isBuilding || current == nil { return }
        if nowMillis() - lastLoaded < maxAgeMillis { return }
        rebuild(showLoading: false)
    }

    /// "Refresh feed on open" (#312) for a favorite shown on Home (#311): back in the app
    /// after a minute or more, it loads anew as Home would. True when it did.
    @discardableResult func reloadIfBack() -> Bool {
        if isBuilding || current == nil || !AppAway.backAfter(lastLoaded) { return false }
        rebuild(showLoading: false, retry: true)
        return true
    }

    /// When returning to a stale feed, quietly fetch the first page. If it has posts
    /// we're not already showing, stage them behind a "New posts" pill instead of
    /// yanking the list out from under the user.
    func refreshIfStale(maxAgeMillis: Int = 5 * 60_000) {
        if isBuilding || current == nil { return }
        // Settings › "New posts" button off (#292): nothing is staged, pull to refresh instead.
        if !app.settings.value.newPostsPill { return }
        // (A page already staged is checked again once it's old, and replaced.)
        if nowMillis() - lastLoaded < maxAgeMillis { return }
        let gen = generation
        staleJob = Task { [self] in
            // A failure leaves the current feed in place.
            guard let (listing, _) = try? await fetch() else { return }
            lastLoaded = nowMillis()
            guard gen == generation, var latest = current else { return }
            let currentIds = Set(latest.posts.map(\.id))
            // For You re-ranks rising posts every time, so "anything new" was
            // almost always true; it needs 3 new posts in the new top 10.
            let hasNew = forYou
                ? listing.items.prefix(10).filter { !currentIds.contains($0.id) }.count >= 3
                : listing.items.contains { !currentIds.contains($0.id) }
            if hasNew {
                pending = listing.items
                pendingAfter = listing.after
                latest.hasPending = true
                ui = .data(latest)
            }
        }
    }

    /// Swaps the staged "New posts" page in (called when the pill is tapped).
    func applyPending() {
        guard var cur = current, let p = pending else { return }
        generation += 1
        // (A page that was loading for the old list is dropped, so clear its spinner.)
        cur.posts = p
        cur.after = pendingAfter
        cur.hasPending = false
        cur.loadingMore = false
        cur.readAtLoad = app.history.ids
        cur.lookedAt = 0
        cur.lookUntil = lookStep
        cur.lookedStep = lookStep
        ui = .data(cur)
        pending = nil
        pendingAfter = nil
    }

    /// The Hide read posts floating button (#99): takes the posts already in history off
    /// the list on screen, here only (Reddit isn't told). Returns the list as it was, for
    /// Undo; nil when none of them was read.
    func hideRead() -> [Post]? {
        guard var cur = current else { return nil }
        let read = app.history.ids
        let before = cur.posts
        cur.posts = before.filter { !read.contains($0.id) }
        if cur.posts.count == before.count { return nil }
        ui = .data(cur)
        return before
    }

    /// Undo of `hideRead`: the list as it was, plus any posts loaded since.
    func unhideRead(_ before: [Post]) {
        guard var cur = current else { return }
        let had = Set(before.map(\.id))
        cur.posts = before + cur.posts.filter { !had.contains($0.id) }
        ui = .data(cur)
    }

    /// "Look further back" (#492): twice as many more posts as the last time to look through
    /// for some to show, up to `lookStepMax` a tap: 1,000, 2,000, 4,000.
    func lookFurther() {
        guard var cur = current else { return }
        cur.lookedStep = min(cur.lookedStep * 2, lookStepMax)
        cur.lookUntil = cur.lookedAt + cur.lookedStep
        ui = .data(cur)
    }

    /// `catchUp`: the list shows few of its posts, see `fetch`'s big.
    func loadMore(catchUp: Bool = false) {
        guard var cur = current, cur.hasMore, !cur.loadingMore else { return }
        // Paging off a cached page would be overwritten by the fresh one.
        if showingCache { return }
        let gen = generation
        moreGeneration = gen
        let after = cur.after
        cur.loadingMore = true
        cur.moreFailed = false
        ui = .data(cur)
        moreJob = Task { [self] in
            // A restored page (no cursor): fetch a first page and continue
            // from it, skipping posts already shown.
            let restored = after == restoredPage
            do {
                let (listing, looked) = try await fetch(after: restored ? nil : after, big: catchUp)
                guard gen == generation else { return } // the list was replaced meanwhile
                // Append to the latest state, which may carry a staged "New posts" page.
                let latest = current ?? cur
                let shown = restored ? Set(latest.posts.map(\.id)) : []
                var next = latest.plusPage(restored ? listing.items.filter { !shown.contains($0.id) } : listing.items, after: listing.after, read: app.history.ids)
                next.lookedAt += looked
                ui = .data(next)
            } catch {
                guard gen == generation else { return }
                var latest = current ?? cur
                latest.loadingMore = false
                latest.moreFailed = true
                ui = .data(latest)
            }
        }
    }
}

/// When Ilay was last sent to the background, for "Refresh feed on open" (#312): coming
/// back after a minute or more loads a new frontpage. Returning from a post isn't coming
/// back, and neither is a quick look at another app.
@MainActor enum AppAway {
    private static let away = 60_000
    private static var since = 0
    private static var back = 0
    private static var observers: [NSObjectProtocol] = []

    /// Starts watching (before the app first leaves).
    static func watch() {
        guard observers.isEmpty else { return }
        let center = NotificationCenter.default
        observers.append(center.addObserver(forName: UIApplication.didEnterBackgroundNotification, object: nil, queue: .main) { _ in
            MainActor.assumeIsolated { since = nowMillis() }
        })
        observers.append(center.addObserver(forName: UIApplication.willEnterForegroundNotification, object: nil, queue: .main) { _ in
            MainActor.assumeIsolated { back = nowMillis() }
        })
    }

    /// Back in the app, with the setting on, after leaving it since `loadedAt` for a minute or more.
    static func backAfter(_ loadedAt: Int) -> Bool {
        app.settings.value.refreshFeedOnOpen && since > loadedAt && back - since >= away
    }
}
