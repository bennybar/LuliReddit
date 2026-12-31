import SwiftUI

/// Translate's state on the post header.
struct PostHeaderTranslate: Equatable {
    var targets: [String] = []
    var shownIn: String? = nil
    var busy = false
    @EquatableIgnored var onPick: (String?) -> Void = { _ in }
}

/// The thread's comment sort and your own post's Edit menu, in the header (#402): they
/// were in the bar, which a long community name needs.
struct PostHeaderThread: Equatable {
    var sort: String? = nil
    @EquatableIgnored var onSort: (String) -> Void = { _ in }
    var own = false
    /// Bumped when [ownItems] changes (its flairs arrive).
    var ownVersion = 0
    @EquatableIgnored var ownItems: AnyView = AnyView(EmptyView())
    /// The post page's reply-to-the-post with selected text quoted (#337).
    @EquatableIgnored var onQuote: ((String) -> Void)? = nil
}

@propertyWrapper struct EquatableIgnored<Value>: Equatable {
    var wrappedValue: Value
    static func == (lhs: Self, rhs: Self) -> Bool { true }
}

/// What the header keeps across cell reuse: the subreddit's about (its icon and
/// membership), fetched once the thread is in.
@MainActor @Observable final class PostHeaderModel {
    var about: Subreddit?
    var joinedOverride: Bool?
    /// How far the community line above the title has gone up into the bar (#348): 0 at
    /// rest, 1 once it's scrolled under the bar (set by the thread's list as it scrolls).
    var lift: CGFloat = 0
    @ObservationIgnored private var requested = false

    func load(_ subreddit: String) async {
        if requested { return }
        requested = true
        about = try? await app.repository.getSubredditAbout(subreddit)
    }
}

/// The header's copy of the community (#348): fades, rises and (`shrink`) gets smaller as
/// the bar's comes in. Only this modifier redraws as the page scrolls, not the header.
struct LiftedAway: ViewModifier {
    let model: PostHeaderModel
    var shrink: CGFloat = 0

    func body(content: Content) -> some View {
        let p = model.lift
        content
            .scaleEffect(1 - shrink * p, anchor: .leading)
            .offset(y: -10 * p)
            .opacity(1 - p)
    }
}

/// The bar's copy of the community (#348): nothing at rest, then rising and growing into
/// place as the header's goes up.
struct LiftedIn: ViewModifier {
    let model: PostHeaderModel

    func body(content: Content) -> some View {
        let p = model.lift
        content
            .scaleEffect(0.85 + 0.15 * p, anchor: .center)
            .offset(y: (1 - p) * 12)
            .opacity(p)
            .allowsHitTesting(p > 0.5)
    }
}

/// `LiftedIn` when there's a header to come from (no post yet: the plain title).
struct LiftedInIf: ViewModifier {
    let on: Bool
    let model: PostHeaderModel

    func body(content: Content) -> some View {
        if on { content.modifier(LiftedIn(model: model)) } else { content }
    }
}

/// The post itself. [fresh]: the post as just fetched with its comments; false for
/// the feed's copy shown while loading, which can be stale.
struct PostHeaderView: View {
    @State private var fullAge = false
    let listed: Post
    /// A crosspost whose original the thread left out fills in once it's fetched.
    private var post: Post { app.repository.crossposts.merged(listed) }
    let fresh: Bool
    let translate: PostHeaderTranslate
    let model: PostHeaderModel
    var thread = PostHeaderThread()

    @Environment(\.voteColors) private var votes
    @Environment(\.layoutDirection) private var direction
    @Environment(\.displayScale) private var displayScale
    private var nav: AppNavigator { app.navigator }

    var body: some View {
        // The shared state a feed card shows too.
        let o = app.postOverrides.state[post.id]
        let likes = o != nil ? o!.likes : post.likes
        let score = o?.score ?? post.score
        let saved = o?.saved ?? post.saved
        let numComments = o?.numComments ?? post.numComments

        VStack(alignment: .leading, spacing: 0) {
            community
            PostTitleText(title: post.title)
                .padding(.top, 14)
            // Settings › Post flair off (#359): none on the post page either.
            if let flair = post.linkFlair, app.settings.value.postFlairs { FlairChip(flair: flair).padding(.top, 8) }
            if let from = post.crosspostFrom {
                // A tap opens the original post and its comments (#100).
                Button {
                    if let id = post.crosspostId { nav.push(.post(subreddit: from, postId: id)) }
                } label: {
                    Label("Crossposted from \(crosspostSource(from, prefix: app.settings.value.subredditPrefix))", systemImage: "repeat")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
                .buttonStyle(.plain)
                .disabled(post.crosspostId == nil)
                .accessibilityHint("Opens the original post")
                .padding(.top, 8)
            }
            ReminderLine(post: post)
            PostMediaView(post: post).padding(.top, 12)
            PollOptionsView(post: post)
            // Gallery/image/link posts can carry a body too: show it whenever
            // there's selftext, not only for pure self-posts.
            // Quote: none when signed out.
            PostBodyView(post: post, onQuote: app.session.username.isEmpty ? nil : thread.onQuote).padding(.top, post.type == .selfPost ? 10 : 0)
            actionRow(score: score, likes: likes, saved: saved, numComments: numComments)
                .padding(.top, 12)
            Text("\(compactNumber(numComments)) comments")
                .font(.headline)
                .padding(.top, 16)
                .padding(.bottom, 10)
            // Contest mode (#204): why the order looks random and the scores are missing.
            if post.contestMode {
                Label {
                    VStack(alignment: .leading, spacing: 2) {
                        Text("Contest mode is on").font(.subheadline.weight(.semibold))
                        Text("Comments are in random order, and their scores are hidden from everyone but the moderators")
                            .font(.footnote).foregroundStyle(.secondary)
                    }
                } icon: {
                    Image(systemName: "trophy").foregroundStyle(.tint)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(12)
                .background(Color(.secondarySystemGroupedBackground), in: .rect(cornerRadius: 14))
                .padding(.bottom, 10)
            }
        }
        .padding(.horizontal, 12)
        .padding(.top, 4)
        .background { voteGlow(likes) }
        .task(id: fresh) {
            // Icon + membership come from the subreddit's about (fetched once the
            // thread is in; the feed's copy shown while loading skips it).
            if fresh { await model.load(post.subreddit) }
        }
    }

    /// Settings → Mark what you voted on: the comments' glow on the post too (#141), from
    /// its top corner on the end side, fading in from the top so it has no edge under the bar.
    @ViewBuilder private func voteGlow(_ likes: Bool?) -> some View {
        let s = app.settings.value
        if s.voteEdge, s.voteGlow, let likes {
            let c = likes ? votes.up : votes.down
            GeometryReader { g in
                let r = max(min(g.size.height, g.size.width * 0.9), 1)
                RadialGradient(stops: [.init(color: c.opacity(0.34), location: 0), .init(color: c.opacity(0.10), location: 0.45), .init(color: c.opacity(0), location: 1)],
                               center: direction == .rightToLeft ? .topLeading : .topTrailing, startRadius: 0, endRadius: r)
                    .mask {
                        LinearGradient(stops: [.init(color: .clear, location: 0), .init(color: .black, location: min(32 / max(g.size.height, 1), 1))],
                                       startPoint: .top, endPoint: .bottom)
                    }
            }
            .allowsHitTesting(false)
            .transition(.opacity)
        }
    }

    private var community: some View {
        HStack(spacing: 12) {
            // Settings › Subreddit icons: Letter keeps the circle, Hidden drops it (#343).
            let icons = app.settings.value
            if !icons.subredditIconsHidden {
                Button {
                    nav.openSubreddit(post.subreddit)
                } label: {
                    LetterAvatar(name: post.subreddit, size: 40, imageUrl: icons.subredditIcons ? post.subredditIcon ?? model.about?.iconUrl : nil)
                        // It goes up into the bar as the page scrolls (#348); the poster's
                        // picture on it stays with the post.
                        .modifier(LiftedAway(model: model, shrink: 0.35))
                        // The poster's picture on the community's, as on the cards (#306).
                        .overlay(alignment: .bottomTrailing) {
                            if icons.postAvatars {
                                PosterBadge(post: post, size: 18, pixels: Int(18 * displayScale), ring: Color(.systemBackground))
                                    .offset(x: 3, y: 3)
                            }
                        }
                }
                .buttonStyle(.plain)
                .accessibilityLabel(post.subredditPrefixed)
            }
            VStack(alignment: .leading, spacing: 1) {
                Button {
                    nav.openSubreddit(post.subreddit)
                } label: {
                    Text(verbatim: subredditName(post.subredditPrefixed.nilIfEmpty ?? post.subreddit, prefix: app.settings.value.subredditPrefix))
                        // The bar's weight (.headline), so it doesn't change as it goes up (#417).
                        .font(.subheadline.weight(.semibold))
                        .lineLimit(1)
                }
                .buttonStyle(.plain)
                .modifier(LiftedAway(model: model))
                HStack(spacing: 6) {
                    Button {
                        nav.openUser(post.author)
                    } label: {
                        Text(verbatim: userName(post.author, prefix: app.settings.value.subredditPrefix)).userPill(post.author)
                            .font(.caption)
                            .foregroundStyle(.secondary)
                            .lineLimit(1)
                    }
                    .buttonStyle(.plain)
                    // A tap shows the full date and time, another the age again (#557).
                    Button { fullAge.toggle() } label: {
                        Text(verbatim: "· \(fullAge ? fullDate(post.createdUtc) : timeAgo(post.createdUtc))")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                            .lineLimit(1)
                    }
                    .buttonStyle(.plain)
                    .accessibilityHint(fullAge ? "Shows the age" : "Shows the date")
                    .layoutPriority(1)
                    if let flair = post.authorFlair, app.settings.value.userFlairsPosts { FlairChip(flair: flair) }
                }
            }
            Spacer(minLength: 0)
            joinButton
            editButton
        }
    }

    /// Join's state, when its button shows.
    private var joinShown: Bool? {
        // Until the about answers, the subscriptions already loaded say it: Join showed only
        // with the comments, popping in beside the name (#424).
        let known = app.repository.loadedSubscriptions.map { $0.contains { $0.name.caseInsensitiveCompare(post.subreddit) == .orderedSame } }
        let joined = model.joinedOverride ?? model.about?.userIsSubscriber ?? known
        return !app.session.username.isEmpty && app.settings.value.postJoinButton ? joined : nil
    }

    /// Your post's Edit, Edit flair and Delete (#402), joined to Join like the vote buttons;
    /// round on its own.
    @ViewBuilder private var editButton: some View {
        if thread.own {
            let lead: CGFloat = joinShown != nil ? 6 : 20
            let shape = UnevenRoundedRectangle(topLeadingRadius: lead, bottomLeadingRadius: lead, bottomTrailingRadius: 20, topTrailingRadius: 20)
            Menu {
                thread.ownItems
            } label: {
                Image(systemName: "pencil")
                    .font(.body.weight(.semibold))
                    .frame(width: 40, height: 40)
                    .foregroundStyle(.secondary)
                    .background(Color(.tertiarySystemFill), in: shape)
                    .contentShape(shape)
            }
            .buttonStyle(.plain)
            .padding(.leading, joinShown != nil ? 3 : 0)
            .accessibilityLabel("Edit or delete")
        }
    }

    @ViewBuilder private var joinButton: some View {
        if let joined = joinShown {
            // + to join, ✓ to leave, as on the community page (#277, #306); hidden with
            // Settings › Posts & comments › Join button on posts (#383).
            let label = subredditName(post.subredditPrefixed.nilIfEmpty ?? "r/\(post.subreddit)")
            Button {
                let next = !joined
                model.joinedOverride = next
                Task {
                    do {
                        try await app.repository.setSubscribed(post.subreddit, subscribe: next)
                        SubscriptionsViewModel.shared.changed()
                        // One tap leaves, so leaving can be undone (#383).
                        if !next {
                            nav.showSnackbar("Left \(label)", actionLabel: "Undo") {
                                model.joinedOverride = true
                                Task {
                                    do {
                                        try await app.repository.setSubscribed(post.subreddit, subscribe: true)
                                        SubscriptionsViewModel.shared.changed()
                                    } catch {
                                        model.joinedOverride = false
                                        nav.showActionError("join", error)
                                    }
                                }
                            }
                        }
                    } catch {
                        model.joinedOverride = !next
                        nav.showActionError(next ? "join" : "leave", error)
                    }
                }
            } label: {
                Image(systemName: joined ? "checkmark" : "plus")
                    .font(.body.weight(.semibold))
                    .contentTransition(.symbolEffect(.replace))
                    .frame(width: 40, height: 40)
                    .foregroundStyle(joined ? Color.secondary : Color.white)
                    // Joined to Edit on your own post (#402): its inner corners round out once
                    // you're in, as a voted segment's do.
                    .background(joined ? AnyShapeStyle(Color(.tertiarySystemFill)) : AnyShapeStyle(IlayTheme.accent), in: joinShape(joined))
                    .animation(.snappy, value: joined)
            }
            .buttonStyle(.plain)
            .accessibilityLabel(joined ? "Leave \(label)" : "Join \(label)")
            .accessibilityAddTraits(joined ? .isSelected : [])
        }
    }

    private func joinShape(_ joined: Bool) -> UnevenRoundedRectangle {
        let trailing: CGFloat = thread.own && !joined ? 6 : 20
        return UnevenRoundedRectangle(topLeadingRadius: 20, bottomLeadingRadius: 20, bottomTrailingRadius: trailing, topTrailingRadius: trailing)
    }

    private func actionRow(score: Int, likes: Bool?, saved: Bool, numComments: Int) -> some View {
        let up = likes == true, down = likes == false
        return HStack(spacing: 0) {
            HStack(spacing: 3) {
                segment("arrow.up", value: compactNumber(score), valueTint: down ? votes.down : nil, label: "Upvote", on: up, tint: votes.up, leading: 20, trailing: 6) { vote(1) }
                segment("arrow.down", label: "Downvote", on: down, tint: votes.down, leading: 6, trailing: 20) { vote(-1) }
            }
            // The count, and the comments' sort joined to it like the vote buttons (#402):
            // it was in the bar. The count itself does nothing.
            HStack(spacing: 3) {
                let countEnd: CGFloat = thread.sort != nil ? 6 : 20
                HStack(spacing: 6) {
                    Image(systemName: "bubble.left")
                    Text(verbatim: compactNumber(numComments)).monospacedDigit()
                }
                .font(.subheadline.weight(.medium))
                .padding(.horizontal, 13)
                .frame(height: 40)
                .glassEffect(.regular, in: UnevenRoundedRectangle(topLeadingRadius: 20, bottomLeadingRadius: 20, bottomTrailingRadius: countEnd, topTrailingRadius: countEnd))
                .accessibilityElement(children: .ignore)
                .accessibilityLabel("\(compactNumber(numComments)) comments")
                if let sort = thread.sort {
                    let shape = UnevenRoundedRectangle(topLeadingRadius: 6, bottomLeadingRadius: 6, bottomTrailingRadius: 20, topTrailingRadius: 20)
                    PickOneMenu(options: COMMENT_SORTS.map { (key: $0.id, label: $0.label) }, selected: sort, onPick: thread.onSort) {
                        Image(systemName: "arrow.up.arrow.down")
                            .font(.subheadline.weight(.medium))
                            .frame(width: 44, height: 40)
                            .glassEffect(.regular.interactive(), in: shape)
                            .contentShape(shape)
                    }
                    .accessibilityLabel("Sort comments")
                }
            }
            .padding(.leading, 8)
            Spacer(minLength: 0)
            if !translate.targets.isEmpty {
                TranslateButton(targets: translate.targets, shownIn: translate.shownIn, busy: translate.busy, onPick: translate.onPick)
                    .frame(width: 40, height: 40)
                    .glassEffect(.regular.interactive(), in: .circle)
            }
            Button {
                app.forYou.forYouLearner.share(post)
                nav.share("https://reddit.com\(post.permalink)", subject: post.title)
            } label: {
                Image(systemName: "square.and.arrow.up").frame(width: 40, height: 40).glassEffect(.regular.interactive(), in: .circle).contentShape(.circle)
            }
            .foregroundStyle(.secondary)
            .padding(.leading, 6)
            .accessibilityLabel("Share")
            Button {
                toggleSave()
            } label: {
                Image(systemName: saved ? "bookmark.fill" : "bookmark")
                    .contentTransition(.symbolEffect(.replace))
                    .frame(width: 40, height: 40)
                    .glassEffect(.regular.interactive(), in: .circle)
                    .contentShape(.circle)
            }
            .foregroundStyle(saved ? AnyShapeStyle(.tint) : AnyShapeStyle(.secondary))
            .padding(.leading, 6)
            .accessibilityLabel(saved ? "Unsave" : "Save")
        }
        .buttonStyle(.plain)
    }

    /// One piece of a connected button group: 40 tall, outer corners round, inner 6, 3
    /// apart, in glass. A vote tints it with its colour.
    private func segment(
        _ symbol: String, value: String? = nil, valueTint: Color? = nil, label: String, on: Bool, tint: Color,
        leading: CGFloat, trailing: CGFloat, action: @escaping () -> Void
    ) -> some View {
        let shape = UnevenRoundedRectangle(topLeadingRadius: leading, bottomLeadingRadius: leading, bottomTrailingRadius: trailing, topTrailingRadius: trailing)
        return Button(action: action) {
            HStack(spacing: 6) {
                // No pop on a vote (#141); the arrow stretches when cast (#515). One header,
                // never reused for another post, so the vote itself is the trigger.
                Image(systemName: symbol)
                    .voteStretch(trigger: on ? 1 : 0, on: on, vote: symbol == "arrow.up" ? 1 : -1)
                if let value { Text(verbatim: value).monospacedDigit().foregroundStyle(valueTint ?? (on ? tint : .primary)) }
            }
            .font(.subheadline.weight(.medium))
            .foregroundStyle(on ? tint : .primary)
            .padding(.horizontal, 13)
            .frame(height: 40)
            .glassEffect(on ? .regular.tint(tint.opacity(0.35)).interactive() : .regular.interactive(), in: shape)
            .contentShape(shape)
        }
        .accessibilityLabel(label)
        .accessibilityValue(value ?? "")
        .accessibilityAddTraits(on ? .isSelected : [])
    }

    private func vote(_ dir: Int) {
        let o = app.postOverrides
        let current = PostOverrides.dirOf(o.effective(post).likes)
        let target = current == dir ? 0 : dir
        o.setVote(post, targetDir: target)
        // Same learning as a vote on the card.
        app.forYou.forYouLearner.vote(post, from: current, to: target)
        Task {
            do {
                try await app.repository.vote(post.fullname, dir: target)
            } catch {
                app.forYou.forYouLearner.vote(post, from: target, to: current)
                o.setVote(post, targetDir: current)
                nav.showActionError("vote", error)
            }
        }
    }

    private func toggleSave() {
        let o = app.postOverrides
        let next = !o.effective(post).saved
        o.setSaved(post, saved: next)
        app.forYou.forYouLearner.save(post, saved: next)
        if next { PostReminders.offer(post) } else { PostReminders.cancel(post.id) }
        Task {
            do {
                try await app.repository.setSaved(post.fullname, saved: next)
            } catch {
                o.setSaved(post, saved: !next)
                app.forYou.forYouLearner.save(post, saved: !next)
                nav.showActionError(next ? "save" : "unsave", error)
            }
        }
    }
}

@MainActor private func openMedia(_ p: Post) {
    let nav = app.navigator
    switch p.type {
    case .image: nav.openImage(p.previewUrl ?? p.url, title: p.title)
    case .gif:
        if let mp4 = p.gifMp4Url {
            nav.openVideo(mp4, title: p.title, downloadUrl: mp4, externalUrl: p.url, gif: true)
        } else {
            nav.openImage(p.url, title: p.title)
        }
    case .gallery: nav.openGallery(p.gallery, title: p.title)
    case .video: nav.openPostVideo(p)
    // A link to a Reddit post (e.g. a crosspost whose original didn't load) opens in Ilay.
    // A share link (`Post.shareLink`) whose original didn't load is resolved on tap.
    case .link:
        if p.shareLink { nav.openLink(p.url) } else if let route = redditPostRoute(p.url) { nav.push(route) } else { nav.openInBrowser(p.url) }
    case .selfPost: break
    }
}

private struct PostMediaView: View {
    let post: Post

    var body: some View {
        let p = post
        let nsfw = blursNsfw(p)
        let blur = nsfw || p.spoiler
        let label = nsfw ? "NSFW" : "Spoiler"
        // Settings › Corner roundness (#283), as in the feed.
        let factor = app.settings.value.cornerRoundness.factor
        let radius = scaleCorner(16, factor)
        // The picture its card showed (still in memory, at the card's size), drawn while
        // the post's own loads: no blank and no visible second load. A Home card's is at
        // another URL than the post's, so it's never the same cache entry.
        let standIn: URL? = {
            guard let shown: Post = NavCache.get(p.id) else { return nil }
            let urls = [shown.previewMedUrl, shown.previewUrl, shown.gallery.first?.url, shown.type == .image || shown.type == .gif ? shown.url : nil]
            return urls.lazy.compactMap { $0.flatMap(URL.init(string:)) }.first { ImageLoader.shared.cachedAnySize(url: $0) != nil }
        }()
        if p.type == .selfPost {
            EmptyView()
        } else if p.type == .gallery, !p.gallery.isEmpty {
            // A spoiler / NSFW gallery covers each image, so it still swipes (#165).
            Group {
                // Settings › Appearance › Gallery carousel, as on the cards (#427).
                if p.gallery.count > 1 && app.settings.value.feedGalleryCarousel {
                    GalleryM3Carousel(images: p.gallery, title: p.title, cover: blur ? label : nil, revealKey: p.id, placeholder: standIn, radius: scaleCorner(28, factor))
                } else {
                    GalleryCarousel(images: p.gallery, title: p.title, radius: radius, cover: blur ? label : nil, revealKey: p.id, placeholder: standIn)
                }
            }
            .padding(.bottom, 12)
        } else if p.type == .link {
            // The link's own picture (a news article's), as its card in the list has it (#130).
            if let preview = p.previewUrl {
                let aspect: CGFloat = {
                    guard let w = p.previewWidth, let h = p.previewHeight, h > 0 else { return 16.0 / 9.0 }
                    return min(max(CGFloat(w) / CGFloat(h), 0.5), 2)
                }()
                NsfwBlur(blur: blur, blurredImageUrl: p.blurredPreviewUrl, label: label, id: p.id, radius: radius) {
                    Button {
                        openMedia(p)
                    } label: {
                        ZStack {
                            Color(.secondarySystemFill)
                            RemoteImage(url: URL(string: preview)) { StandInImage(url: standIn) }
                        }
                        .aspectRatio(aspect, contentMode: .fit)
                        .clipShape(.rect(cornerRadius: radius))
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel("Open link")
                }
                .padding(.bottom, 8)
            }
            Button {
                openMedia(p)
            } label: {
                let inApp = redditLinkLabel(p, prefix: app.settings.value.subredditPrefix)
                Label(inApp ?? p.domain, systemImage: inApp == nil ? "arrow.up.right.square" : "link").lineLimit(1)
            }
            .buttonStyle(.bordered)
            .buttonBorderShape(.capsule)
            .padding(.bottom, 12)
        } else {
            let url = p.previewUrl ?? (p.type == .image || p.type == .gif ? p.url : nil) ?? p.gallery.first?.url
            let aspect: CGFloat = {
                guard let w = p.previewWidth, let h = p.previewHeight, h > 0 else { return 16.0 / 9.0 }
                return min(max(CGFloat(w) / CGFloat(h), 0.5), 2)
            }()
            if let clip = inlineClip(p), !blur || RevealedMedia.shared.contains(p.id), autoplayNow(app.settings.value) {
                // A GIF moves here as in the feed, through Reddit's mp4 of it, instead of
                // one still frame (#323), and a video plays as in the feed (#418), under
                // Settings › Autoplay; a spoiler or NSFW one once revealed.
                Color.clear
                    .aspectRatio(aspect, contentMode: .fit)
                    .overlay {
                        GeometryReader { g in
                            InlineVideo(url: clip, height: g.size.height, poster: url, page: p.url, silent: p.type == .gif) { openMedia(p) }
                        }
                    }
                    .clipShape(.rect(cornerRadius: radius))
                    // The full-screen player grows out of it and back, as a picture does (#326).
                    .zoomSource()
                    .padding(.bottom, 12)
            } else {
            NsfwBlur(blur: blur, blurredImageUrl: p.blurredPreviewUrl, label: label, id: p.id, radius: radius) {
                Button {
                    openMedia(p)
                } label: {
                    ZStack {
                        Color(.secondarySystemFill)
                        if let url { RemoteImage(url: URL(string: url), animated: p.type == .gif) { StandInImage(url: standIn) } }
                        if p.type == .video {
                            Image(systemName: "play.fill")
                                .font(.system(size: 30))
                                .foregroundStyle(.white)
                                .padding(16)
                                .background(.black.opacity(0.54), in: .circle)
                                .accessibilityLabel("Play")
                        }
                    }
                    .aspectRatio(aspect, contentMode: .fit)
                    .clipShape(.rect(cornerRadius: radius))
                    .zoomSource()
                }
                .buttonStyle(.plain)
            }
            .padding(.bottom, 12)
            }
        }
    }
}

/// A poll's options, with results once Reddit shows them. Reddit's API can't vote in
/// polls: with the website sign-in, "Vote on Reddit" opens the post signed in (the
/// thread refreshes its results when you come back).
struct PollOptionsView: View {
    let post: Post
    @State private var webSignIn = false

    var body: some View {
        let p = post
        if !p.pollOptions.isEmpty {
            let total = p.pollVotes.reduce(0, +)
            VStack(alignment: .leading, spacing: 2) {
                ForEach(Array(p.pollOptions.enumerated()), id: \.offset) { i, option in
                    let votes = i < p.pollVotes.count ? p.pollVotes[i] : nil
                    let chosen = p.pollChoice == i
                    let share = votes != nil && total > 0 ? Double(votes!) / Double(total) : 0
                    HStack {
                        Text(verbatim: option).fontWeight(chosen ? .bold : nil)
                        Spacer()
                        if votes != nil {
                            Text(verbatim: "\(Int((share * 100).rounded()))%").font(.footnote).foregroundStyle(.secondary)
                        }
                    }
                    .padding(.horizontal, 14)
                    .padding(.vertical, 12)
                    .background(alignment: .leading) {
                        if votes != nil {
                            GeometryReader { geo in
                                Rectangle()
                                    .fill(chosen ? AnyShapeStyle(.tint.opacity(0.3)) : AnyShapeStyle(Color(.tertiarySystemFill)))
                                    .frame(width: geo.size.width * share)
                            }
                        }
                    }
                    .background(Color(.secondarySystemFill))
                }
            }
            .clipShape(.rect(cornerRadius: 16))
            .padding(.bottom, 6)
            Group {
                if p.pollChoice != nil {
                    Text("You voted · \(compactNumber(total)) votes")
                } else if !p.pollVotes.isEmpty {
                    Text("\(compactNumber(total)) votes")
                } else if webSignIn {
                    Button("Vote on Reddit") {
                        app.post.pollVoteOpened = p.id
                        app.navigator.push(.redditWeb(url: "https://www.reddit.com\(p.permalink)", title: "Vote in poll"))
                    }
                    .font(.subheadline)
                } else {
                    // Reddit's API can't vote in polls: its site can (#222).
                    Button("Vote on reddit.com") { app.navigator.openInBrowser("https://www.reddit.com\(p.permalink)") }
                        .font(.subheadline)
                }
            }
            .font(.caption)
            .foregroundStyle(.secondary)
            .padding(.bottom, 8)
            .task { webSignIn = await app.secureStore.authMode() == "web" }
        }
    }
}

/// A post's text with the images / GIFs / videos in it shown inline (uploaded ones via
/// `media_metadata`, and linked i.redd.it / preview.redd.it / v.redd.it / imgur …),
/// as comments do: they used to show as bare links.
private struct PostBodyView: View {
    let post: Post
    let onQuote: ((String) -> Void)?
    /// A spoiler's text stays covered until tapped (#204), as on reddit.com.
    @State private var shown = false

    var body: some View {
        if !post.selftext.isEmpty, post.spoiler, !shown {
            SpoilerTextCover { shown = true }
        } else if !post.selftext.isEmpty {
            VStack(alignment: .leading, spacing: 8) {
                ForEach(Array(bodySegments(post.selftext, post.bodyMedia, CommentBody.maxPostMedia).enumerated()), id: \.offset) { _, segment in
                    switch segment {
                    case .text(let markdown): RedditMarkdown(text: markdown, media: post.bodyMedia, selectable: true, onQuote: onQuote)
                    case .media(let uri): CommentMediaView(uri: uri)
                    }
                }
            }
            .textSize(app: app.settings.value.textScale, kind: app.settings.value.postTextScale)
        }
    }
}

/// Translate: with one language to offer, a toggle (it / the original);
/// with two (the phone's and Settings → Second language), a menu.
struct TranslateButton: View {
    let targets: [String]
    let shownIn: String?
    let busy: Bool
    let onPick: (String?) -> Void

    var body: some View {
        Group {
            if busy {
                ProgressView().controlSize(.small)
            } else if targets.count > 1 {
                Menu {
                    ForEach(targets, id: \.self) { t in
                        Button {
                            onPick(t)
                        } label: {
                            if t == shownIn {
                                Label("Translate to \(Translate.languageName(t))", systemImage: "checkmark")
                            } else {
                                Text("Translate to \(Translate.languageName(t))")
                            }
                        }
                    }
                    if shownIn != nil {
                        Button("Show original") { onPick(nil) }
                    }
                } label: { icon }
            } else {
                Button {
                    onPick(shownIn != nil ? nil : targets.first)
                } label: { icon }
            }
        }
        .buttonStyle(.plain)
    }

    private var icon: some View {
        Image(systemName: "translate")
            .foregroundStyle(shownIn != nil ? AnyShapeStyle(.tint) : AnyShapeStyle(.secondary))
            .frame(width: 40, height: 40)
            .contentShape(.rect)
            .accessibilityLabel(shownIn != nil ? "Show original" : "Translate")
    }
}

/// The post's title at Settings' Post titles size (#234): its own view, so its 24pt grows
/// with the step that size sets.
private struct PostTitleText: View {
    let title: String
    @ScaledMetric(relativeTo: .title2) private var titleSize: CGFloat = 24

    var body: some View {
        Text(verbatim: title)
            // Settings › Post page title (#342), on top of Post titles.
            .font(.system(size: titleSize * app.settings.value.postPageTitleTextScale))
            .titleWeight(app.settings.value.postTitleWeight)
            .tracking(-0.24)
            .fixedSize(horizontal: false, vertical: true)
            .textSize(app: app.settings.value.textScale, kind: app.settings.value.titleTextScale)
    }
}
