import SwiftUI

/// The Profile tab: your profile (Posts, Comments, Saved) under a bar with a
/// Library menu (Upvoted, Downvoted, and what's kept on this device) and
/// Settings; your name opens the account switcher. Browsing without an
/// account: sign in, plus your stuff.
struct ProfileTab: View {
    @Environment(AppNavigator.self) private var nav
    @State private var tab = "Posts"
    /// The envelope shows Inbox right here instead of your profile; the person icon in its
    /// place brings the profile back (no page pushed on top).
    @State private var showInbox = false
    /// The namespace the Search screen grows out of its button in (#295, as Posts' #271).
    @Environment(\.searchZoom) private var homeZoom
    /// Outside Home (previews): one of its own, matching nothing.
    @Namespace private var ownZoom

    private var fullBar: Bool { app.settings.value.topBarMode == .full }

    var body: some View {
        let session = app.session.session
        let username = session?.username ?? ""
        let anonymous = session?.anonymous ?? false

        Group {
            if anonymous || username.isEmpty {
                List {
                    Section {
                        SignInPrompt(message: "You're browsing without an account. Sign in to vote, comment, save, see your inbox and get your own frontpage.")
                    }
                    Section("Your stuff") {
                        navTile("clock.arrow.circlepath", "History", "Recently viewed (stored on this device)", .history)
                        navTile("arrow.down.circle", "Read later", "Threads saved for offline reading", .offline)
                        navTile("sparkles", "Summaries", "Posts you summarized with AI, and their summaries", .summaries)
                    }
                }
                .listStyle(.insetGrouped)
            } else if showInbox && app.settings.value.inboxInProfile {
                InboxScreen(inProfile: true)
            } else {
                UserProfileBody(username: username, scrollTop: app.navigator.tabReselect[3], tab: $tab) {
                    Task { await showAccountSheet(current: username) }
                }
                .id(username)
            }
        }
        // Settings › Appearance › Top bar, as Posts and Explore (#214): Full, a search bar
        // for your own posts (Reddit's search finds posts by author, not comments).
        // Expandable, signed in: your banner and name in its place (#293), as a community's header.
        .navigationTitle(fullBar || !(anonymous || username.isEmpty) ? "" : "Profile")
        .navigationBarTitleDisplayMode(fullBar || !(anonymous || username.isEmpty) ? .inline : .automatic)
        // What the Search screen grows out of, as on Posts (#295).
        .barZoomSource(profileZoomSource, in: homeZoom ?? ownZoom, label: anonymous || username.isEmpty ? "Search Reddit" : "Search your posts")
        .toolbar {
            ToolbarItem(placement: .topBarLeading) { SideBarButton() }
            if fullBar && !showInbox {
                let signedOut = anonymous || username.isEmpty
                ToolbarItem(placement: .principal) {
                    Button { nav.push(signedOut ? .search() : .search(query: "author:\(username)"), zoom: true, zoomSource: profileZoomSource) } label: {
                        Text(signedOut ? "Search Reddit" : "Search your posts").foregroundStyle(.secondary).frame(maxWidth: 220)
                    }
                }
            }
            ToolbarItemGroup(placement: .topBarTrailing) {
                if !fullBar && !showInbox {
                    // As the other tabs' (#228): your own posts, or Reddit signed out.
                    let signedOut = anonymous || username.isEmpty
                    Button(signedOut ? "Search Reddit" : "Search your posts", systemImage: "magnifyingglass") {
                        nav.push(signedOut ? .search() : .search(query: "author:\(username)"), zoom: true, zoomSource: profileZoomSource)
                    }
                }
                if !anonymous && !username.isEmpty {
                    if app.settings.value.inboxInProfile {
                        // Settings › Inbox in Profile: the envelope swaps your profile for Inbox in
                        // place, with its unread count; while Inbox shows, a person icon swaps back.
                        if showInbox {
                            Button("Profile", systemImage: "person.crop.circle") { showInbox = false }
                        } else {
                            Button("Inbox", systemImage: app.inbox.unreadCount > 0 ? "envelope.badge" : "envelope") { showInbox = true }
                                .badge(app.inbox.unreadCount)
                        }
                    }
                    if !showInbox { library }
                }
                SettingsButton()
            }
        }
    }

    private func navTile(_ systemImage: String, _ title: String, _ subtitle: String, _ route: Route) -> some View {
        NavigationLink(value: route) {
            Label {
                VStack(alignment: .leading, spacing: 2) {
                    Text(title)
                    Text(subtitle).font(.footnote).foregroundStyle(.secondary)
                }
            } icon: {
                Image(systemName: systemImage)
            }
        }
    }

    /// Your Upvoted and Downvoted lists (shown in the profile), then what's kept on
    /// this device: History, Read later, Drafts, Summaries and saved search.
    private var library: some View {
        // Reading `changes` keeps the count live.
        let drafts = app.drafts.changes >= 0 ? app.drafts.list().count : 0
        return Menu("Library", systemImage: "books.vertical") {
            Section {
                Button("Upvoted", systemImage: "arrow.up") { tab = "Upvoted" }
                Button("Downvoted", systemImage: "arrow.down") { tab = "Downvoted" }
            }
            Section {
                if app.settings.value.digestEnabled && app.settings.value.digestPlace != 1 {
                    Button("Digest", systemImage: "newspaper") { nav.push(.digest) }
                }
                Button("History", systemImage: "clock.arrow.circlepath") { nav.push(.history) }
                Button("Read later", systemImage: "arrow.down.circle") { nav.push(.offline) }
                Button(drafts == 0 ? "Drafts" : "Drafts · \(drafts)", systemImage: "square.and.pencil") { nav.push(.drafts) }
                Button("Summaries", systemImage: "sparkles") { nav.push(.summaries) }
                Button("Search saved", systemImage: "bookmark") { nav.push(.saved) }
            }
        }
    }
}

private enum AccountAction {
    case switchTo(String)
    case remove(String)
    case add
}

/// What to do runs once the sheet has closed.
@MainActor private func showAccountSheet(current: String) async {
    let action: AccountAction? = await Overlays.show(detents: [.medium, .large]) { done in
        AccountSheet(current: current, onAction: done)
    }
    switch action {
    case let .switchTo(username): await app.session.switchAccount(username)
    case let .remove(username): await confirmRemove(username)
    case .add: await addAccount()
    case nil: break
    }
}

/// The accounts' pictures for the sheet, by name (nil: none set), fetched once a run.
@MainActor private var accountIcons: [String: String?] = [:]

private struct AccountSheet: View {
    let current: String
    let onAction: (AccountAction?) -> Void

    @State private var accounts: [String]
    @State private var icons = accountIcons

    init(current: String, onAction: @escaping (AccountAction?) -> Void) {
        self.current = current
        self.onAction = onAction
        _accounts = State(initialValue: [current])
    }

    var body: some View {
        NavigationStack {
            List {
                Section {
                    ForEach(accounts, id: \.self) { account in
                        HStack(spacing: 12) {
                            Button {
                                if account != current { onAction(.switchTo(account)) }
                            } label: {
                                HStack(spacing: 12) {
                                    LetterAvatar(name: account, size: 40, imageUrl: icons[account] ?? nil)
                                    Text("u/\(account)")
                                        .foregroundStyle(account == current ? Color.accentColor : Color.primary)
                                    Spacer(minLength: 0)
                                }
                                .contentShape(.rect)
                            }
                            .buttonStyle(.plain)
                            .accessibilityAddTraits(account == current ? .isSelected : [])
                            if account == current {
                                Image(systemName: "checkmark.circle.fill").foregroundStyle(.tint)
                            } else {
                                // Removing another account confirms over the sheet (Cancel returns to it).
                                Button("Remove", systemImage: "xmark.circle") {
                                    Task { await confirmRemove(account) }
                                }
                                .labelStyle(.iconOnly)
                                .buttonStyle(.borderless)
                                .foregroundStyle(.secondary)
                            }
                        }
                    }
                }
                Section {
                    Button("Add account", systemImage: "person.badge.plus") { onAction(.add) }
                    Button("Log out of u/\(current)", systemImage: "rectangle.portrait.and.arrow.right", role: .destructive) {
                        onAction(.remove(current))
                    }
                }
            }
            .navigationTitle("Accounts")
            .navigationBarTitleDisplayMode(.inline)
        }
        .task(id: app.session.accountsVersion) {
            let list = await app.session.accounts()
            accounts = list.isEmpty ? [current] : list
            // Each account's picture (#144); a failed one is tried next time.
            for a in accounts where accountIcons[a] == nil {
                if let user = try? await app.repository.getUserAbout(a) { accountIcons[a] = .some(user.iconUrl) }
            }
            icons = accountIcons
        }
    }
}

@MainActor private func addAccount() async {
    do {
        if await app.session.authMode() == "web" {
            // Match the current method: website-session add with fresh cookies
            // (the web login screen signs the new account in and reports
            // "Could not add account: …" itself — this push returns at once).
            app.navigator.push(.webLogin(clearFirst: true))
        } else {
            try await app.session.addAccount()
        }
    } catch {
        app.navigator.showSnackbar("Could not add account: \(error.localizedDescription)")
    }
}

@MainActor private func confirmRemove(_ username: String) async {
    let ok = await confirmDialog(
        "Log out of u/\(username)?",
        "This removes the account from this device. Your saved API credentials stay so you can add it again.",
        "Log out",
        destructive: true
    )
    if ok { await app.session.removeAccount(username) }
}

/// Shown where an account is needed while browsing without one: explains it
/// and offers to sign in (which goes back to the login screen).
struct SignInPrompt: View {
    let message: String

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Label("Browsing without an account", systemImage: "binoculars").font(.headline)
            Text(message)
            // Ends the anonymous session; the app then shows login (the
            // Client ID stays filled in).
            Button("Sign in", systemImage: "person.crop.circle") {
                Task { await app.session.logout() }
            }
            .buttonStyle(.glassProminent)
        }
        .padding(.vertical, 4)
    }
}

/// The Profile tab's search button as a zoom source (#295).
let profileZoomSource = "\(searchZoomSource):profile"
