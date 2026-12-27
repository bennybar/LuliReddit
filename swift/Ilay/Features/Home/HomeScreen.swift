import SwiftUI
import UserNotifications

/// Prefs flag: have we shown the one-time notifications suggestion?
private let notifPromptedPref = "notifyInboxPrompted"

private struct NavItem {
    let systemImage: String
    let label: String
}

private let navItems = [
    NavItem(systemImage: "house", label: "Home"),
    NavItem(systemImage: "safari", label: "Explore"),
    NavItem(systemImage: "envelope", label: "Inbox"),
    NavItem(systemImage: "person.crop.circle", label: "Profile"),
    NavItem(systemImage: "newspaper", label: "Digest"), // 4: Settings › Show Digest in › Bottom tab
]

/// The tabs shown, in order (by their index in `navItems`, which never changes): the
/// Digest's after Explore when it's a tab, Inbox unless it's in Profile.
@MainActor func tabOrder() -> [Int] {
    tabOrder(app.settings.value, signedIn: app.session.session?.anonymous == false)
}

func tabOrder(_ s: Settings, signedIn: Bool) -> [Int] {
    var order = [0, 1]
    if s.digestEnabled && s.digestPlace == 1 && signedIn { order.append(4) }
    if !s.inboxInProfile { order.append(2) }
    order.append(3)
    return order
}

/// Each tab's root, one line per tab: a feature swaps its screen in here.
private struct TabRoot: View {
    let index: Int

    var body: some View {
        switch index {
        case 0: FrontpageTab()
        case 1: ExploreTab()
        case 2: InboxScreen()
        case 4: DigestScreen(tab: true)
        default: ProfileTab()
        }
    }
}

/// The home shell: Posts / Explore / Inbox / Profile tabs, each with its own
/// `NavigationStack`, and the side bar. SwiftUI keeps every opened tab alive (state,
/// scroll position, running tasks) like Flutter's IndexedStack.
struct HomeScreen: View {
    /// How far the side bar is out, 0...1. Above 0 it's in the view tree.
    @State private var drawer: CGFloat = 0
    @State private var lastExploreTap = Date.distantPast
    @State private var startupChecksDone = false
    /// Your profile picture, round and tab-icon sized (#219).
    @State private var profileIcon: UIImage?
    /// Shared by the Posts tab's search button and the Search screen it grows into (#271).
    @Namespace private var searchZoom

    private let drawerWidth: CGFloat = 300

    var body: some View {
        @Bindable var nav = app.navigator
        // Settings › Navigation: the bottom bar, the side bar, or both.
        let bottomBar = app.settings.value.navStyle != 1
        let sideBar = app.settings.value.navStyle != 0
        // No drawer over a pushed screen: the edge swipe is that stack's Back there.
        let atRoot = nav.paths[nav.selectedTab].isEmpty

        ZStack(alignment: .leading) {
            TabView(selection: Binding(get: { nav.selectedTab }, set: selectTab)) {
                // Inbox in Profile: no Inbox tab, and Profile carries its badge.
                let inboxInProfile = app.settings.value.inboxInProfile
                ForEach(tabOrder(), id: \.self) { i in
                    Tab(value: i) {
                        NavigationStack(path: $nav.paths[i]) {
                            TabRoot(index: i)
                                .navigationDestination(for: Route.self) { RouteView(route: $0) }
                        }
                        .modifier(HidesTabBar(hidden: !bottomBar))
                    } label: {
                        // Your picture as the Profile tab's icon, signed in (#219).
                        if i == 3, let profileIcon {
                            Label { Text(navItems[i].label) } icon: { Image(uiImage: profileIcon) }
                        } else {
                            Label(navItems[i].label, systemImage: navItems[i].systemImage)
                        }
                    }
                    .badge(i == (inboxInProfile ? 3 : 2) ? unread : i == 4 ? digestUnread() : 0)
                }
            }
            // Inbox in Profile turned on while on Inbox: to Profile, where it now lives;
            // the Digest's tab gone while on it: to Posts.
            .onChange(of: tabOrder(), initial: true) { _, order in
                if !order.contains(nav.selectedTab) { nav.selectedTab = nav.selectedTab == 2 ? 3 : 0 }
            }
            .tabBarMinimizeBehavior(.onScrollDown)
            .task(id: app.session.username) { app.feed.loadMe() }
            .task(id: app.feed.me?.iconUrl) {
                guard let url = app.feed.me?.iconUrl.flatMap(URL.init(string:)),
                      let image = await ImageLoader.shared.image(url: url, maxPixelSize: 96) else {
                    profileIcon = nil
                    return
                }
                let size = CGSize(width: 26, height: 26)
                // Its own colours (a tab icon is tinted otherwise), cut round.
                profileIcon = UIGraphicsImageRenderer(size: size).image { _ in
                    UIBezierPath(ovalIn: CGRect(origin: .zero, size: size)).addClip()
                    image.draw(in: CGRect(origin: .zero, size: size))
                }.withRenderingMode(.alwaysOriginal)
            }
            .environment(\.sideBar, sideBar ? { openDrawer() } : nil)
            .environment(\.searchZoom, searchZoom)
            .gesture(EdgePan(enabled: sideBar && atRoot && drawer == 0, width: drawerWidth) { progress in
                drawer = progress
            } onEnd: { progress, velocity in
                settleDrawer(open: velocity > 300 || (velocity > -300 && progress > 0.5))
            })

            if drawer > 0 {
                Color.black.opacity(0.4 * drawer)
                    .ignoresSafeArea()
                    .onTapGesture { settleDrawer(open: false) }
                    .accessibilityLabel("Close menu")
                    .accessibilityAddTraits(.isButton)
                SideBar(selected: nav.selectedTab, unread: unread, onTab: selectTab) { pick in
                    settleDrawer(open: false)
                    pick()
                }
                .frame(width: drawerWidth)
                .offset(x: -drawerWidth * (1 - drawer))
                .simultaneousGesture(
                    DragGesture(minimumDistance: 20)
                        .onChanged { value in
                            // Sideways only: up and down belongs to its list.
                            guard abs(value.translation.width) > abs(value.translation.height), value.translation.width < 0 else { return }
                            drawer = 1 + value.translation.width / drawerWidth
                        }
                        .onEnded { value in
                            settleDrawer(open: drawer > 0.5 && value.predictedEndTranslation.width > -drawerWidth / 2)
                        }
                )
                .transition(.identity)
            }
        }
        // Snackbars float above the tab bar while the shell is showing.
        .onChange(of: bottomBar, initial: true) { nav.snackbar.bottomPadding = bottomBar ? 56 : 0 }
        .onDisappear { nav.snackbar.bottomPadding = 0 }
        // Each time the home shell is created (app start, after signing in again):
        // What's new, then the one-time notifications suggestion. @State, so
        // coming back to it doesn't re-run it. (The GitHub update check is
        // Android-only: its releases are APKs.)
        .task {
            if startupChecksDone { return }
            startupChecksDone = true
            await maybeShowWhatsNew()
            await maybeSuggestNotifications()
            await maybeAnnounceIlaySubreddit()
        }
    }

    /// The Inbox tab's badge.
    private var unread: Int { app.inbox.unreadCount }

    private func selectTab(_ i: Int) {
        let nav = app.navigator
        // Double-tapping Explore opens search, keyboard up.
        let now = Date()
        if i == 1 && now.timeIntervalSince(lastExploreTap) < 0.4 {
            lastExploreTap = .distantPast
            nav.selectedTab = 1
            nav.push(.search())
            return
        }
        if i == 1 { lastExploreTap = now }
        // Re-tapping the active tab: back to its root, the system's way; already
        // there, scrolls it to top (Posts also refreshes).
        if i == nav.selectedTab {
            if !nav.paths[i].isEmpty {
                nav.paths[i].removeAll()
            } else if i == 0 {
                nav.frontpageScrollSignal += 1
            } else {
                nav.tabReselect[i] += 1
            }
        } else {
            nav.selectedTab = i
        }
    }

    private func openDrawer() {
        settleDrawer(open: true)
    }

    private func settleDrawer(open: Bool) {
        withAnimation(.spring(duration: 0.3, bounce: 0)) { drawer = open ? 1 : 0 }
    }
}

/// Nothing at all when not hiding: an explicit `.automatic` out here would override the
/// `.hidden` of a pushed screen (a thread, a composer).
private struct HidesTabBar: ViewModifier {
    let hidden: Bool

    func body(content: Content) -> some View {
        if hidden { content.toolbar(.hidden, for: .tabBar) } else { content }
    }
}

/// The screen-edge swipe that brings out the side bar. A real edge recognizer, so
/// nothing sits over the content: taps and scrolling there are untouched.
private struct EdgePan: UIGestureRecognizerRepresentable {
    let enabled: Bool
    let width: CGFloat
    let onChange: (CGFloat) -> Void
    let onEnd: (_ progress: CGFloat, _ velocity: CGFloat) -> Void

    func makeUIGestureRecognizer(context: Context) -> UIScreenEdgePanGestureRecognizer {
        let recognizer = UIScreenEdgePanGestureRecognizer()
        recognizer.edges = .left
        return recognizer
    }

    func updateUIGestureRecognizer(_ recognizer: UIScreenEdgePanGestureRecognizer, context: Context) {
        // Not while it's tracking: this very gesture is what moves the drawer off 0.
        if recognizer.state == .possible { recognizer.isEnabled = enabled }
    }

    func handleUIGestureRecognizerAction(_ recognizer: UIScreenEdgePanGestureRecognizer, context: Context) {
        let x = recognizer.translation(in: recognizer.view).x
        let progress = min(max(x / width, 0), 1)
        switch recognizer.state {
        case .began, .changed: onChange(progress)
        case .ended, .cancelled: onEnd(progress, recognizer.velocity(in: recognizer.view).x)
        default: break
        }
    }
}

/// The side bar (Settings › Navigation): the four tabs, then your stuff, Settings and
/// subreddits, as Settings › Side bar entries orders them (#109). `onPick` closes it,
/// then runs the choice.
private struct SideBar: View {
    let selected: Int
    let unread: Int
    let onTab: (Int) -> Void
    let onPick: (@escaping () -> Void) -> Void

    var body: some View {
        let session = app.session.session
        let me = app.feed.me
        let anonymous = session?.anonymous != false
        let username = anonymous ? nil : session?.username
        // The Explore tab's list, so these cost no requests of their own.
        let loadedFavs = SubscriptionsViewModel.shared.subs.value?.filter(\.userHasFavorited)
        // Your favorites as last loaded until the list comes (#444), so they don't pop in each time.
        let favKey = username.map { userScopedKey(app.prefs, $0, "sidebar_favorites") }
        let favorites = loadedFavs ?? savedFavorites(favKey)
        let recent = app.recentSubreddits.state.map { $0.asSubreddit() }

        List {
            Section {
                if let username {
                    // Stands in for the Profile row (#64).
                    Button { onPick { onTab(3) } } label: {
                        // Your name and karma beside your picture, a size up (#167).
                        HStack(spacing: 14) {
                            LetterAvatar(name: username, size: 64, imageUrl: me?.iconUrl)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(app.settings.value.sideBarUserPrefix ? "u/\(username)" : username)
                                    .font(.title3.bold()).foregroundStyle(.primary).lineLimit(1)
                                if let me {
                                    Text("\(compactNumber(me.linkKarma + me.commentKarma)) karma")
                                        .font(.body)
                                        .foregroundStyle(.secondary)
                                }
                            }
                        }
                        .padding(.vertical, 6)
                    }
                    .listRowBackground(selected == 3 ? Color.accentColor.opacity(0.15) : nil)
                } else {
                    VStack(alignment: .leading, spacing: 2) {
                        Text("Ilay").font(.title2.bold())
                        Text("Browsing without an account").foregroundStyle(.secondary)
                    }
                    .padding(.vertical, 6)
                }
                ForEach(tabOrder(), id: \.self) { i in
                    if i != 3 || username == nil {
                        Button { onPick { onTab(i) } } label: {
                            HStack {
                                Label(navItems[i].label, systemImage: navItems[i].systemImage)
                                    .foregroundStyle(.primary)
                                // Red, as the tab bar's: a list's own badge is plain grey text.
                                if i == 2, unread > 0 {
                                    Spacer()
                                    Text(unread > 99 ? "99+" : "\(unread)")
                                        .font(.footnote.weight(.semibold)).monospacedDigit()
                                        .foregroundStyle(.white)
                                        .padding(.horizontal, 7).padding(.vertical, 2)
                                        .background(.red, in: .capsule)
                                }
                            }
                        }
                        .listRowBackground(i == selected ? Color.accentColor.opacity(0.15) : nil)
                    }
                }
            }
            // The Digest, while it's on: first, as it's a daily read.
            let digest = !anonymous && app.settings.value.digestEnabled && app.settings.value.digestPlace != 1
            ForEach(Array(entryGroups(anonymous: anonymous, recent: !recent.isEmpty, favorites: !favorites.isEmpty).enumerated()), id: \.offset) { i, group in
                switch group.first {
                case .recentlyVisited?:
                    SideBarSubs(
                        title: "Recently visited", subs: recent, onPick: onPick,
                        empty: app.settings.value.trackHistory ? "Subreddits you open will show here" : nil,
                        visits: app.recentSubreddits.state.map(\.visits),
                        onRemove: { app.recentSubreddits.remove($0.name) }
                    )
                case .favorites?:
                    SideBarSubs(title: "Favorites", subs: favorites, onPick: onPick)
                default:
                    if !group.isEmpty || digest {
                        Section {
                            if i == 0 && digest { moreRow("newspaper", "Digest", .digest) }
                            ForEach(group, id: \.self) { item in
                                switch item {
                                case .saved: moreRow("bookmark", item.label, .saved)
                                case .customFeeds: moreRow("rectangle.stack", item.label, .customFeeds)
                                case .history: moreRow("clock.arrow.circlepath", item.label, .history)
                                case .offline: moreRow("arrow.down.circle", item.label, .offline)
                                case .drafts: moreRow("square.and.pencil", item.label, .drafts)
                                default: moreRow("gearshape", item.label, .settings)
                                }
                            }
                        }
                    }
                }
            }
        }
        .listStyle(.insetGrouped)
        .background(Color(.systemGroupedBackground))
        .scrollContentBackground(.hidden)
        // Rows scrolled up go on under the status bar behind a soft fade in the page's
        // colour (#347), as the feeds' (Android's HidingTopBar), not straight under its icons.
        .overlay(alignment: .top) {
            GeometryReader { g in
                let page = Color(.systemGroupedBackground)
                LinearGradient(
                    stops: [
                        .init(color: page.opacity(0.85), location: 0),
                        .init(color: page.opacity(0.6), location: 0.35),
                        .init(color: page.opacity(0.2), location: 0.7),
                        .init(color: page.opacity(0), location: 1),
                    ],
                    startPoint: .top, endPoint: .bottom
                )
                // From the screen's top: the reader starts under the status bar.
                .frame(height: g.safeAreaInsets.top + 40)
                .offset(y: -g.safeAreaInsets.top)
            }
            .allowsHitTesting(false)
        }
        .task {
            SubscriptionsViewModel.shared.loadIfNeeded()
            // Your avatar and karma: one request, the first time something shows them.
            app.feed.loadMe()
        }
        .task(id: loadedFavs) {
            if let loadedFavs, let favKey { app.prefs.setStringList(favKey, loadedFavs.flatMap { [$0.name, $0.iconUrl ?? ""] }) }
        }
    }

    /// The favorites saved with the list's last load: name and icon pairs.
    private func savedFavorites(_ key: String?) -> [Subreddit] {
        let saved = key.flatMap { app.prefs.getStringList($0) } ?? []
        return stride(from: 0, to: saved.count - 1, by: 2).map { i in
            Subreddit(name: saved[i], namePrefixed: "r/\(saved[i])", title: "", description: "", subscribers: 0,
                      iconUrl: saved[i + 1].isEmpty ? nil : saved[i + 1], userHasFavorited: true)
        }
    }

    /// The entries shown, as Settings › Side bar entries orders them (#109), in the list's
    /// groups: rows next to each other share one, a subreddit list is its own (so a row
    /// moved below a list is set apart from it). The first is the rows before any list,
    /// where the Digest goes; it can be empty.
    private func entryGroups(anonymous: Bool, recent: Bool, favorites: Bool) -> [[SideBarItem]] {
        let s = app.settings.value
        var groups: [[SideBarItem]] = [[]]
        for entry in s.sideBarItems where entry.shown {
            switch entry.item {
            case .saved, .customFeeds: if anonymous { continue }
            // Its switch in Data & storage hides it on Explore too.
            case .recentlyVisited: if !s.showRecentlyVisited || !(recent || s.trackHistory) { continue }
            case .favorites: if !favorites { continue }
            default: break
            }
            let list = entry.item == .recentlyVisited || entry.item == .favorites
            if list || groups.last?.first == .recentlyVisited || groups.last?.first == .favorites {
                groups.append([entry.item])
            } else {
                groups[groups.count - 1].append(entry.item)
            }
        }
        return groups
    }

    private func moreRow(_ systemImage: String, _ label: String, _ route: Route) -> some View {
        Button { onPick { app.navigator.push(route) } } label: {
            Label(label, systemImage: systemImage).foregroundStyle(.primary)
        }
    }
}

/// A titled list of subreddits in the side bar (#63); when it has none, `empty`, or nothing.
private struct SideBarSubs: View {
    let title: String
    let subs: [Subreddit]
    let onPick: (@escaping () -> Void) -> Void
    var empty: String? = nil
    var visits: [Int]? = nil
    /// Long-press: remove it from the list (Recently visited, #123).
    var onRemove: ((Subreddit) -> Void)? = nil

    var body: some View {
        if !subs.isEmpty || empty != nil {
            Section(title) {
                if subs.isEmpty {
                    Text(empty ?? "").foregroundStyle(.secondary)
                }
                ForEach(Array(subs.enumerated()), id: \.element.name) { i, sub in
                    Button {
                        // A followed user is a subscription to their profile, u_<name>.
                        onPick {
                            if sub.name.hasPrefix("u_") {
                                app.navigator.openUser(String(sub.name.dropFirst(2)))
                            } else {
                                app.navigator.openSubreddit(sub.name)
                            }
                        }
                    } label: {
                        HStack(spacing: 12) {
                            LetterAvatar(name: sub.name, size: 28, imageUrl: sub.iconUrl)
                            Text(subredditName(sub.namePrefixed)).lineLimit(1).foregroundStyle(.primary)
                        }
                    }
                    // Recently visited: how often you opened it (#92).
                    .badge(visits.map { i < $0.count ? $0[i] : 0 } ?? 0)
                    .contextMenu {
                        if let onRemove {
                            Button("Remove from \(title)", systemImage: "minus.circle", role: .destructive) { onRemove(sub) }
                        }
                    }
                }
            }
        }
    }
}

/// One-time, opt-in suggestion to enable inbox notifications (shown on an early app
/// open). Declining or enabling both mark it as handled so we never nag again: it
/// stays fully controllable in Settings either way.
@MainActor private func maybeSuggestNotifications() async {
    let prefs = app.prefs
    if prefs.getBool(notifPromptedPref) == true { return }
    if app.settings.value.notifyInbox { return }
    prefs.setBool(notifPromptedPref, true)
    let enable = await Overlays.alert(
        "Get notified of replies?",
        message: "Ilay can check your Reddit inbox in the background (about every 15 minutes) and notify you of replies, mentions and messages.\n\n"
            + "It uses simple polling — no Firebase or tracking. You can change this anytime in Settings.",
        buttons: [(title: "Not now", role: .cancel, value: false), (title: "Enable", role: nil, value: true)]
    )
    if enable != true { return }
    if !(await app.inbox.requestPermission()) { return }
    app.settings.setNotifyInbox(true)
    // Prime: no notification for what's already unread.
    _ = await app.inbox.pollInbox(notify: false)
    app.inbox.registerPolling()
}
