import SwiftUI

/// The Posts tab: the frontpage feed under its top bar. Full: a search field across the
/// top with new post and your avatar, the title scrolling with the feed. Expandable: a
/// native large title, with search and one button holding the rest.
struct FrontpageTab: View {
    @State private var fab = FabScroll()
    @State private var chips = FeedChipsState()
    /// The favorite shown in place of the feed (#311); nil: the feed itself.
    @State private var favKey: String?
    /// Whether `favKey` was picked here; until then, it's Settings › Open Ilay with (#559).
    @State private var picked = false
    /// Home's namespace: the Search screen grows out of this tab's search button (#271).
    @Environment(\.searchZoom) private var homeZoom
    /// Outside Home (previews): one of its own, matching nothing.
    @Namespace private var ownZoom

    var body: some View {
        let zoom = homeZoom ?? ownZoom
        let settings = app.settings.value
        // Settings → "Home tab shows r/all": plain r/all here, and Explore's All button opens the frontpage.
        let postsAll = settings.postsTabAll
        let engines = app.feed.engines
        let hasEngines = !postsAll && engines != nil
        let forYou = hasEngines && settings.forYouFeed
        let homeOn = hasEngines && settings.redditHomeAllowed && settings.redditHomeFeed
        let blend = forYou && settings.blendHome && settings.redditHomeAllowed
        let expandable = settings.topBarMode == .expandable
        let mainTitle = postsAll ? "r/all" : homeOn ? "Home" : blend ? "Blend" : forYou ? "For You" : "Frontpage"
        // Settings › Feed › Favorites on Home (#311): your favorite custom feeds and communities
        // in a menu on the title, with a ▾ (#333; was a second row of chips). One shows here in
        // place of the feed, which keeps its place.
        let signedIn = app.session.session?.anonymous == false
        let opensWith = HomeOpensWith.atLaunch(app.session.username)
        let nextOpensWith = HomeOpensWith.get(app.session.username)
        let favorites = settings.favoritesOnHome && signedIn
            ? HomeFavorites.current { $0 == opensWith?.key || $0 == nextOpensWith?.key }
            : HomeFavorites(feeds: [], communities: [])
        let fav = shownFavorite(picked ? favKey : opensWith?.key, favorites, opensWith: opensWith)
        // No longer a favorite: Ilay opens with the Home tab feed again.
        let gone = opensWith != nil && shownFavorite(opensWith?.key, favorites, opensWith: opensWith) == nil
        let feedKey = fav?.key ?? settings.postsTabKey
        let title = fav.map(favoriteLabel) ?? mainTitle
        // "On your phone": short, so it fits beside the title (#176).
        let subtitle = fav == nil && !homeOn && forYou ? (blend ? blendSubtitle(engines?.blendState) : "On your phone") : ""
        let nav = app.navigator
        // The title's ▾ (#333): Home or one of the favorites, the one shown checked.
        // The one Ilay opened with is in it before the lists are: the only way to the feed from there.
        let choices = favorites.all.isEmpty ? [fav].compactMap(\.self) : favorites.all
        let picker: FavoritesPicker? = choices.isEmpty ? nil : FavoritesPicker(
            mainTitle: mainTitle, favorites: choices, selected: fav?.key, pick: {
                favKey = $0
                picked = true
            }
        )

        // The title (Full mode), Reddit ending API keys and the Digest's one-time offer, above the chips.
        let offer = fav == nil && !postsAll && DigestOffer.shared.shown
        let apiKeyNotice = fav == nil && ApiKeyNotice.shared.shown
        // A suspended account's card (#500): on the feed itself, not over a favorite.
        let suspension = fav == nil ? SuspendedNotice.shared.current : nil
        let header: (() -> FrontpageHeader)? = expandable && !offer && !apiKeyNotice && suspension == nil ? nil : {
            FrontpageHeader(title: expandable ? nil : title, subtitle: subtitle, apiKeyNotice: apiKeyNotice, suspension: suspension, offer: offer, picker: picker)
        }
        // The Digest's chip (Settings › Digest › Show Digest in › Posts chip): the digest in place of the feed.
        let digestChip = hasEngines && settings.digestEnabled && settings.digestPlace == 0 && app.session.session?.anonymous == false
        let digestShown = digestChip && fav == nil && app.digest.onPosts
        Group {
            if digestShown {
                DigestList {
                    VStack(spacing: 0) {
                        if let header { header() }
                        FeedChips(controller: app.feed.controller(""), state: chips)
                    }
                }
            } else {
                PostListView(feedKey: feedKey, postsTab: true, fabScroll: fab, optionalHeader: header)
            }
        }
            .navigationTitle(expandable ? title : "")
            // Expandable: the large title gets the system's ▾ and opens the same menu.
            // Only with favorites: an empty title menu could still show the ▾.
            .modifier(TitleMenu(picker: expandable ? picker : nil))
            .navigationSubtitle(expandable ? subtitle : "")
            // A favorite's is small: a large title has no ▾ until you scroll, and Ilay can open on it (#559).
            .navigationBarTitleDisplayMode(expandable && fav == nil ? .large : .inline)
            // What the Search screen grows out of (#271): its button in the bar.
            .barZoomSource(searchZoomSource, in: zoom, label: expandable ? "Search" : "Search Reddit")
            .toolbar {
                ToolbarItem(placement: .topBarLeading) { SideBarButton() }
                if expandable {
                    // Search on its own item, so it can be what the Search screen grows out of (#271).
                    ToolbarItem(placement: .topBarTrailing) {
                        Button("Search", systemImage: "magnifyingglass") { nav.push(.search(), zoom: true) }
                    }
                    ToolbarItem(placement: .topBarTrailing) {
                        Menu("Toolbar", systemImage: "ellipsis") { ToolbarPanel(compact: false, feedKey: feedKey, browseMedia: !digestShown) }
                            // Layout and autoplay apply at once and leave the menu open,
                            // so the change is visible behind it.
                            .menuActionDismissBehavior(.disabled)
                    }
                } else {
                    ToolbarItem(placement: .principal) {
                        if settings.showApiUsage {
                            ApiUsagePill()
                        } else {
                            Button { nav.push(.search(), zoom: true) } label: {
                                if settings.fullBarNewPost {
                                    Label("Search Reddit", systemImage: "magnifyingglass")
                                        .labelStyle(.titleAndIcon)
                                        .foregroundStyle(.secondary)
                                        .frame(width: 190, alignment: .leading)
                                } else {
                                    // Without New post, Gmail's (#146): just the words, in the middle.
                                    Text("Search Reddit")
                                        .foregroundStyle(.secondary)
                                        .frame(width: 220, alignment: .center)
                                }
                            }
                        }
                    }
                    ToolbarItemGroup(placement: .topBarTrailing) {
                        if settings.fullBarNewPost {
                            // In a favorite community, a new post goes there (as the floating button's).
                            Button("New post", systemImage: "square.and.pencil") { nav.push(.submit(subreddit: fav.flatMap { $0.multi ? nil : $0.name })) }
                        }
                        // The menu, without what's already in this bar (#78).
                        Menu { ToolbarPanel(compact: true, feedKey: feedKey, browseMedia: !digestShown) } label: { ProfileAvatar() }
                            .menuActionDismissBehavior(.disabled)
                    }
                }
            }
            // Whether the account signs in with an API key: again after a switch, or its move to the website sign-in.
            .task(id: "\(app.session.session?.identity ?? "")|\(app.session.accountsVersion)") { await ApiKeyNotice.shared.refresh() }
            // A suspended account's card (#500), checked once per account per launch.
            .task(id: app.session.session?.identity ?? "") { await SuspendedNotice.shared.check() }
            // The Digest offer needs to know about favourites (Explore's list, usually loaded already).
            .task { if !DigestOffer.shared.done && !settings.digestEnabled { SubscriptionsViewModel.shared.loadIfNeeded() } }
            // Favorites on Home (#311): the lists Explore and the side bar load anyway, and the
            // account's own after a switch.
            .task(id: "\(settings.favoritesOnHome) \(app.feed.version)") {
                if settings.favoritesOnHome && signedIn {
                    SubscriptionsViewModel.shared.loadIfNeeded()
                    app.feed.loadMultireddits()
                }
            }
            .onChange(of: app.feed.version) {
                favKey = nil
                picked = false
            }
            // Not at once: right after an account switch the lists are still the other account's.
            .task(id: "\(app.session.username) \(gone)") {
                guard gone else { return }
                try? await Task.sleep(for: .seconds(5))
                if !Task.isCancelled, HomeOpensWith.get(app.session.username) == opensWith { HomeOpensWith.set(app.session.username, nil) }
            }
            .overlay(alignment: .bottomTrailing) {
                // The Full bar's own New post button already does it: not two of them.
                // While the Digest shows in the feed's place there's no list for the others to act on.
                let own = settings.homeFab == .newPost || settings.homeFab == .search
                if !(!expandable && settings.fullBarNewPost && settings.homeFab == .newPost) && (own || !digestShown) {
                    FeedFab(
                        kind: settings.homeFab, feedKey: feedKey, expanded: fab.expanded,
                        // In a favorite community, a new post goes there.
                        onNewPost: { nav.push(.submit(subreddit: fav.flatMap { $0.multi ? nil : $0.name })) },
                        onSearch: { nav.push(.search()) }
                    )
                }
            }
    }
}

/// What scrolls above the chips: Full mode's title, Reddit ending API keys, and the Digest's offer.
private struct FrontpageHeader: View {
    let title: String?
    let subtitle: String
    let apiKeyNotice: Bool
    let suspension: Suspension?
    let offer: Bool
    let picker: FavoritesPicker?

    var body: some View {
        VStack(spacing: 0) {
            if let title { FrontpageTitle(title: title, subtitle: subtitle, picker: picker) }
            if apiKeyNotice { ApiKeyNoticeCard() }
            if let suspension { SuspendedNoticeCard(suspension: suspension) }
            if offer { DigestOfferCard() }
        }
    }
}

/// Full mode's title: it scrolls with the feed. With favorites, it's a menu with a ▾,
/// as Profile's name is for the accounts (#144, #333).
private struct FrontpageTitle: View {
    let title: String
    let subtitle: String
    let picker: FavoritesPicker?

    var body: some View {
        HStack(alignment: .firstTextBaseline, spacing: 8) {
            if let picker {
                Menu { picker.items } label: {
                    HStack(spacing: 4) {
                        Text(title).font(.title2.bold()).lineLimit(1)
                        Image(systemName: "chevron.down").font(.caption.bold()).foregroundStyle(.secondary)
                    }
                }
                .buttonStyle(.plain)
                .accessibilityHint("Choose what Home shows")
            } else {
                Text(title).font(.title2.bold())
            }
            if !subtitle.isEmpty {
                Text(subtitle).font(.caption).foregroundStyle(.secondary).lineLimit(1)
            }
            Spacer(minLength: 0)
        }
        .padding(.horizontal, 16)
        .padding(.top, 4)
    }
}

/// Your avatar in the top bar: one request, the first time something shows it.
private struct ProfileAvatar: View {
    var body: some View {
        let session = app.session.session
        LetterAvatar(name: session?.username ?? "", size: 32, imageUrl: app.feed.me?.iconUrl)
            .accessibilityLabel("Your profile")
            .task(id: session?.username) { app.feed.loadMe() }
    }
}

/// Live Reddit API rate-limit usage in place of the search bar (power-user setting).
/// Reddit allows ~100 requests/minute per OAuth client.
private struct ApiUsagePill: View {
    var body: some View {
        let label = if let r = app.rateLimit { "API \(r.used)/\(r.total) · resets \(r.secondsLeft())s" } else { "API usage · no calls yet" }
        Label(label, systemImage: "gauge.with.dots.needle.33percent")
            .font(.footnote)
            .foregroundStyle(.secondary)
            .lineLimit(1)
    }
}

/// The toolbar's menu (Kotlin's floating panel): search with your profile, New post and
/// Settings, the feed layout, and the autoplay switch. `compact`: without what the Full
/// bar already has.
private struct ToolbarPanel: View {
    let compact: Bool
    /// The feed on screen (Home's own, or a favorite): what Browse media opens.
    let feedKey: String
    /// Not while the Digest's list shows in the feed's place: there's no feed to browse.
    let browseMedia: Bool

    var body: some View {
        let nav = app.navigator
        let settings = app.settings.value
        let username = app.session.session.flatMap { $0.anonymous ? nil : $0.username }
        Section {
            if !compact { Button("Search Reddit", systemImage: "magnifyingglass") { nav.push(.search()) } }
            // The Profile tab, at its top: your posts, comments and saved live there, so this
            // takes you there rather than opening a second copy of it over Posts.
            if username != nil {
                Button("Your profile", systemImage: "person.crop.circle") {
                    nav.paths[3].removeAll()
                    // Your profile itself, not the Inbox shown in its place (Settings › Inbox in Profile).
                    nav.tabReselect[3] += 1
                    nav.selectedTab = 3
                }
                .menuActionDismissBehavior(.enabled)
            }
            if !compact { Button("New post", systemImage: "square.and.pencil") { nav.push(.submit()) } }
            Button("Settings", systemImage: "gearshape") { nav.push(.settings) }
            // Unlike the layout and autoplay below, this closes the menu: it opens a viewer.
            if browseMedia {
                Button("Browse media", systemImage: "play.rectangle.on.rectangle") { app.feed.controller(feedKey).browseMedia?() }
                    .menuActionDismissBehavior(.enabled)
            }
        }
        Picker("Layout", selection: Binding(get: { settings.postDisplay }, set: { app.settings.setPostDisplay($0) })) {
            ForEach(PostDisplay.allCases, id: \.self) { Label($0.label, systemImage: $0.icon).tag($0) }
        }
        .pickerStyle(.inline)
        Toggle("Autoplay media", systemImage: "play.circle", isOn: Binding(get: { settings.autoplayMedia }, set: { app.settings.setAutoplayMedia($0) }))
        QuickSwitches()
    }
}

/// Quick switches for two settings people flip often, in Home's menu (#370) and a
/// community's or custom feed's (#380). Dark mode goes by what's showing: with System,
/// it switches to the other one.
struct QuickSwitches: View {
    @Environment(\.colorScheme) private var scheme

    var body: some View {
        let settings = app.settings.value
        let dark = settings.themeMode == .dark || (settings.themeMode == .system && scheme == .dark)
        Toggle("Dark mode", systemImage: "moon", isOn: Binding(get: { dark }, set: { app.settings.setThemeMode($0 ? .dark : .light) }))
        Toggle("Hide read posts", systemImage: "eye.slash", isOn: Binding(get: { settings.hideReadPosts }, set: { app.settings.setHideReadPosts($0) }))
    }
}

/// Blend's header subtitle: what its Reddit Home source is contributing right now.
private func blendSubtitle(_ state: BlendState?) -> String {
    switch state {
    case let .included(count):
        count == 0 ? "Beta · no Reddit Home picks yet" : "Beta · \(count) Reddit Home pick\(count == 1 ? "" : "s")"
    case .loading: "Beta · Reddit Home loading…"
    case let .unavailable(signedOut):
        signedOut ? "Beta · Reddit Home signed out: showing For You" : "Beta · Reddit Home unavailable: showing For You"
    case nil: "Your Reddit Home + For You · Beta"
    }
}

/// The frontpage as a pushed page: Explore's All button opens it when the Posts tab
/// shows r/all (Settings). Plain, like r/all itself: no For You / Blend / Home.
struct FrontpageScreen: View {
    @State private var fab = FabScroll()

    var body: some View {
        let nav = app.navigator
        PostListView(feedKey: "", fabScroll: fab)
            .navigationTitle("Frontpage")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button("Search", systemImage: "magnifyingglass") { nav.push(.search()) }
                }
            }
            .overlay(alignment: .bottomTrailing) {
                FeedFab(
                    kind: app.settings.value.homeFab, feedKey: "", expanded: fab.expanded,
                    onNewPost: { nav.push(.submit()) }, onSearch: { nav.push(.search()) }
                )
            }
    }
}

/// One of Home's favorites (#311): a custom feed or a community, and its feed key.
struct HomeFavorite: Equatable {
    let key: String
    let name: String
    let multi: Bool
}

/// Your favorite custom feeds, then your favorite communities (not profiles), for Home's row (#311).
/// `feedToo`: a custom feed (its key) that's there without a star, which only Reddit's site can give it (#559).
func homeFavorites(multis: [Multireddit], subs: [Subreddit], feedToo: (String) -> Bool = { _ in false }, owner: (Multireddit) -> String) -> [HomeFavorite] {
    multis.map { ($0.isFavorited, HomeFavorite(key: "m::\(owner($0))::\($0.name)", name: $0.displayName, multi: true)) }
        .filter { $0.0 || feedToo($0.1.key) }.map(\.1)
        + subs.filter { $0.userHasFavorited && !$0.name.hasPrefix("u_") }.map { HomeFavorite(key: $0.name, name: $0.name, multi: false) }
}

/// Your favorites once Reddit has answered: each kind nil until its list is in.
struct HomeFavorites {
    let feeds: [HomeFavorite]?
    let communities: [HomeFavorite]?
    var all: [HomeFavorite] { (feeds ?? []) + (communities ?? []) }

    /// From the lists Explore and the side bar already load (no requests of their own).
    @MainActor static func current(feedToo: (String) -> Bool) -> HomeFavorites {
        HomeFavorites(
            feeds: app.feed.multireddits.value.map { homeFavorites(multis: $0, subs: [], feedToo: feedToo) { $0.owner() } },
            communities: SubscriptionsViewModel.shared.subs.value.map { homeFavorites(multis: [], subs: $0) { $0.owner() } }
        )
    }
}

/// The favorite `key` stands for. The one Ilay opens with (`opensWith`, #559) is there before
/// the lists are; once they are and it isn't in them (no longer a favorite, or deleted), nil.
func shownFavorite(_ key: String?, _ favorites: HomeFavorites, opensWith: HomeFavorite?) -> HomeFavorite? {
    guard let key else { return nil }
    if let f = favorites.all.first(where: { $0.key == key }) { return f }
    guard let opensWith, opensWith.key == key else { return nil }
    return (opensWith.multi ? favorites.feeds : favorites.communities) == nil ? opensWith : nil
}

/// Settings › Open Ilay with (#559): the favorite Home starts on, each account's own; none is the Home tab feed.
@MainActor enum HomeOpensWith {
    /// Prefs aren't observed: this is what redraws the setting's row after a change.
    @Observable final class Changes { var count = 0 }
    private static let changes = Changes()
    private static var launched: [String: HomeFavorite?] = [:]

    private static func prefKey(_ username: String) -> String { userScopedKey(app.prefs, username, "home_opens_with") }

    /// Nil too while Favorites on Home is off.
    static func get(_ username: String) -> HomeFavorite? {
        _ = changes.count
        guard !username.isEmpty, app.settings.value.favoritesOnHome,
              let saved = app.prefs.getStringList(prefKey(username)), saved.count == 3 else { return nil }
        return HomeFavorite(key: saved[0], name: saved[1], multi: saved[2] == "1")
    }

    /// As it was when Ilay opened: changing the setting doesn't switch the feed Home is on.
    static func atLaunch(_ username: String) -> HomeFavorite? {
        guard !username.isEmpty else { return nil }
        if let f = launched[username] { return f }
        let f = get(username)
        launched[username] = .some(f)
        return f
    }

    static func set(_ username: String, _ f: HomeFavorite?) {
        changes.count += 1
        if let f { app.prefs.setStringList(prefKey(username), [f.key, f.name, f.multi ? "1" : "0"]) } else { app.prefs.remove(prefKey(username)) }
    }

    /// The feed Home starts on.
    static func startKey(_ username: String) -> String { atLaunch(username)?.key ?? app.settings.value.postsTabKey }
}

@MainActor func favoriteLabel(_ f: HomeFavorite) -> String { f.multi ? f.name : subredditName(f.name) }

/// The title's menu (#333, was a second row of chips): the feed itself, then each favorite,
/// the one shown checked. Custom feeds and communities get their own symbol.
@MainActor struct FavoritesPicker {
    let mainTitle: String
    let favorites: [HomeFavorite]
    let selected: String?
    let pick: (String?) -> Void

    @ViewBuilder var items: some View {
        Picker("Show on Home", selection: Binding(get: { selected ?? "" }, set: { pick($0.isEmpty ? nil : $0) })) {
            Label(mainTitle, systemImage: "house").tag("")
            ForEach(favorites, id: \.key) { f in
                Label(favoriteLabel(f), systemImage: f.multi ? "rectangle.stack" : "person.3").tag(f.key)
            }
        }
        .pickerStyle(.inline)
    }
}

/// The large title's menu (#333), added only when there's something to pick.
private struct TitleMenu: ViewModifier {
    let picker: FavoritesPicker?
    func body(content: Content) -> some View {
        if let picker { content.toolbarTitleMenu { picker.items } } else { content }
    }
}
