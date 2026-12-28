import SwiftUI

/// A post + threaded comments. The already-loaded Post, if any, is in NavCache under postId.
struct PostDetailScreen: View {
    let subreddit: String
    let postId: String
    let focusCommentId: String?

    @State private var vm: CommentsViewModel
    @State private var dwell: ThreadDwell
    @State private var actions: ThreadActions
    @State private var handle = ThreadListHandle()
    @State private var toolbarScroll = FabScroll()
    @State private var headerModel = PostHeaderModel()
    @State private var initialPost: Post?

    // In-post comment search. Matches by fullname, not list position:
    // collapsing or loading more replies shifts positions.
    // The field is the bar's own search, as on Settings and History (#341).
    @State private var searching = false
    @State private var query = ""
    @State private var matchIds: [String] = []
    @State private var matchPos = 0
    @State private var currentMatchId: String?
    // A reply just posted: once it's in the list, scroll to it and highlight it for a moment.
    @State private var revealId: String?
    // A link to one comment (#520): its thread opens on the post, often a long way above it,
    // so it goes to the comment once it's in, as `revealId` does. Once per opening.
    @State private var focusShown = false
    // Your own post's sub's post flairs: "Edit flair" only shows where there are some (#88).
    @State private var ownPostFlairs: [Flair] = []
    // Where you left this thread (#179): it reopens there once the comments are in. Once a
    // visit; a link to one comment opens on that comment instead.
    @State private var resumeAt: (fullname: String, offset: Int)?
    /// "Back where you left off · Top", for a few seconds at the top (#223).
    @State private var backNotice = false
    /// The "single thread" capsule, swiped away (#264).
    @State private var focusDismissed = false
    @State private var resumed: Bool

    @Environment(\.scenePhase) private var scenePhase

    init(subreddit: String, postId: String, focusCommentId: String?) {
        self.subreddit = subreddit
        self.postId = postId
        self.focusCommentId = focusCommentId
        let vm = CommentsViewModel(subreddit: subreddit, postId: postId, focusCommentId: focusCommentId)
        _vm = State(initialValue: vm)
        _dwell = State(initialValue: ThreadDwell(postId: postId))
        _actions = State(initialValue: ThreadActions(vm: vm))
        // Settings › Reopen threads where you left off (#269): off, every thread opens at the top.
        let at = focusCommentId == nil && app.settings.value.resumeThreads ? app.threadVisits.lastPosition(postId) : nil
        _resumeAt = State(initialValue: at)
        _resumed = State(initialValue: at == nil)
    }

    private func resumePosition() {
        guard !resumed, !flat.isEmpty, let at = resumeAt else { return }
        guard flat.contains(where: { $0.fullname == at.fullname }) else {
            // A long thread shows its first page, then the full one: a comment further
            // down (where the jump buttons often lead, #223) is only in that. Until it's
            // in, wait; after, it's gone or folded away: the top, as before.
            if !ui.loading, !ui.fullPagePending { resumed = true }
            return
        }
        resumed = true
        // After the list has taken the comments.
        Task {
            handle.scroll(to: at.fullname, fraction: 0)
            backNotice = true
        }
    }

    /// Where you are, as you leave; at the top, it's forgotten. Still loading: the last position stays.
    private func savePosition() {
        guard focusCommentId == nil, resumed else { return }
        let top = handle.topComment
        app.threadVisits.recordPosition(postId, fullname: top?.id, offset: top?.offset ?? 0)
    }

    private var ui: ThreadUiState { vm.ui }
    private var thread: PostThread? { vm.shown }
    private var flat: [Comment] { thread?.flat ?? [] }
    /// Every comment as shown, collapsed threads' too (search, Summarize and Ask go through
    /// them all); not hidden users'.
    private var allComments: [Comment] {
        guard let thread else { return [] }
        return thread.with {
            $0.collapsed = []
            $0.flat = CommentTree.flatten(thread.comments, [])
        }.withoutHiddenUsers(app.contentFilters.value).0.flat
    }
    private var username: String { app.session.username }
    private var aiKey: String? { app.post.aiKey?.nilIfEmpty }

    var body: some View {
        content
            .navigationTitle(thread.map { subredditName($0.post.subredditPrefixed) } ?? (subreddit == "_" ? "Post" : subredditName(subreddit)))
            .navigationBarTitleDisplayMode(.inline)
            // The thread takes the whole screen; its floating buttons sit where the tab bar was.
            .toolbar(.hidden, for: .tabBar)
            .toolbar { toolbarItems }
            .barSearch(text: $query, prompt: "Search comments", enabled: thread != nil, onSubmit: { stepMatch(1) }) {
                searchAccessory
            }
            .onPreferenceChange(BarSearchOpenKey.self) { searching = $0 }
            // Typing searches; closing the field empties it, which clears the highlights.
            .onChange(of: query) { _, q in runSearch(q) }
            .task {
                vm.start()
                dwell.start()
                syncActions()
                // Your own picture for your comments, a reply just posted included (#215).
                if app.settings.value.showsCommentPictures { app.feed.loadMe() }
                await app.post.refreshAiKey()
            }
            .onAppear {
                dwell.resume()
                // Back from voting in this post's poll on Reddit: load the results.
                if app.post.pollVoteOpened == postId {
                    app.post.pollVoteOpened = nil
                    vm.refresh()
                }
                if initialPost == nil { initialPost = NavCache.get(postId) }
                dwell.post = thread?.post ?? initialPost
                if actions.post == nil { actions.post = initialPost }
            }
            .onDisappear {
                // A pushed profile or subreddit covers the thread: learn from what was read so far.
                dwell.pause()
                dwell.learn()
                savePosition()
            }
            .onChange(of: scenePhase) { _, phase in
                if phase == .active { dwell.resume() } else { dwell.pause() }
                if phase == .background { savePosition() }
            }
            .onChange(of: flat.count, initial: true) { _, _ in resumePosition() }
            .onChange(of: ui.fullPagePending) { _, _ in resumePosition() }
            .onChange(of: vm.revision) { _, _ in
                syncActions()
                // More comments came in (or one was edited) under a search: its matches again.
                if !query.isBlank { runSearch(query, keepPlace: true) }
            }
            // Hidden or blocked users changed (#453); Reddit's blocked list, once a run.
            .onChange(of: app.contentFilters.value) { _, _ in vm.refilter() }
            .task { await app.contentFilters.syncBlocked() }
            .onChange(of: revealId) { _, id in if let id { reveal(id) } }
            .onChange(of: flat.count, initial: true) { _, _ in
                guard let focusCommentId, !focusShown, flat.contains(where: { $0.fullname == "t1_\(focusCommentId)" }) else { return }
                focusShown = true
                revealId = "t1_\(focusCommentId)"
            }
            .task(id: thread.flatMap { !username.isEmpty && $0.post.author == username ? $0.post.subreddit : nil }) {
                if let post = thread?.post, !username.isEmpty, post.author == username {
                    ownPostFlairs = await app.repository.getLinkFlairs(post.subreddit)
                }
            }
    }

    private func syncActions() {
        actions.post = thread?.post ?? initialPost // New comment works while the comments load (#424)
        actions.flat = flat
        actions.translatedComments = Set(ui.commentTranslations.keys)
        actions.reveal = { revealId = $0 }
        dwell.post = thread?.post ?? initialPost
        // A post shared to "Summarize with Ilay": its summary opens once the thread loads.
        if summarizeOnOpen == postId, let thread {
            summarizeOnOpen = nil
            Task {
                await app.post.refreshAiKey()
                showSummarySheet(thread.post, allComments)
            }
        }
    }

    @ViewBuilder private var content: some View {
        if let error = ui.error, !ui.loading, thread == nil {
            ErrorView(message: "Could not load this post.\n\(friendlyError(error))") { vm.refresh() }
        } else {
            let position = app.settings.value.threadFabPosition
            ZStack(alignment: position == .left ? .bottomLeading : position == .middle ? .bottom : .bottomTrailing) {
                list.ignoresSafeArea()
                    // From the start, while the comments load (#424); the jumps come with them.
                    if let fabPost = thread?.post ?? initialPost {
                        let settings = app.settings.value
                        let opAuthor = fabPost.author
                        let hasOp = settings.threadJumpOp && !opAuthor.isEmpty && opAuthor != "[deleted]" && flat.contains { !$0.isMore && $0.author == opAuthor }
                        ThreadToolbar(
                            expanded: toolbarScroll.expanded,
                            position: position,
                            // Settings › New comments button off (#401): no "X new" stepper.
                            newCount: settings.threadJumpNew ? flat.lazy.filter { isNew($0) }.count : 0,
                            hasOp: hasOp,
                            hasMine: settings.threadJumpMine && !username.isEmpty && flat.contains { !$0.isMore && $0.author == username },
                            hasNext: settings.threadJumpNext && thread?.comments.isEmpty == false,
                            hasAi: aiKey != nil && thread != nil,
                            hasAsk: settings.threadAsk,
                            onPrevNew: { jumpNext(backwards: true, match: isNew) },
                            onNextNew: { jumpNext(match: isNew) },
                            onOp: { jumpNext { $0.author == opAuthor } },
                            onPrevOp: { jumpNext(backwards: true) { $0.author == opAuthor } },
                            onMine: { jumpNext { $0.author == username } },
                            onPrevMine: { jumpNext(backwards: true) { $0.author == username } },
                            onComment: { actions.replyToPost() },
                            onSummarize: { showSummarySheet(fabPost, allComments) },
                            onAsk: {
                                showAskSheet(fabPost, allComments) {
                                    vm.expandTo($0) // a cited comment may be inside a collapsed thread
                                    revealId = $0
                                }
                            },
                            onNext: { jumpNext { $0.depth == 0 } },
                            onPrev: prevTopLevel
                        )
                        // Out of the way while a finger scrolls (#210), not while a jump does.
                        .opacity(settings.threadButtonsHideOnScroll && toolbarScroll.userScrolling ? 0 : 1)
                        .allowsHitTesting(!(settings.threadButtonsHideOnScroll && toolbarScroll.userScrolling))
                        .animation(.easeOut(duration: 0.2), value: toolbarScroll.userScrolling)
                    }
                if focusCommentId != nil, !focusDismissed {
                    // Stays while you scroll; swipe it sideways to put it away (#264).
                    focusBanner
                        .modifier(SwipeAway { focusDismissed = true })
                        .padding(.top, 8)
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
                }
                if backNotice {
                    // At the top for a few seconds or until you scroll. It was a toast,
                    // which covered the thread's buttons at the bottom (#223).
                    HStack(spacing: 4) {
                        Text("Back where you left off").font(.subheadline.weight(.medium))
                        Button("Top") {
                            backNotice = false
                            handle.scrollToTop()
                        }
                        .font(.subheadline.weight(.semibold))
                    }
                    .padding(.leading, 16)
                    .padding(.trailing, 12)
                    .padding(.vertical, 10)
                    .glassEffect(.regular, in: .capsule)
                    .modifier(SwipeAway { backNotice = false })
                    .padding(.top, 8)
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
                    .transition(.opacity)
                    .task {
                        try? await Task.sleep(for: .seconds(4))
                        withAnimation { backNotice = false }
                    }
                    .onChange(of: toolbarScroll.userScrolling) { _, on in if on { withAnimation { backNotice = false } } }
                }
            }
        }
    }

    private var list: some View {
        CommentListView(
            content: ThreadListContent(
                revision: vm.revision,
                // The feed's picture and icon kept through the thread's load (no second load).
                post: thread.map { $0.post.keepingShown(initialPost) } ?? initialPost,
                fresh: thread != nil,
                thread: thread,
                hidden: vm.hiddenAuthors,
                loading: ui.loading,
                since: dwell.since,
                me: username,
                currentMatchId: currentMatchId,
                translation: PostHeaderTranslate(
                    targets: ui.translateTargets, shownIn: ui.translatedTo, busy: ui.translating,
                    onPick: { [vm] in vm.translateTo($0) }
                ),
                headerThread: headerThread,
                settings: app.settings.value
            ),
            handle: handle,
            actions: actions,
            header: headerModel,
            onRefresh: { [vm] in vm.refresh() },
            refreshing: ui.refreshing,
            extraTopInset: focusCommentId != nil ? 56 : 0,
            fabScroll: toolbarScroll
        )
    }

    @ToolbarContentBuilder private var toolbarItems: some ToolbarContent {
        // The title opens the community, as on a card (#322).
        // While searching, the field has the bar (#341).
        if !searching, let community = thread?.post.subreddit ?? (subreddit == "_" ? nil : subreddit), !community.isEmpty {
            ToolbarItem(placement: .principal) {
                let post = thread.map { $0.post.keepingShown(initialPost) } ?? initialPost
                Button {
                    app.navigator.openSubreddit(community)
                } label: {
                    HStack(spacing: 8) {
                        // Settings › Subreddit icons (#343): Hidden, the name alone.
                        let icons = app.settings.value
                        if post != nil, !icons.subredditIconsHidden {
                            LetterAvatar(name: community, size: 24, imageUrl: icons.subredditIcons ? post?.subredditIcon ?? headerModel.about?.iconUrl : nil)
                        }
                        Text(thread.map { subredditName($0.post.subredditPrefixed) } ?? subredditName(subreddit))
                            .font(.headline)
                            .foregroundStyle(.primary)
                            .lineLimit(1)
                    }
                }
                .buttonStyle(.plain)
                .accessibilityHint("Opens the community")
                // With the post shown, the community above its title moves up into the bar
                // as the page scrolls (#348), so the name isn't in both places at rest.
                .modifier(LiftedInIf(on: post != nil, model: headerModel))
            }
        }
        if !searching, let thread {
            // Sort and your post's Edit are by the post itself (#402), so a long community name
            // has room here; Sort is in ⋯'s sheet too, for when the post is scrolled away.
            ToolbarItem(placement: .topBarTrailing) {
                Button {
                    showPostActionsSheet(thread.post, onComment: { [actions] in actions.replyToPost() }, sort: (vm.currentSort, { [vm] in vm.changeSort($0) }))
                } label: {
                    Label("More", systemImage: "ellipsis")
                }
            }
        }
    }

    /// The header's sort and your post's Edit menu (#402).
    private var headerThread: PostHeaderThread {
        guard let thread else { return PostHeaderThread() }
        let own = !username.isEmpty && thread.post.author == username
        return PostHeaderThread(
            sort: vm.currentSort, onSort: { [vm] in vm.changeSort($0) },
            own: own, ownVersion: ownPostFlairs.count,
            ownItems: own ? AnyView(ownPostItems(thread.post)) : AnyView(EmptyView()),
            // Quote (#337): reply to the post with the selection quoted.
            onQuote: { [actions] text in
                let q = quoteForReply(text)
                if !q.isEmpty { actions.replyToPost(quote: q) }
            }
        )
    }

    /// Edit (posts with body text: self posts, and image or gallery posts that carry
    /// text too, #88), edit flair (where the sub has post flair) / delete for your own post.
    @ViewBuilder private func ownPostItems(_ post: Post) -> some View {
        if post.isSelf || !post.selftext.trimmed.isEmpty {
            Button {
                Task {
                    // The post's own text: `post` may be showing a translation, which Save would post over it.
                    if let text = await showEditSheet(post.fullname, initialText: vm.originalText(post.fullname) ?? post.selftext) { vm.applyEdit(post.fullname, text) }
                }
            } label: {
                Label("Edit", systemImage: "pencil")
            }
        }
        if !ownPostFlairs.isEmpty {
            Button {
                Task {
                    let flairs = ownPostFlairs
                    // Its template by text; one with your own words, or set by a mod, matches none (no check, not "No flair").
                    let current = post.linkFlairText.map { t in flairs.first { $0.text == t } ?? Flair(id: "", text: t) }
                    guard let pick = await pickLinkFlair(post.subreddit, flairs: flairs, current: current) else { return }
                    do {
                        try await app.repository.setPostFlair(post.subreddit, postFullname: post.fullname, flair: pick.flair)
                        vm.applyFlair(pick.flair)
                        app.navigator.showSnackbar(pick.flair == nil ? "Flair removed" : "Flair set")
                    } catch {
                        app.navigator.showActionError("change the flair", error)
                    }
                }
            } label: {
                Label("Edit flair", systemImage: "tag")
            }
        }
        Button(role: .destructive) {
            Task {
                guard await confirmDelete("post") else { return }
                do {
                    try await app.repository.deleteThing(post.fullname)
                    app.navigator.pop()
                } catch {
                    app.navigator.showActionError("delete", error)
                }
            }
        } label: {
            Label("Delete", systemImage: "trash")
        }
    }

    /// Single-comment view (from an inbox reply / permalink): "Show all" opens the whole
    /// thread. A capsule like "Back where you left off", not a full-width bar (#253).
    private var focusBanner: some View {
        HStack(spacing: 4) {
            Text("Viewing a single thread").font(.subheadline.weight(.medium)).lineLimit(1)
            Button("Show all") {
                let nav = app.navigator
                nav.pop()
                nav.push(.post(subreddit: subreddit, postId: postId))
            }
            .font(.subheadline.weight(.semibold))
        }
        .padding(.leading, 16)
        .padding(.trailing, 12)
        .padding(.vertical, 10)
        .glassEffect(.regular, in: .capsule)
    }

    /// After the bar's search field: the match count and ↑ ↓ (#341).
    @ViewBuilder private var searchAccessory: some View {
        if !query.isBlank {
            Text(verbatim: matchIds.isEmpty ? "0/0" : "\(matchPos + 1)/\(matchIds.count)")
                .font(.footnote.monospacedDigit())
                .foregroundStyle(.secondary)
                .fixedSize()
        }
        Button("Previous", systemImage: "chevron.up") { stepMatch(-1) }
            .labelStyle(.iconOnly)
            .frame(width: 32, height: 36)
            .disabled(matchIds.isEmpty)
        Button("Next", systemImage: "chevron.down") { stepMatch(1) }
            .labelStyle(.iconOnly)
            .frame(width: 32, height: 36)
            .disabled(matchIds.isEmpty)
    }

    private func isNew(_ c: Comment) -> Bool { isNewComment(c, since: dwell.since, me: username) }

    /// `expand`: stepping to a match opens its collapsed thread; typing doesn't (each letter would open another).
    private func scrollToMatch(expand: Bool) {
        if matchIds.isEmpty { return }
        let id = matchIds[matchPos]
        currentMatchId = id
        if flat.contains(where: { $0.fullname == id }) {
            // After the list has taken the highlight.
            Task { handle.scroll(to: id, fraction: 0.12) }
        } else if expand {
            // Inside a collapsed thread: opened, and gone to once its row is in the list.
            vm.expandTo(id)
            revealId = id
        }
    }

    /// `keepPlace`: the thread changed under a search: the match you're on stays, and nothing scrolls.
    private func runSearch(_ raw: String, keepPlace: Bool = false) {
        let q = raw.trimmed.lowercased()
        let m = q.isEmpty ? [] : allComments.filter { !$0.isMore && $0.body.lowercased().contains(q) }.map(\.fullname)
        if keepPlace {
            // Only when they changed: this runs on every change of the thread.
            if m == matchIds { return }
            matchIds = m
            matchPos = currentMatchId.flatMap(m.firstIndex(of:)) ?? 0
            if matchPos >= m.count || m[matchPos] != currentMatchId { currentMatchId = m.first }
            return
        }
        matchIds = m
        matchPos = 0
        currentMatchId = m.first
        if !m.isEmpty { scrollToMatch(expand: false) }
    }

    private func stepMatch(_ delta: Int) {
        if matchIds.isEmpty { return }
        // The match typing stopped on is inside a collapsed thread, never shown: this step opens it.
        if flat.contains(where: { $0.fullname == matchIds[matchPos] }) { matchPos = (matchPos + delta + matchIds.count) % matchIds.count }
        scrollToMatch(expand: true)
    }

    /// Scrolls to the next comment below the current top that passes [match],
    /// wrapping to the first (backwards: the one above, no wrap). False when there's none.
    @discardableResult private func jumpNext(backwards: Bool = false, match: (Comment) -> Bool) -> Bool {
        guard let target = jumpTarget(flat, topIndex: handle.topIndex, backwards: backwards, match: match), target - 1 < flat.count else { return false }
        handle.scroll(to: flat[target - 1].fullname)
        return true
    }

    /// The previous top-level comment; from the first one, the post itself (#322).
    private func prevTopLevel() {
        if !jumpNext(backwards: true, match: { $0.depth == 0 }) { handle.scrollToTop() }
    }

    private func reveal(_ id: String) {
        Task {
            // Wait for the row to appear in the list.
            for _ in 0..<20 where !flat.contains(where: { $0.fullname == id }) {
                try? await Task.sleep(for: .milliseconds(100))
            }
            guard flat.contains(where: { $0.fullname == id }) else {
                revealId = nil
                return
            }
            currentMatchId = id
            try? await Task.sleep(for: .milliseconds(50))
            handle.scroll(to: id, fraction: 0.25)
            try? await Task.sleep(for: .milliseconds(1800))
            if currentMatchId == id, !searching { currentMatchId = nil }
            revealId = nil
        }
    }
}

/// One row: [↑ N new ↓] [OP] [your comment] [summarize] [ask] [next top-level] [new comment].
/// The OP and your-comments buttons step forward on a tap and back on a long-press, as
/// does the next button (#126). When the row doesn't fit (the stepper showing), they
/// drop out first. Scrolling down folds it to the new-comment button, out of the way of
/// what you're reading; scrolling up brings the rest back. Settings place it left,
/// middle or right and turn the jump buttons off.
private struct ThreadToolbar: View {
    let expanded: Bool
    let position: ThreadFabPosition
    let newCount: Int
    let hasOp: Bool
    let hasMine: Bool
    let hasNext: Bool
    let hasAi: Bool
    let hasAsk: Bool
    let onPrevNew: () -> Void
    let onNextNew: () -> Void
    let onOp: () -> Void
    let onPrevOp: () -> Void
    let onMine: () -> Void
    let onPrevMine: () -> Void
    let onComment: () -> Void
    let onSummarize: () -> Void
    let onAsk: () -> Void
    let onNext: () -> Void
    let onPrev: () -> Void

    private let size: CGFloat = 48

    var body: some View {
        let anchor: UnitPoint = position == .left ? .leading : position == .middle ? .center : .trailing
        GlassEffectContainer(spacing: 10) {
            ViewThatFits(in: .horizontal) {
                row(jumps: true, anchor: anchor)
                row(jumps: false, anchor: anchor)
            }
        }
        .animation(.smooth(duration: 0.25), value: expanded)
        .padding(.horizontal, 16)
        .padding(.bottom, 8)
    }

    private func row(jumps: Bool, anchor: UnitPoint) -> some View {
        HStack(spacing: 8) {
            if expanded {
                Group {
                    if newCount > 0 { stepper }
                    if jumps || newCount == 0 {
                        if hasOp { stepButton("person.wave.2.fill", "OP's comments", onOp, back: onPrevOp) }
                        if hasMine { stepButton("person.fill", "Your comments", onMine, back: onPrevMine) }
                    }
                    if hasAi {
                        secondary("sparkles", "Summarize thread", onSummarize)
                        if hasAsk { secondary("bubble.left.and.text.bubble.right", "Ask about this thread", onAsk) }
                    }
                    if hasNext {
                        // Its partner (#322): the previous top-level comment, or from the first, the post.
                        secondary("chevron.up", "Previous top-level comment", onPrev)
                        nextButton
                    }
                }
                .transition(.scale(scale: 0.6, anchor: anchor).combined(with: .opacity))
            }
            newComment
        }
        .fixedSize()
    }

    private func secondary(_ symbol: String, _ label: String, _ action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(systemName: symbol).frame(width: size, height: size)
        }
        .buttonStyle(.plain)
        .glassEffect(.regular.interactive(), in: .circle)
        .accessibilityLabel(label)
    }

    /// Tap: the next one; long-press: the previous one.
    private func stepButton(_ symbol: String, _ label: String, _ forward: @escaping () -> Void, back: @escaping () -> Void) -> some View {
        Image(systemName: symbol)
            .frame(width: size, height: size)
            .contentShape(.circle)
            .onTapGesture(perform: forward)
            .onLongPressGesture {
                UIImpactFeedbackGenerator(style: .medium).impactOccurred()
                back()
            }
            .glassEffect(.regular.interactive(), in: .circle)
            .accessibilityElement()
            .accessibilityLabel(label)
            .accessibilityAddTraits(.isButton)
            .accessibilityAction { forward() }
            .accessibilityAction(named: "Previous") { back() }
    }

    /// The new-comments stepper, on its own segment.
    private var stepper: some View {
        HStack(spacing: 0) {
            Button(action: onPrevNew) {
                Image(systemName: "chevron.up").frame(width: 36, height: size).contentShape(.rect)
            }
            .accessibilityLabel("Previous new comment")
            Text(verbatim: "\(newCount) new").font(.caption.bold()).lineLimit(1).fixedSize()
            Button(action: onNextNew) {
                Image(systemName: "chevron.down").frame(width: 36, height: size).contentShape(.rect)
            }
            .accessibilityLabel("Next new comment")
        }
        .buttonStyle(.plain)
        .glassEffect(.regular.interactive(), in: .capsule)
    }

    /// Next top-level comment; long-press for the previous one.
    private var nextButton: some View {
        Image(systemName: "chevron.down")
            .fontWeight(.semibold)
            .frame(width: size, height: size)
            .contentShape(.circle)
            .onTapGesture(perform: onNext)
            .onLongPressGesture {
                UIImpactFeedbackGenerator(style: .medium).impactOccurred()
                onPrev()
            }
            .glassEffect(.regular.interactive(), in: .circle)
            .accessibilityElement()
            .accessibilityLabel("Next top-level comment")
            .accessibilityAddTraits(.isButton)
            .accessibilityAction { onNext() }
            .accessibilityAction(named: "Previous top-level comment") { onPrev() }
    }

    private var newComment: some View {
        Button(action: onComment) {
            Image(systemName: "plus.bubble.fill").frame(width: 34, height: 34)
        }
        .buttonStyle(.glassProminent)
        .buttonBorderShape(.circle)
        .accessibilityLabel("New comment")
    }
}

/// A floating capsule follows a sideways swipe and, swiped far or fast enough, goes (#264).
/// The drag is gesture state, so a swipe the system cancels (a scroll taking over) still
/// springs back, as does one let go short of dismissing (#269).
private struct SwipeAway: ViewModifier {
    let onDismiss: () -> Void
    @GestureState(resetTransaction: Transaction(animation: .easeOut(duration: 0.2))) private var drag: CGFloat = 0
    @State private var gone: CGFloat = 0

    func body(content: Content) -> some View {
        let x = drag + gone
        content
            .offset(x: x)
            .opacity(1 - min(abs(x) / 192, 1))
            .gesture(
                DragGesture(minimumDistance: 12)
                    .updating($drag) { g, state, _ in state = g.translation.width }
                    .onEnded { g in
                        guard abs(g.translation.width) > 96 || abs(g.predictedEndTranslation.width) > 300 else { return }
                        withAnimation(.easeOut(duration: 0.2)) { gone = g.translation.width < 0 ? -400 : 400 }
                        onDismiss()
                    }
            )
    }
}
