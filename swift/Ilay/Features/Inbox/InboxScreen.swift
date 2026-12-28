import SwiftUI

/// The Inbox pager key for Reddit's own notifications (website sign-in only).
private let redditTab = "reddit"

/// A chip of Inbox's row (#246): Reddit's `place` list, only its `kinds` when set.
private struct InboxPage: Hashable {
    let label: String
    let place: String
    var kinds: Set<InboxKind>? = nil
}

/// All, Unread, Replies, Mentions, Messages: what were the tabs and, under All, a
/// filter menu ("Messages" was in both). Replies are All's comment and post replies
/// (Reddit lists those two apart); Mentions are Reddit's own list of them.
/// No Sent (#340): Messages' chats already show what you sent, with the replies.
private let inboxPages = [
    InboxPage(label: "All", place: "inbox"),
    InboxPage(label: "Unread", place: "unread"),
    InboxPage(label: "Replies", place: "inbox", kinds: [.commentReply, .postReply]),
    InboxPage(label: "Mentions", place: "mentions"),
    InboxPage(label: "Messages", place: "messages"),
]

/// The Inbox tab. Re-tapping it scrolls the current list to top (`nav.tabReselect[2]`).
struct InboxScreen: View {
    /// A page of its own (Settings › Inbox in Profile): its title and Back, no ☰ or search bar.
    var pushed = false
    /// Shown in place of your profile on the Profile tab (its envelope): Profile's bar keeps
    /// the ☰, Settings and the way back, so no second set of them here.
    var inProfile = false
    @Environment(AppNavigator.self) private var nav
    /// The namespace the Search screen grows out of its button in (#295, as Posts' #271).
    @Environment(\.searchZoom) private var homeZoom
    /// Outside Home (previews): one of its own, matching nothing.
    @Namespace private var ownZoom
    /// The chip picked, by label (All and Replies share a list).
    @State private var tab = "All"
    @State private var webSignIn = false
    @State private var fab = FabScroll()
    /// The top row of each tab, for coming back to it.
    @State private var tops: [String: String] = [:]

    private var anonymous: Bool { app.session.session?.anonymous == true }

    private var fullBar: Bool { app.settings.value.topBarMode == .full }

    var body: some View {
        // Signed in on the web: Reddit's own notifications (a chip) and Chat.
        let pages = inboxPages + (webSignIn ? [InboxPage(label: "Reddit", place: redditTab)] : [])
        let page = pages.first { $0.label == tab } ?? pages[0]
        Group {
            if anonymous {
                List { SignInPrompt(message: "Sign in to see your messages, replies and mentions.") }
            } else {
                Group {
                    if page.place == redditTab {
                        RedditNotificationsList(topId: topBinding(tab), fab: fab)
                    } else {
                        InboxList(place: page.place, kinds: page.kinds, topId: topBinding(tab), fab: fab)
                    }
                }
                .id(tab)
                .safeAreaBar(edge: .top) {
                    InboxChips(pages: pages, selected: $tab, unread: app.inbox.unreadCount)
                }
                .overlay(alignment: .bottomTrailing) {
                    CollapsingFab(systemImage: "square.and.pencil", label: "New message", expanded: fab.expanded) {
                        Overlays.launch { done in
                            NavigationStack { ComposeMessageScreen(to: nil, onCancel: done) }
                        }
                    }
                    .padding(.trailing, 16)
                    .padding(.bottom, 12) // a little clear of the tab bar, as every floating button over it
                }
            }
        }
        // Opening Inbox reloads what's a minute old, and new mail (the badge going up)
        // reloads it at once (#150): it used to wait for a pull.
        .onAppear { app.inbox.refreshStale(maxAgeMillis: 60_000) }
        .onChange(of: app.inbox.unreadCount) { old, new in
            if new > old { app.inbox.refreshStale(maxAgeMillis: 0) }
        }
        // Settings › Appearance › Top bar, as Posts and Explore (#214): Full, the search
        // bar in the middle with Inbox's buttons after it; Expandable, the title.
        .navigationTitle(fullBar && !pushed && !inProfile ? "" : "Inbox")
        // Opened from Profile, its title big as well with Expandable (#247).
        .navigationBarTitleDisplayMode(fullBar || inProfile ? .inline : pushed ? .large : .automatic)
        // The Full bar's search: what the Search screen grows out of, as on Posts (#295).
        .barZoomSource(inboxZoomSource, in: homeZoom ?? ownZoom, label: "Search Reddit")
        .toolbar {
            if !pushed && !inProfile { ToolbarItem(placement: .topBarLeading) { SideBarButton() } }
            if fullBar && !pushed && !inProfile {
                ToolbarItem(placement: .principal) {
                    Button { nav.push(.search(), zoom: true, zoomSource: inboxZoomSource) } label: {
                        Text("Search Reddit").foregroundStyle(.secondary).frame(maxWidth: 220)
                    }
                }
            }
            ToolbarItemGroup(placement: .topBarTrailing) {
                if !anonymous {
                    if webSignIn {
                        Button("Reddit Chat", systemImage: "bubble.left.and.bubble.right") {
                            nav.push(.redditWeb(url: RedditWeb.chat, title: "Chat"))
                        }
                    }
                    // Reddit's notifications are read-only here: nothing to mark.
                    if page.place != redditTab {
                        Button("Mark all read", systemImage: "envelope.open") {
                            Task {
                                // Asked first: it's every tab's items, messages too, and one tap by the title.
                                let ok = await Overlays.alert(
                                    "Mark everything in your inbox as read?",
                                    buttons: [(title: "Mark all read", role: nil, value: true), (title: "Cancel", role: .cancel, value: false)]
                                )
                                guard ok == true else { return }
                                do {
                                    try await app.inbox.markAllRead(page.place)
                                } catch {
                                    nav.showSnackbar("Couldn't mark all read: \(friendlyError(error))")
                                }
                            }
                        }
                    }
                }
                if !inProfile { SettingsButton() }
            }
        }
        .task(id: app.session.state) { webSignIn = await app.secureStore.authMode() == "web" }
        .onChange(of: webSignIn) { if !webSignIn, tab == "Reddit" { tab = "All" } }
    }

    private func topBinding(_ key: String) -> Binding<String?> {
        Binding(get: { tops[key] }, set: { tops[key] = $0 })
    }
}

/// Inbox's one row of chips (#246), the one picked kept in view.
private struct InboxChips: View {
    let pages: [InboxPage]
    @Binding var selected: String
    let unread: Int

    var body: some View {
        ScrollViewReader { proxy in
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(pages, id: \.label) { p in
                        let on = p.label == selected
                        Button {
                            selected = p.label
                        } label: {
                            Text(p.place == "unread" && unread > 0 ? "Unread · \(unread)" : p.label)
                                .font(.subheadline.weight(on ? .semibold : .regular))
                                .padding(.horizontal, 14)
                                .frame(height: 34)
                                .foregroundStyle(on ? AnyShapeStyle(.white) : AnyShapeStyle(.primary))
                                .background(on ? AnyShapeStyle(.tint) : AnyShapeStyle(Color(.tertiarySystemFill)), in: .capsule)
                        }
                        .buttonStyle(.plain)
                        .accessibilityAddTraits(on ? .isSelected : [])
                        .id(p.label)
                    }
                }
                .padding(.horizontal, 16)
            }
            .padding(.bottom, 8)
            .onChange(of: selected) { withAnimation { proxy.scrollTo(selected, anchor: .center) } }
        }
    }
}

/// The rows on screen, updated as they come and go (no redraw needed).
private final class VisibleRows {
    var ids = Set<String>()
}

/// What a list needs to keep its place and the button folding: the screen remembers
/// each tab's top row, and re-tapping the Inbox tab scrolls to top. By row, as
/// `ScrollViewReader` is what a `List` reliably obeys.
private struct InboxScrolling: ViewModifier {
    @Binding var topId: String?
    let ids: [String]
    let visible: VisibleRows
    let proxy: ScrollViewProxy
    let fab: FabScroll
    @Environment(AppNavigator.self) private var nav
    @State private var tracking = false

    func body(content: Content) -> some View {
        content
            .onScrollPhaseChange { old, phase in
                tracking = phase == .interacting
                // Only a scroll that ended: a list settling as it appears says nothing.
                if phase == .idle, old != .idle { topId = ids.first(where: visible.ids.contains) }
            }
            // Pulled past the top (pull to refresh) counts as the top: not a scroll (#346).
            .onScrollGeometryChange(for: CGFloat.self) {
                FabScroll.offset($0.contentOffset.y, top: $0.contentInsets.top, bottom: $0.contentInsets.bottom, content: $0.contentSize.height, height: $0.containerSize.height)
            } action: { old, new in
                fab.onScroll(available: old - new, userInput: tracking)
            }
            .task {
                let target = topId
                // After the first layout: a List ignores it before that.
                try? await Task.sleep(for: .milliseconds(150))
                if let target, target != ids.first { proxy.scrollTo(target, anchor: .top) }
            }
            .onChange(of: nav.tabReselect[2]) {
                if let first = ids.first { withAnimation { proxy.scrollTo(first, anchor: .top) } }
            }
    }
}

private struct InboxList: View {
    let place: String
    let kinds: Set<InboxKind>?
    @Binding var topId: String?
    let fab: FabScroll
    @Environment(AppNavigator.self) private var nav
    @State private var visible = VisibleRows()

    private var items: [InboxItem] {
        let all = app.inbox.tab(place).items
        guard let kinds else { return all }
        return all.filter { kinds.contains($0.kind) }
    }

    var body: some View {
        let state = app.inbox.tab(place)
        let items = items
        let me = app.session.username
        // Messages: one row per person (#315); the rest under Today and Earlier.
        let people = place == "messages" ? conversations(items, me: me) : []
        let days = place == "messages" ? [] : byDay(items, now: nowMillis())
        let ids = place == "messages" ? people.map { "with_\($0.with.key)" } : items.map(\.fullname)
        ScrollViewReader { proxy in
        List {
            if state.loading && state.items.isEmpty {
                Loading().frame(maxWidth: .infinity).listRowBackground(Color.clear)
            } else if let error = state.error {
                // A failed (re)load shows the error even over loaded items, as in
                // Flutter (its AsyncError replaced the list); pull or Retry.
                ErrorView(message: "Could not load inbox.\n\(friendlyError(error))", onRetry: { app.inbox.refresh(place) })
                    .listRowBackground(Color.clear)
            } else if items.isEmpty {
                ContentUnavailableView("Nothing here", systemImage: "tray")
                    .listRowBackground(Color.clear)
            } else if place == "messages" {
                Section {
                    ForEach(people, id: \.with.key) { p in
                        Button { nav.push(.conversation(key: p.with.key)) } label: { ConversationRow(p: p, me: me) }
                            .buttonStyle(.plain)
                            .listRowBackground(p.unread > 0 ? Color.accentColor.opacity(0.12) : nil)
                            // Swipe right: their new messages read.
                            .swipeActions(edge: .leading, allowsFullSwipe: true) {
                                if p.unread > 0 {
                                    Button("Mark read", systemImage: "envelope.open") { app.inbox.markReadMany(unreadIn(p.threads, me: me)) }
                                        .tint(.green)
                                }
                            }
                            // Swipe left: the whole conversation deleted (#536), asking first as a message's does.
                            .swipeActions(edge: .trailing, allowsFullSwipe: true) {
                                let names = deletable(p.threads, me: me)
                                if !names.isEmpty {
                                    Button("Delete", systemImage: "trash") {
                                        Task { if await confirmDelete("conversation") { app.inbox.deleteMessages(names) } }
                                    }
                                    .tint(.red)
                                }
                            }
                            .id("with_\(p.with.key)")
                            .onAppear {
                                visible.ids.insert("with_\(p.with.key)")
                                if people.suffix(4).contains(where: { $0.with.key == p.with.key }) { app.inbox.loadMore(place) }
                            }
                            .onDisappear { visible.ids.remove("with_\(p.with.key)") }
                    }
                }
            } else {
                ForEach(days, id: \.day) { group in
                    Section(group.day.label) {
                        ForEach(group.items) { item in
                            row(item, me: me, all: items)
                        }
                    }
                }
            }
            if state.loadingMore {
                Loading().frame(maxWidth: .infinity).listRowBackground(Color.clear)
            }
        }
        .listStyle(.insetGrouped)
        .contentMargins(.bottom, 80, for: .scrollContent)
        .modifier(InboxScrolling(topId: $topId, ids: ids, visible: visible, proxy: proxy, fab: fab))
        }
        .refreshable { await app.inbox.refreshAndWait(place) }
        .task(id: place) { app.inbox.ensureLoaded(place) }
        // A kind filter can leave too few rows to scroll (or none, and no list): keep
        // fetching, within a bound, until there's a screenful.
        .task(id: [items.count, state.items.count, state.after?.hashValue ?? 0, state.loadingMore ? 1 : 0, state.loading ? 1 : 0]) {
            if items.count < 10, state.hasMore, !state.loading, !state.loadingMore, state.items.count < 500 {
                app.inbox.loadMore(place)
            }
        }
    }

    private func row(_ item: InboxItem, me: String, all items: [InboxItem]) -> some View {
        Button { open(item) } label: { InboxRow(item: item, me: me) }
            .buttonStyle(.plain)
            // Unread: the row tinted too, not just its dot (#120).
            .listRowBackground(item.isNew ? Color.accentColor.opacity(0.12) : nil)
            // Messages: swipe right = read/unread, swipe left = delete.
            // Comment replies/mentions: read/unread only (they can't be deleted).
            .swipeActions(edge: .leading, allowsFullSwipe: true) {
                Button(item.isNew ? "Mark read" : "Mark unread", systemImage: item.isNew ? "envelope.open" : "envelope.badge") {
                    if item.isNew { app.inbox.markRead(item.fullname) } else { app.inbox.markUnread(item.fullname) }
                }
                .tint(.green)
            }
            .swipeActions(edge: .trailing, allowsFullSwipe: true) {
                if item.isMessage {
                    // Deleting can't be undone, so the swipe asks first. (Not
                    // role: .destructive, which slides the row away before the answer.)
                    Button("Delete", systemImage: "trash") {
                        Task { if await confirmDelete("message") { app.inbox.deleteMessage(item.fullname) } }
                    }
                    .tint(.red)
                }
            }
            .id(item.fullname)
            // Load the next page as the end comes into view.
            .onAppear {
                visible.ids.insert(item.fullname)
                if items.suffix(4).contains(where: { $0.fullname == item.fullname }) { app.inbox.loadMore(place) }
            }
            .onDisappear { visible.ids.remove(item.fullname) }
    }

    private func open(_ item: InboxItem) {
        if item.isNew { app.inbox.markRead(item.fullname) }
        if item.isMessage {
            NavCache.put(item.fullname, item)
            nav.push(.messageThread(fullname: item.fullname))
        } else if let ref = item.postRef {
            // Comment replies/mentions are t1_<id> → jump straight to that comment.
            let commentId = item.fullname.hasPrefix("t1_") ? item.fullname.removePrefix("t1_") : item.contextCommentId
            nav.push(.post(subreddit: ref.subreddit, postId: ref.postId, focusCommentId: commentId))
        }
    }
}

/// A GIF, picture or video someone replied with, as the inbox (#313) and a collapsed
/// comment (#377) show it instead of its link.
enum InboxMedia: String {
    case gif = "GIF", image = "Image", video = "Video"
    var label: String { rawValue }

    /// The small symbol shown with `label`.
    var symbol: String {
        switch self {
        case .gif: "play.square"
        case .image: "photo"
        case .video: "video"
        }
    }
}

/// An inbox item's or a collapsed comment's one-line preview: Reddit's media markdown
/// (`![gif](giphy|…)`, `![img](…)`, `![video](…)`, with or without a caption) and bare
/// GIF, picture or video links read "GIF" / "Image" / "Video" instead of the raw link
/// (#313, #377). `media` is set when that's all the text is, so the row shows the icon
/// with the word.
struct InboxSnippet: Equatable {
    let text: String
    let media: InboxMedia?

    private static let markdownMedia = try! NSRegularExpression(pattern: #"!\[(gif|img|video)\]\(([^)\s]*)(?:\s+"[^"]*")?\)"#, options: .caseInsensitive)
    private static let gifLink = try! NSRegularExpression(
        pattern: #"https?://(?:[a-z0-9]+\.)?giphy\.com/\S+|https?://(?:i|preview)\.redd\.it/\S+\.gif\S*|https?://i\.imgur\.com/\S+\.gifv?\b\S*"#,
        options: .caseInsensitive
    )
    private static let videoLink = try! NSRegularExpression(pattern: #"https?://v\.redd\.it/\S+"#, options: .caseInsensitive)
    private static let imageLink = try! NSRegularExpression(
        pattern: #"https?://(?:i|preview)\.redd\.it/\S+|https?://i\.imgur\.com/\S+\.(?:png|jpe?g|webp)\b\S*"#,
        options: .caseInsensitive
    )

    init(_ body: String) {
        var found: [InboxMedia] = []
        var text = Self.replace(Self.markdownMedia, in: body) { groups in
            let m: InboxMedia = switch groups[1].lowercased() {
            case "gif": .gif
            case "video": .video
            default: .image
            }
            // `![img](emote|…)` is a community emoji inside text, not a picture.
            if m == .image && groups[2].hasPrefix("emote|") { return "" }
            found.append(m)
            return m.label
        }
        text = Self.replace(Self.gifLink, in: text) { _ in found.append(.gif); return InboxMedia.gif.label }
        text = Self.replace(Self.videoLink, in: text) { _ in found.append(.video); return InboxMedia.video.label }
        text = Self.replace(Self.imageLink, in: text) { _ in found.append(.image); return InboxMedia.image.label }
        text = text.replacingOccurrences(of: "\n", with: " ")
            .replacingOccurrences(of: " {2,}", with: " ", options: .regularExpression)
            .trimmingCharacters(in: .whitespaces)
        self.text = text
        media = found.count == 1 && text == found[0].label ? found[0] : nil
    }

    private static func replace(_ re: NSRegularExpression, in s: String, with f: ([String]) -> String) -> String {
        let ns = s as NSString
        var out = ""
        var last = 0
        for m in re.matches(in: s, range: NSRange(location: 0, length: ns.length)) {
            out += ns.substring(with: NSRange(location: last, length: m.range.location - last))
            let groups = (0..<m.numberOfRanges).map { i in
                m.range(at: i).location == NSNotFound ? "" : ns.substring(with: m.range(at: i))
            }
            out += f(groups)
            last = m.range.location + m.range.length
        }
        return out + ns.substring(from: last)
    }
}

/// One reply, mention or message (#315): who and where in one line, the title, a line of
/// the text. A reply or mention shows the subreddit's picture with its author's on the
/// corner; a message, its sender's.
/// A subreddit's picture with its author's on the corner (#315, #321), ringed in [ring].
struct SubredditAuthorAvatar: View {
    let subreddit: String
    let author: String
    let authorIcon: String?
    var ring: Color = Color(.secondarySystemGroupedBackground)

    var body: some View {
        ZStack(alignment: .bottomTrailing) {
            LetterAvatar(name: subreddit, size: 40, imageUrl: SubredditIcons.shared.icon(subreddit))
                .frame(width: 44, height: 44, alignment: .topLeading)
            LetterAvatar(name: author, size: 22, imageUrl: authorIcon)
                .overlay(Circle().stroke(ring, lineWidth: 2))
        }
        .frame(width: 44, height: 44)
    }
}

private struct InboxRow: View {
    let item: InboxItem
    let me: String

    var body: some View {
        let mine = isMine(item, me: me)
        // Yours: the person or subreddit it went to.
        let toSub = mine && item.dest?.hasPrefix("#") == true
        let who = mine ? (item.dest?.removePrefix("#") ?? item.author) : item.author
        let action: String =
            mine ? "You wrote to \(toSub ? subredditName(who) : userName(who))"
            : item.kind == .commentReply ? "replied" + (item.subreddit.map { " · \(subredditName($0))" } ?? "")
            : item.kind == .postReply ? "replied to your post"
            : item.kind == .mention ? "mentioned you"
            : item.subreddit.map { "messaged you · \(subredditName($0))" } ?? "messaged you"
        let title = item.isMessage ? (item.subject.nilIfEmpty ?? "(no subject)") : (item.linkTitle ?? "")
        let icons = app.authorAvatars.icons
        HStack(alignment: .top, spacing: 12) {
            Group {
                if let sub = item.subreddit, !item.isMessage {
                    SubredditAuthorAvatar(subreddit: sub, author: item.author, authorIcon: icons[item.author.lowercased()])
                } else {
                    LetterAvatar(name: who, size: 40, imageUrl: mine ? nil : icons[item.author.lowercased()])
                        .frame(width: 44, height: 44)
                }
            }
            .frame(width: 44, height: 44)
            VStack(alignment: .leading, spacing: 2) {
                HStack(spacing: 6) {
                    (mine ? Text(action) : Text(userName(item.author)).fontWeight(.semibold).foregroundStyle(.primary) + Text(" \(action)"))
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .lineLimit(1)
                    Spacer(minLength: 0)
                    Text(timeAgo(item.createdUtc)).font(.caption).foregroundStyle(.secondary)
                }
                if !title.isEmpty {
                    Text(title).font(.subheadline.weight(.semibold)).lineLimit(1)
                }
                let snippet = InboxSnippet(item.body)
                if let media = snippet.media {
                    // A reply that's only a GIF or a picture: its icon and the word, not the link (#313).
                    Label(media.label, systemImage: media.symbol)
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                } else {
                    Text(snippet.text).font(.subheadline).foregroundStyle(.secondary).lineLimit(1)
                }
            }
            if item.isNew {
                Circle().fill(.tint).frame(width: 9, height: 9).padding(.top, 4).accessibilityLabel("Unread")
            }
        }
        .padding(.vertical, 2)
        .contentShape(.rect)
        .task(id: item.fullname) { if !mine { app.authorAvatars.want(item.author, id: item.authorFullname) } }
    }
}

/// One person's messages in the Messages list (#315): their newest, and how many are new.
private struct ConversationRow: View {
    let p: Conversation
    let me: String

    var body: some View {
        let last = p.latest
        let preview = (isMine(last, me: me) ? "You: " : "") + inboxPreview(last.body)
        HStack(spacing: 12) {
            if p.with.isSubreddit {
                Image(systemName: "shield")
                    .font(.title3)
                    .foregroundStyle(.tint)
                    .frame(width: 48, height: 48)
                    .background(Color.accentColor.opacity(0.15), in: .circle)
            } else {
                LetterAvatar(name: p.with.name, size: 48, imageUrl: app.authorAvatars.icons[p.with.name.lowercased()])
            }
            VStack(alignment: .leading, spacing: 3) {
                HStack {
                    Text(p.with.isSubreddit ? subredditName(p.with.name) : userName(p.with.name))
                        .font(.body.weight(.bold))
                        .lineLimit(1)
                    Spacer(minLength: 8)
                    Text(timeAgo(last.createdUtc))
                        .font(.caption.weight(p.unread > 0 ? .semibold : .regular))
                        .foregroundStyle(p.unread > 0 ? AnyShapeStyle(.tint) : AnyShapeStyle(.secondary))
                }
                HStack {
                    Text(preview)
                        .font(.subheadline)
                        .foregroundStyle(p.unread > 0 ? .primary : .secondary)
                        .lineLimit(1)
                    Spacer(minLength: 8)
                    if p.unread > 0 {
                        Text(p.unread > 99 ? "99+" : "\(p.unread)")
                            .font(.caption.weight(.bold))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 6)
                            .frame(minWidth: 22, minHeight: 22)
                            .background(.tint, in: .capsule)
                            .accessibilityLabel("\(p.unread) new")
                    }
                }
            }
        }
        .padding(.vertical, 2)
        .contentShape(.rect)
        .task(id: p.with.key) { if !p.with.isSubreddit { app.authorAvatars.want(p.with.name, id: p.accountId) } }
    }
}

/// Reddit's own notifications (replies, mentions, upvote milestones…), read from
/// reddit.com when this tab is shown and kept a few minutes. A tap opens the post or
/// comment in Ilay; older ones are on reddit.com.
private struct RedditNotificationsList: View {
    @Binding var topId: String?
    let fab: FabScroll
    @Environment(AppNavigator.self) private var nav
    @State private var visible = VisibleRows()

    var body: some View {
        let state = app.redditNotifications.state
        var ids: [String] = []
        if case let .data(items, _, _, _) = state { ids = items.map(\.id) }
        return ScrollViewReader { proxy in
        List {
            switch state {
            case nil, .loading:
                Loading().frame(maxWidth: .infinity).listRowSeparator(.hidden)
            case let .failed(signedOut):
                ContentUnavailableView {
                    Image(systemName: "bell.slash")
                } description: {
                    Text(signedOut
                        ? "Your Reddit website sign-in has expired. Sign in again to see Reddit's notifications."
                        : "Couldn't load Reddit's notifications. Pull to try again.")
                } actions: {
                    Button("Open on reddit.com", action: openWeb).buttonStyle(.glass)
                }
                .listRowSeparator(.hidden)
            case let .data(items, _, hasMore, loadingMore):
                if items.isEmpty {
                    ContentUnavailableView("No notifications", systemImage: "bell")
                        .listRowSeparator(.hidden)
                }
                ForEach(items) { n in
                    Button {
                        app.redditNotifications.opened(n)
                        if let link = n.link { nav.openLink(link) } else { openWeb() }
                    } label: {
                        RedditNotificationRow(n: n)
                    }
                    .buttonStyle(.plain)
                    .listRowBackground(n.unread ? Color.accentColor.opacity(0.12) : nil) // as unread inbox rows (#120)
                    // Swipe left: hidden on Reddit too (#536).
                    .swipeActions(edge: .trailing, allowsFullSwipe: true) {
                        if n.canHide {
                            Button("Hide", systemImage: "eye.slash") { app.redditNotifications.hide(n) }.tint(.red)
                        }
                    }
                    .onAppear {
                        visible.ids.insert(n.id)
                        if items.suffix(4).contains(where: { $0.id == n.id }) { app.redditNotifications.loadMore() }
                    }
                    .onDisappear { visible.ids.remove(n.id) }
                }
                if loadingMore {
                    Loading().frame(maxWidth: .infinity).listRowSeparator(.hidden)
                } else if !hasMore, !items.isEmpty {
                    Button("Older notifications on reddit.com", action: openWeb)
                        .foregroundStyle(.tint)
                        .frame(maxWidth: .infinity)
                        .listRowSeparator(.hidden)
                }
            }
        }
        .listStyle(.plain)
        .contentMargins(.bottom, 80, for: .scrollContent)
        .modifier(InboxScrolling(topId: $topId, ids: ids, visible: visible, proxy: proxy, fab: fab))
        }
        .refreshable {
            app.redditNotifications.refresh(force: true)
            // Done once the page has answered (it can take a while; the spinner says so).
            try? await Task.sleep(for: .milliseconds(100))
            while app.redditNotifications.isBusy { try? await Task.sleep(for: .milliseconds(200)) }
        }
        // Only while you're on this tab; leaving it lets the hidden page close.
        .onAppear { app.redditNotifications.refresh() }
        .onDisappear { app.redditNotifications.release() }
    }

    private func openWeb() {
        nav.push(.redditWeb(url: RedditNotifications.url, title: "Reddit notifications"))
    }
}

private struct RedditNotificationRow: View {
    let n: RedditNotification

    var body: some View {
        let (icon, label) =
            n.type == "POST_REPLY" ? ("bubble.left.and.bubble.right", "Post reply")
            : n.type == "COMMENT_REPLY" ? ("arrowshape.turn.up.left", "Comment reply")
            : n.type.contains("MENTION") ? ("at", "Mention")
            : n.type.hasPrefix("UPVOTE") ? ("arrow.up", "Upvotes")
            : ("bell", "Reddit")
        VStack(alignment: .leading, spacing: 4) {
            HStack(spacing: 6) {
                Image(systemName: icon).font(.caption.weight(.semibold)).foregroundStyle(.tint)
                Text(label).font(.caption.weight(.semibold)).foregroundStyle(.tint)
                if n.at > 0 {
                    Text(timeAgo(n.at)).font(.caption).foregroundStyle(.secondary)
                }
                Spacer(minLength: 0)
                if n.unread {
                    Circle().fill(.tint).frame(width: 9, height: 9).accessibilityLabel("Unread")
                }
            }
            Text(n.title).font(.body.weight(.semibold)).lineLimit(2)
            if !n.body.isEmpty {
                Text(n.body).font(.subheadline).foregroundStyle(.secondary).lineLimit(2)
            }
        }
        .padding(.vertical, 2)
        .contentShape(.rect)
        .alignmentGuide(.listRowSeparatorLeading) { _ in 0 }
    }
}

/// The Inbox tab's search bar as a zoom source (#295).
let inboxZoomSource = "\(searchZoomSource):inbox"
