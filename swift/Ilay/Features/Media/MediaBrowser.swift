import AVFoundation
import SwiftUI

/// The media posts of a feed for the media browser (#103), in the feed's order and with
/// its filters (it's given the posts the list shows), opening on the first one at or below
/// the post at the top of the screen. New pages only add to it: posts it already knows are
/// never shown twice, and posts the list drops meanwhile (hidden, auto-hidden as read)
/// stay where they are.
struct MediaBrowseFeed: Equatable {
    /// What a page shows: an image (a pager of one), a gallery, or a clip.
    enum Media: Equatable {
        case images([String])
        /// `redgifs`: look up its HD file (with sound) first, as `openPostVideo` does.
        case video(String, redgifs: Bool)
    }

    /// Pages in a row with no media before it stops asking for more: a feed of text posts
    /// would otherwise be fetched to its end.
    static let maxBarrenPages = 5

    /// The pages: the media posts of the kind picked.
    private(set) var posts: [Post]
    /// The page it opens on: the first media post at or below the post at the top of the
    /// screen. With none below it yet, the page after the last one (the loading page),
    /// which then pages more in.
    let start: Int
    /// All media, only images or only videos & GIFs (#468).
    private(set) var kind: BrowseMediaKind
    /// Every media post, whatever kind is picked.
    private var all: [Post]
    private var known: Set<String>
    private var loaded: Int
    private var barren = 0

    /// `visible`: the posts the list shows; `loaded`: how many the feed has fetched, filtered or not.
    init(visible: [Post], loaded: Int, startId: String?, kind: BrowseMediaKind = .all) {
        all = visible.filter { Self.media($0) != nil }
        posts = all.filter { Self.shows($0, kind) }
        let top = startId.flatMap { id in visible.firstIndex { $0.id == id } } ?? 0
        start = visible[..<top].filter { Self.media($0) != nil && Self.shows($0, kind) }.count
        self.kind = kind
        known = Set(visible.map(\.id))
        self.loaded = loaded
    }

    /// Takes in a new state of the list; true when anything changed.
    @discardableResult mutating func update(_ visible: [Post], loaded: Int) -> Bool {
        let fresh = visible.filter { !known.contains($0.id) }
        known.formUnion(fresh.map(\.id))
        let media = fresh.filter { Self.media($0) != nil }
        all += media
        let shown = media.filter { Self.shows($0, kind) }
        posts += shown
        let grew = loaded > self.loaded
        self.loaded = loaded
        if !shown.isEmpty {
            barren = 0
        } else if grew {
            barren += 1
        }
        return !media.isEmpty || grew
    }

    /// Another kind picked (#468): the page to go to, the one of the post `id` (the one
    /// that was showing) or of the next post of that kind.
    mutating func show(_ kind: BrowseMediaKind, keeping id: String?) -> Int {
        self.kind = kind
        posts = all.filter { Self.shows($0, kind) }
        let top = all.firstIndex { $0.id == id } ?? 0
        return all[..<top].filter { Self.shows($0, kind) }.count
    }

    /// A media post Browse media shows with `kind` picked (#468): a gallery is images, a GIF goes with videos.
    static func shows(_ p: Post, _ kind: BrowseMediaKind) -> Bool {
        switch kind {
        case .all: true
        case .images: p.type == .image || p.type == .gallery
        case .videos: p.type == .video || p.type == .gif
        }
    }

    /// Whether to ask the feed for another page with `index` on screen: three pages from
    /// the end, so a page arrives before a quick swiper gets there.
    func wantsMore(at index: Int) -> Bool {
        index >= posts.count - 3 && barren < Self.maxBarrenPages
    }

    /// nil: nothing to browse (text, links, YouTube and other videos that play elsewhere).
    /// The same media as tapping the post opens (`PostActions.openMedia`).
    static func media(_ p: Post) -> Media? {
        switch p.type {
        case .image: .images([p.previewUrl ?? p.url])
        // Reddit's mp4 variant (small, loops); else the animated .gif.
        case .gif: p.gifMp4Url.map { .video($0, redgifs: false) } ?? .images([p.url])
        case .gallery: p.gallery.isEmpty ? nil : .images(p.gallery.map(\.url))
        case .video:
            // RedGifs' own file whatever else Reddit sends with the post, as the feed plays it (#469).
            isExternalVideo(p) ? nil : .video(postVideoUrl(p), redgifs: Redgifs.id(p.url) != nil)
        case .link, .selfPost: nil
        }
    }
}

/// The media browser's state: the posts, the page on screen, and the one player its
/// video pages share.
@MainActor @Observable final class MediaBrowserModel {
    private(set) var feed: MediaBrowseFeed
    /// The page that settled last. One past the last post: loading more, or the end.
    private(set) var index: Int
    /// Counts the times another kind of media was picked (#468): every page is another post then.
    private(set) var reloads = 0
    /// The pages' taps (overlay on / off), zoom (no paging while zoomed) and edge swipe (close).
    let dismiss: DismissState
    var muted = app.settings.value.viewerMuted
    /// Playback speed (#260): each clip starts at 1×.
    private(set) var speed: Float = 1
    private(set) var playing = false
    /// Stopped at the end (Loop videos off, #156): the play button replays.
    private(set) var ended = false
    /// The clip on screen starts over at the end: a GIF, or Loop videos on (#156).
    @ObservationIgnored private var loops = true
    /// The clip on screen is a GIF's mp4, which has no sound: the audio session is left
    /// alone, and no mute button (#323).
    private(set) var silent = false
    /// The player holds a clip: with Autoplay off there's none until the page's own play
    /// button is tapped, and the bar's buttons would do nothing.
    private(set) var hasClip = false
    /// The clip on screen can't be played in the app.
    private(set) var failed = false
    /// The clip's time, for the seek bar; its length is 0 until the clip knows it.
    private(set) var position = 0.0
    private(set) var duration = 0.0
    private(set) var buffered = 0.0
    @ObservationIgnored private var statusObservation: NSKeyValueObservation?
    /// Each gallery's page, so a gallery swiped back to opens where it was left.
    var galleryPages: [String: Int] = [:]
    var titleExpanded = false

    @ObservationIgnored let player = AVPlayer()
    /// Moves the pager (VoiceOver's next / previous post); set by the pager.
    @ObservationIgnored var scrollTo: (Int) -> Void = { _ in }
    @ObservationIgnored private let controller: FeedController
    @ObservationIgnored private let onClosed: (String?) -> Void
    /// The post it opened on: closed there, the list is already in place.
    @ObservationIgnored private let startPostId: String?
    /// The last post a page settled on: the list returns to it on close.
    @ObservationIgnored private var lastViewed: String?
    @ObservationIgnored private weak var host: MediaViewerController?
    /// A clip is playing, or meant to be: what returning from the background restores.
    @ObservationIgnored private var wanted = false
    @ObservationIgnored private var resumeAfterBackground = false
    @ObservationIgnored private var observers: [NSObjectProtocol] = []
    @ObservationIgnored private var observation: NSKeyValueObservation?

    var post: Post? { feed.posts.indices.contains(index) ? feed.posts[index] : nil }

    var isVideo: Bool {
        if let post, case .video = MediaBrowseFeed.media(post) { true } else { false }
    }

    /// Still looking for media further down the feed.
    var searching: Bool {
        guard let s = controller.ui.state else { return false }
        return s.loadingMore || (s.hasMore && feed.wantsMore(at: index))
    }

    /// `onClosed` gets the post on screen at the end, for the list to scroll to; nil when
    /// that's still the one it opened on.
    init(visible: [Post], loaded: Int, startId: String?, controller: FeedController, onClosed: @escaping (String?) -> Void) {
        let feed = MediaBrowseFeed(visible: visible, loaded: loaded, startId: startId, kind: app.settings.value.browseMediaKind)
        self.feed = feed
        index = feed.start
        startPostId = feed.posts.indices.contains(feed.start) ? feed.posts[feed.start].id : nil
        self.controller = controller
        self.onClosed = onClosed
        var closer: (() -> Void)?
        dismiss = DismissState { closer?() }
        closer = { [weak self] in self?.close() }
        player.actionAtItemEnd = .none
        observers.append(NotificationCenter.default.addObserver(forName: AVPlayerItem.didPlayToEndTimeNotification, object: nil, queue: .main) { [weak self] note in
            MainActor.assumeIsolated {
                guard let self, note.object as? AVPlayerItem === self.player.currentItem else { return }
                if self.loops {
                    self.player.seek(to: .zero, toleranceBefore: .zero, toleranceAfter: .zero)
                } else {
                    self.wanted = false
                    self.player.pause()
                    self.ended = true
                }
            }
        })
        observation = player.observe(\.timeControlStatus, options: [.initial]) { [weak self] player, _ in
            let on = player.timeControlStatus != .paused
            DispatchQueue.main.async { MainActor.assumeIsolated { self?.playing = on } }
        }
        let center = NotificationCenter.default
        // Pause in the background; resume if it was playing.
        observers.append(center.addObserver(forName: UIApplication.willResignActiveNotification, object: nil, queue: .main) { [weak self] _ in
            MainActor.assumeIsolated {
                guard let self else { return }
                self.resumeAfterBackground = self.wanted
                self.player.pause()
            }
        })
        observers.append(center.addObserver(forName: UIApplication.didBecomeActiveNotification, object: nil, queue: .main) { [weak self] _ in
            MainActor.assumeIsolated {
                // (Not behind App lock's screen.)
                if self?.resumeAfterBackground == true, !AppLock.shared.locked { self?.player.play() }
            }
        })
        observers.append(observeAudioInterruptions(
            muted: { [weak self] in self.map { $0.muted || $0.silent } ?? true },
            resume: { [weak self] in
                if self?.wanted == true { self?.player.play() }
            }
        ))
    }

    /// Over the whole app, like the other viewers.
    func present() {
        // The feed's own clip pauses beneath.
        app.media.inlinePlayer.setCovered(true)
        let host = MediaViewerController(root: AnyView(MediaBrowser(model: self))) { [self] in released() }
        self.host = host
        topViewController()?.present(host, animated: true)
    }

    /// `then` runs once it's gone (opening the thread, the post's menu).
    func close(then next: (() -> Void)? = nil) {
        guard let host, host.presentingViewController != nil else { return }
        host.dismiss(animated: true) { next?() }
    }

    private func released() {
        stopVideo()
        observers.forEach(NotificationCenter.default.removeObserver)
        observers.removeAll()
        observation = nil
        app.media.inlinePlayer.setCovered(false)
        // Scrolling the list to the post it opened on would only jump it, by the
        // gap above the card, after the browser has gone (#107).
        onClosed(lastViewed == startPostId ? nil : lastViewed)
    }

    /// The list changed under the browser (a new page, mostly).
    func feedChanged(_ visible: [Post], loaded: Int) {
        var next = feed
        if next.update(visible, loaded: loaded) { feed = next }
        askForMore()
    }

    /// All media, only images or only videos & GIFs (#468); kept for next time. It stays on
    /// the post that was showing, or goes to the next one of that kind.
    func show(_ kind: BrowseMediaKind) {
        guard kind != feed.kind else { return }
        app.settings.setBrowseMediaKind(kind)
        index = feed.show(kind, keeping: post?.id ?? feed.posts.last?.id)
        reloads += 1
        askForMore()
    }

    private func askForMore() {
        guard feed.wantsMore(at: index), let s = controller.ui.state, s.hasMore, !s.loadingMore else { return }
        controller.loadMore()
    }

    /// A page came to rest on screen: it counts as viewing that media.
    func settled(_ i: Int) {
        index = i
        titleExpanded = false
        // A clip turned to landscape (#496) goes back once paged away from.
        host?.held = nil
        askForMore()
        guard let post else { return }
        lastViewed = post.id
        // Viewing media is engagement for For You, as when it's opened from the feed.
        app.feed.engines?.learner.viewMedia(post)
        // A page on screen is certainly seen: "Mark read on scroll" counts it, as in the feed.
        let s = app.settings.value
        if s.markReadOnScroll, s.trackHistory { app.history.markViewed(post) }
    }

    /// `startAt`: where it carries on from. `onFailed`: the clip can't be played; true if
    /// its page is trying another address.
    func play(_ asset: AVURLAsset, startAt: CMTime? = nil, onFailed: @escaping () -> Bool = { false }) {
        silent = post?.type == .gif
        loops = silent || app.settings.value.loopVideos
        ended = false
        failed = false
        position = 0
        duration = 0
        buffered = 0
        let item = AVPlayerItem(asset: asset)
        statusObservation = item.observe(\.status) { [weak self] item, _ in
            guard item.status != .unknown else { return }
            if item.status == .failed { Analytics.mediaError(host: (item.asset as? AVURLAsset)?.url.host, type: "video") }
            DispatchQueue.main.async {
                MainActor.assumeIsolated {
                    guard let self, self.player.currentItem === item else { return }
                    if item.status == .failed {
                        self.failed = !onFailed()
                    } else if let startAt, startAt.isNumeric, startAt.seconds > 0 {
                        self.player.seek(to: startAt, toleranceBefore: .zero, toleranceAfter: .positiveInfinity)
                    }
                }
            }
        }
        player.replaceCurrentItem(with: item)
        hasClip = true
        player.isMuted = muted
        setSpeed(1)
        wanted = true
        // Muted, it leaves the audio session alone, so the user's music keeps playing.
        VideoAudio.shared.setAudible(!muted && !silent, player: player) { [weak self] in
            if self?.wanted == true { self?.player.play() }
        }
    }

    func stopVideo() {
        wanted = false
        failed = false
        // The next page's clip may have sound: its Mute button isn't the GIF's to hide.
        silent = false
        hasClip = false
        statusObservation = nil
        player.pause()
        player.replaceCurrentItem(with: nil)
    }

    func togglePlay() {
        if ended {
            ended = false
            wanted = true
            player.seek(to: .zero, toleranceBefore: .zero, toleranceAfter: .zero)
            player.play()
            return
        }
        if player.rate != 0 {
            wanted = false
            player.pause()
        } else if player.currentItem != nil {
            wanted = true
            player.play()
        }
    }

    func setSpeed(_ s: Float) {
        speed = s
        // `play()` plays at the default rate, so it sticks through pause and replay.
        player.defaultRate = s
        if player.rate != 0 { player.rate = s }
    }

    func refreshTimes() {
        guard let item = player.currentItem else { return }
        position = player.currentTime().seconds.finiteOrZero
        duration = item.duration.seconds.finiteOrZero
        buffered = item.loadedTimeRanges.last.map { CMTimeRangeGetEnd($0.timeRangeValue).seconds.finiteOrZero } ?? 0
    }

    func seek(to seconds: Double) {
        player.seek(to: CMTime(seconds: seconds, preferredTimescale: 600), toleranceBefore: .zero, toleranceAfter: .zero)
        position = seconds
        // Stopped at the end (Loop videos off): it plays on from there.
        if ended {
            ended = false
            wanted = true
            player.play()
        }
    }

    func toggleMute() {
        muted.toggle()
        player.isMuted = muted
        // Muted gives the session back, so the user's music returns.
        VideoAudio.shared.setAudible(!muted && !silent, player: player) { [weak self] in
            if self?.wanted == true { self?.player.play() }
        }
    }
}

// MARK: - Pages (UIKit)

/// Vertical paging: swipe up for the next post, down for the one before. Keeps the page
/// on screen and its two neighbours alive (loaded, so a swipe lands on a ready page) and
/// nothing further, as `ZoomablePager` does sideways. One page past the last media post:
/// loading more, or the end (drawn by `MediaBrowser`, over the empty page).
final class MediaBrowserPager: UIView, UIScrollViewDelegate {
    private let model: MediaBrowserModel
    private let scroll = UIScrollView()
    private var pages: [Int: MediaBrowserPage] = [:]
    private var index: Int
    private var settledAt: Int?
    /// The media posts; the pages are one more.
    private var count = 0
    private var reloads: Int
    private var laidOutFor = CGSize.zero

    init(model: MediaBrowserModel) {
        self.model = model
        index = model.index
        reloads = model.reloads
        super.init(frame: .zero)
        scroll.delegate = self
        scroll.isPagingEnabled = true
        scroll.contentInsetAdjustmentBehavior = .never
        scroll.showsVerticalScrollIndicator = false
        scroll.showsHorizontalScrollIndicator = false
        scroll.scrollsToTop = false
        scroll.alwaysBounceVertical = true // The pull down past the first post, with one page too.
        addSubview(scroll)
        model.scrollTo = { [weak self] in self?.go(to: $0) }
        track()
    }

    required init?(coder: NSCoder) { fatalError("init(coder:) has not been implemented") }

    /// New posts, and zoom: paging is off while an image is zoomed, so its pan is the zoom's.
    private func track() {
        withObservationTracking {
            _ = model.feed.posts.count
            _ = model.reloads
            _ = model.dismiss.zoomed
        } onChange: { [weak self] in
            DispatchQueue.main.async {
                MainActor.assumeIsolated {
                    self?.modelChanged()
                    self?.track()
                }
            }
        }
    }

    private func modelChanged() {
        scroll.isScrollEnabled = !model.dismiss.zoomed
        let n = model.feed.posts.count
        guard laidOutFor.height > 0 else { return }
        if reloads != model.reloads {
            // Another kind of media picked (#468): every page is another post.
            reloads = model.reloads
            for page in pages.values {
                page.isCurrent = false
                page.removeFromSuperview()
            }
            pages.removeAll()
            count = n
            index = model.index
            settledAt = nil
            // Setting the offset mustn't read as a swipe.
            scroll.delegate = nil
            scroll.contentSize = CGSize(width: laidOutFor.width, height: laidOutFor.height * CGFloat(count + 1))
            scroll.contentOffset = CGPoint(x: 0, y: laidOutFor.height * CGFloat(index))
            scroll.delegate = self
            tile()
            settle()
            return
        }
        guard n != count else { return }
        // On the end page, its place is now the first new post's (#507): the pager stays
        // put, on that post, rather than following the end through the whole feed.
        if index == count { settledAt = nil }
        count = n
        scroll.contentSize = CGSize(width: laidOutFor.width, height: laidOutFor.height * CGFloat(n + 1))
        tile()
        settle() // The first posts may only now have come.
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        guard bounds.size != laidOutFor, bounds.width > 0 else { return }
        laidOutFor = bounds.size
        count = model.feed.posts.count
        // Rotation: same page, new geometry. Setting the offset below mustn't read as a swipe.
        scroll.delegate = nil
        scroll.frame = bounds
        scroll.contentSize = CGSize(width: laidOutFor.width, height: laidOutFor.height * CGFloat(count + 1))
        scroll.contentOffset = CGPoint(x: 0, y: laidOutFor.height * CGFloat(index))
        scroll.delegate = self
        for (i, page) in pages { page.frame = frame(ofPage: i) }
        tile()
        settle()
    }

    private func frame(ofPage i: Int) -> CGRect {
        CGRect(x: 0, y: laidOutFor.height * CGFloat(i), width: laidOutFor.width, height: laidOutFor.height)
    }

    private func tile() {
        index = min(index, count)
        let wanted = max(index - 1, 0)..<min(index + 2, count)
        for (i, page) in pages where !wanted.contains(i) {
            page.isCurrent = false
            page.removeFromSuperview()
            pages[i] = nil
        }
        // Decoded to the screen, not the photo's full size.
        let pixels = Int(max(laidOutFor.width, laidOutFor.height) * traitCollection.displayScale)
        for i in wanted where pages[i] == nil {
            let page = MediaBrowserPage(post: model.feed.posts[i], model: model, pixels: pixels)
            page.frame = frame(ofPage: i)
            scroll.addSubview(page)
            pages[i] = page
        }
    }

    /// The page at rest: its clip plays, the others stop.
    private func settle() {
        for (i, page) in pages where i != index { page.isCurrent = false }
        if settledAt != index {
            settledAt = index
            model.settled(index)
        }
        pages[index]?.isCurrent = true
    }

    private func go(to i: Int) {
        guard (0...count).contains(i), i != index, laidOutFor.height > 0 else { return }
        scroll.setContentOffset(CGPoint(x: 0, y: laidOutFor.height * CGFloat(i)), animated: !UIAccessibility.isReduceMotionEnabled)
        if UIAccessibility.isReduceMotionEnabled { settle() }
    }

    func scrollViewDidScroll(_ scrollView: UIScrollView) {
        guard laidOutFor.height > 0 else { return }
        // Pulled down past the first post: the black fades and the overlay goes, as in the other viewers.
        let pull = max(-scrollView.contentOffset.y, 0)
        if model.dismiss.drag != pull { model.dismiss.drag = pull }
        let page = min(max(Int((scrollView.contentOffset.y / laidOutFor.height).rounded()), 0), count)
        guard page != index else { return }
        index = page
        tile()
    }

    /// Swipe down past the first post to dismiss, as the other viewers do.
    func scrollViewWillEndDragging(_ scrollView: UIScrollView, withVelocity velocity: CGPoint, targetContentOffset: UnsafeMutablePointer<CGPoint>) {
        let pull = -scrollView.contentOffset.y
        // The velocity is in points a millisecond.
        if pull > dismissDistance || (pull > 0 && -velocity.y * 1000 > dismissVelocity) { model.close() }
    }

    func scrollViewDidEndDragging(_ scrollView: UIScrollView, willDecelerate decelerate: Bool) {
        if !decelerate { settle() }
    }

    func scrollViewDidEndDecelerating(_ scrollView: UIScrollView) { settle() }

    func scrollViewDidEndScrollingAnimation(_ scrollView: UIScrollView) { settle() }

    // VoiceOver's three-finger swipe moves between posts.
    override func accessibilityScroll(_ direction: UIAccessibilityScrollDirection) -> Bool {
        let next = switch direction {
        case .up, .next: index + 1
        case .down, .previous: index - 1
        default: index
        }
        guard (0...count).contains(next), next != index else { return false }
        go(to: next)
        UIAccessibility.post(notification: .pageScrolled, argument: next < count ? "Post \(next + 1) of \(count)" : "After the last post")
        return true
    }
}

/// One post's page: its images (zoomable; a gallery pages sideways) or its clip, under
/// a cover while it's NSFW (with Blur NSFW on) or a spoiler, as in the feed.
final class MediaBrowserPage: UIView {
    let post: Post
    private let model: MediaBrowserModel
    private var video: MediaBrowserVideo?
    private var cover: UIView?

    var isCurrent = false {
        didSet { video?.setActive(isCurrent && cover == nil) }
    }

    init(post: Post, model: MediaBrowserModel, pixels: Int) {
        self.post = post
        self.model = model
        super.init(frame: .zero)
        clipsToBounds = true
        let content: DismissableContentView
        switch MediaBrowseFeed.media(post) {
        case let .images(urls):
            content = ZoomablePager(urls: urls, initialIndex: model.galleryPages[post.id] ?? 0, state: model.dismiss, maxPixelSize: pixels) { [weak model] page in
                model?.galleryPages[post.id] = page
            }
        case let .video(url, redgifs):
            let clip = MediaBrowserVideo(post: post, url: url, redgifs: redgifs, model: model, pixels: pixels)
            video = clip
            content = clip
        case nil:
            content = DismissableContentView(state: model.dismiss)
        }
        // Vertical swipes page here, so they can't also be the swipe-to-dismiss.
        content.pan.isEnabled = false
        content.frame = bounds
        content.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        addSubview(content)
        let nsfw = blursNsfw(post)
        // Revealed in the feed or on its post page, it's revealed here, and the other way.
        if nsfw || post.spoiler, !RevealedMedia.shared.contains(post.id) { addCover(label: nsfw ? "NSFW" : "Spoiler") }
    }

    required init?(coder: NSCoder) { fatalError("init(coder:) has not been implemented") }

    private func addCover(label: String) {
        let cover = UIView(frame: bounds)
        cover.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        cover.backgroundColor = .darkGray
        // Reddit's pre-blurred copy when there is one: a live blur would redraw the media.
        if let url = post.blurredPreviewUrl.flatMap(URL.init(string:)) {
            let blurred = UIImageView(frame: cover.bounds)
            blurred.autoresizingMask = [.flexibleWidth, .flexibleHeight]
            blurred.contentMode = .scaleAspectFill
            cover.addSubview(blurred)
            Task { [weak blurred] in blurred?.image = await ImageLoader.shared.image(url: url, maxPixelSize: 400) }
        }
        let dim = UIView(frame: cover.bounds)
        dim.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        dim.backgroundColor = UIColor.black.withAlphaComponent(0.25)
        cover.addSubview(dim)
        let icon = UIImageView(image: UIImage(systemName: "eye.slash.fill", withConfiguration: UIImage.SymbolConfiguration(pointSize: 28)))
        let text = UILabel()
        text.text = "\(label) · tap to view"
        text.font = .preferredFont(forTextStyle: .headline)
        text.adjustsFontForContentSizeCategory = true
        let stack = UIStackView(arrangedSubviews: [icon, text])
        stack.axis = .vertical
        stack.alignment = .center
        stack.spacing = 8
        stack.tintColor = .white
        text.textColor = .white
        stack.translatesAutoresizingMaskIntoConstraints = false
        cover.addSubview(stack)
        NSLayoutConstraint.activate([
            stack.centerXAnchor.constraint(equalTo: cover.centerXAnchor),
            stack.centerYAnchor.constraint(equalTo: cover.centerYAnchor),
        ])
        cover.addGestureRecognizer(UITapGestureRecognizer(target: self, action: #selector(reveal)))
        cover.isAccessibilityElement = true
        cover.accessibilityLabel = "\(label), hidden"
        cover.accessibilityHint = "Double-tap to view."
        cover.accessibilityTraits = .button
        addSubview(cover)
        self.cover = cover
    }

    @objc private func reveal() {
        cover?.removeFromSuperview()
        cover = nil
        RevealedMedia.shared.insert(post.id)
        video?.setActive(isCurrent)
    }
}

/// A clip's page: its preview image until the shared player is on it and has a frame.
/// Gets its stream ready ahead of its turn (RedGifs' HD file found, the playlist read).
/// Autoplays per Settings › Autoplay media; with it off, a play button starts it.
/// Pinch and double tap zoom, one finger pans while zoomed, as in the full-screen viewer
/// (#494); zoomed, the pager stops paging. Back to whole when paged away.
final class MediaBrowserVideo: VideoSurfaceView {
    private let model: MediaBrowserModel
    private let post: Post
    private let url: String
    private let redgifs: Bool
    private let poster = UIImageView()
    private var asset: AVURLAsset?
    /// The address the clip started at, and that one or the fallback playing now.
    private var primary: String?
    private var source: String?
    /// Where a fallback carries on from: where the address before it stopped.
    private var startAt: CMTime?
    private var active = false
    /// Autoplay is on, or its play button was tapped: nothing is fetched or played before.
    private var started = false
    private var playButton: UIButton?
    /// Its RedGifs address was asked for again after it failed: once.
    private var reresolved = false
    private var tasks: [Task<Void, Never>] = []
    private var readyObservation: NSKeyValueObservation?

    init(post: Post, url: String, redgifs: Bool, model: MediaBrowserModel, pixels: Int) {
        self.model = model
        self.post = post
        self.url = url
        self.redgifs = redgifs
        started = autoplayNow(app.settings.value)
        super.init(state: model.dismiss)
        poster.contentMode = .scaleAspectFit
        zoomView.addSubview(poster)
        playerLayer.videoGravity = .resizeAspect
        zoomView.layer.addSublayer(playerLayer) // Again: over the poster.
        if let posterUrl = post.previewUrl.flatMap(URL.init(string:)) {
            if let hit = ImageLoader.shared.cached(url: posterUrl, maxPixelSize: pixels) {
                poster.image = hit
            } else {
                tasks.append(Task { [weak self] in
                    let image = await ImageLoader.shared.image(url: posterUrl, maxPixelSize: pixels)
                    if !Task.isCancelled { self?.poster.image = image }
                })
            }
        }
        readyObservation = playerLayer.observe(\.isReadyForDisplay) { [weak self] _, _ in
            DispatchQueue.main.async { MainActor.assumeIsolated { self?.updatePoster() } }
        }
        if started {
            load()
        } else {
            var config = UIButton.Configuration.plain()
            config.image = UIImage(systemName: "play.fill", withConfiguration: UIImage.SymbolConfiguration(pointSize: 32))
            config.baseForegroundColor = .white
            config.background.backgroundColor = UIColor.black.withAlphaComponent(0.5)
            config.background.cornerRadius = 36
            let button = UIButton(configuration: config, primaryAction: UIAction { [weak self] _ in
                guard let self else { return }
                self.started = true
                self.playButton?.removeFromSuperview()
                self.playButton = nil
                self.load()
            })
            button.accessibilityLabel = "Play"
            addSubview(button)
            playButton = button
        }
    }

    /// Finds the clip's file (RedGifs' HD one, with sound; `again`: asked anew, after the
    /// one it had stopped playing; `fallback`: its next address instead, from `at`) and
    /// reads its playlist, then plays it if its page is on screen.
    private func load(again: Bool = false, fallback: String? = nil, at: CMTime? = nil) {
        tasks.append(Task { [weak self, post = post, url = url, redgifs = redgifs] in
            var src = fallback ?? url
            if fallback == nil, redgifs {
                if again { await Redgifs.shared.forget(post.url) }
                if let hd = await Redgifs.shared.resolve(post.url) { src = hd }
            }
            guard let asset = videoAsset(src) else { return }
            _ = try? await asset.load(.isPlayable)
            guard let self, !Task.isCancelled else { return }
            if fallback == nil { self.primary = src }
            self.source = src
            self.startAt = at
            self.asset = asset
            if self.active { self.play(asset) }
        })
    }

    private func play(_ asset: AVURLAsset) {
        // Carry on from where the feed card was, or from where the address before this one stopped.
        let at = startAt ?? app.media.inlinePlayer.position(url)
        startAt = nil
        model.play(asset, startAt: at) { [weak self] in
            guard let self else { return false }
            // The clip's next address before giving up, as the feed and the full-screen
            // viewer do: Reddit's mp4 copy (#371), RedGifs' SD file (#469).
            if let primary = self.primary, let next = VideoFallbacks.next(primary, self.source ?? primary) {
                self.load(fallback: next, at: self.model.player.currentTime())
                return true
            }
            // RedGifs' addresses stop working after a while, or on another network: ask
            // for them again, once, before giving up.
            guard self.redgifs, !self.reresolved else { return false }
            self.reresolved = true
            self.load(again: true)
            return true
        }
    }

    required init?(coder: NSCoder) { fatalError("init(coder:) has not been implemented") }

    deinit { tasks.forEach { $0.cancel() } }

    override func layoutSubviews() {
        super.layoutSubviews()
        poster.frame = zoomView.bounds
        playButton?.bounds = CGRect(x: 0, y: 0, width: 72, height: 72)
        playButton?.center = CGPoint(x: bounds.midX, y: bounds.midY)
    }

    private func updatePoster() {
        poster.isHidden = playerLayer.player != nil && playerLayer.isReadyForDisplay
    }

    /// On screen and uncovered: the shared player moves here and plays (or as soon as the
    /// stream is ready). Off: it stops, so only one clip ever plays.
    func setActive(_ on: Bool) {
        guard on != active else { return }
        active = on
        if on {
            playerLayer.player = model.player
            if let asset { play(asset) }
        } else {
            model.stopVideo()
            playerLayer.player = nil
            resetZoom()
        }
        updatePoster()
    }
}

private struct MediaBrowserPages: UIViewRepresentable {
    let model: MediaBrowserModel

    func makeUIView(context: Context) -> MediaBrowserPager { MediaBrowserPager(model: model) }

    func updateUIView(_ view: MediaBrowserPager, context: Context) {}
}

// MARK: - Overlay (SwiftUI)

/// Full-screen, vertically paged media from a feed (#103): every image, GIF, gallery and
/// clip in it, with the post's details and actions over it. Tap to hide them.
struct MediaBrowser: View {
    let model: MediaBrowserModel

    @Environment(\.accessibilityVoiceOverEnabled) private var voiceOver

    private var controls: Bool { (model.dismiss.showControls && model.dismiss.drag < 8) || voiceOver }

    var body: some View {
        ZStack {
            DismissBackground(state: model.dismiss)
            MediaBrowserPages(model: model).ignoresSafeArea()
            // One page past the last media post: loading more, or the end.
            if model.post == nil {
                if model.searching {
                    ProgressView().tint(.white).controlSize(.large)
                } else {
                    VStack(spacing: 16) {
                        Label(model.feed.posts.isEmpty ? "No images or videos here" : "That's all the media here", systemImage: "photo.on.rectangle.angled")
                            .foregroundStyle(.white.opacity(0.8))
                        Button("Close") { model.close() }
                            .buttonStyle(.glass)
                    }
                }
            }
            if model.failed {
                Text("This video can't be played in the app")
                    .foregroundStyle(.white)
                    .padding(.horizontal, 16)
                    .padding(.vertical, 8)
                    .background(.black.opacity(0.6), in: .capsule)
                    .allowsHitTesting(false)
            }
            MediaBrowserOverlay(model: model)
                .opacity(controls ? 1 : 0)
                .allowsHitTesting(controls)
        }
        .animation(.easeOut(duration: 0.15), value: controls)
        .accessibilityAction(.escape) { model.close() }
        // The screen stays on while a clip plays (#211): watching isn't touching.
        .onChange(of: model.playing, initial: true) { _, on in UIApplication.shared.isIdleTimerDisabled = on }
        .onDisappear { UIApplication.shared.isIdleTimerDisabled = false }
        // Position for the time labels / seek bar, while the overlay shows.
        .task(id: controls && model.hasClip) {
            guard controls, model.hasClip else { return }
            while !Task.isCancelled {
                model.refreshTimes()
                try? await Task.sleep(for: .milliseconds(200))
            }
        }
    }
}

private struct MediaBrowserOverlay: View {
    let model: MediaBrowserModel

    var body: some View {
        VStack(spacing: 0) {
            topBar
            Spacer(minLength: 0)
            if let post = model.post { details(post) }
        }
        .background(alignment: .top) {
            LinearGradient(colors: [.black.opacity(0.6), .clear], startPoint: .top, endPoint: .bottom)
                .frame(height: 120)
                .padding(.top, -60)
                .ignoresSafeArea()
                .allowsHitTesting(false)
        }
        .background(alignment: .bottom) {
            LinearGradient(colors: [.clear, .black.opacity(0.7)], startPoint: .top, endPoint: .bottom)
                .frame(height: 260)
                .padding(.bottom, -60)
                .ignoresSafeArea()
                .allowsHitTesting(false)
        }
    }

    private var counter: String? {
        guard let post = model.post, post.type == .gallery, post.gallery.count > 1 else { return nil }
        return "\((model.galleryPages[post.id] ?? 0) + 1) / \(post.gallery.count)"
    }

    private var topBar: some View {
        GlassEffectContainer(spacing: 8) {
            HStack(spacing: 8) {
                // Back, not ×: it goes back to where it was opened (#287).
                ViewerButton(icon: "chevron.backward", label: "Back") { model.close() }
                Text(counter ?? "")
                    .font(.subheadline.weight(.semibold))
                    .monospacedDigit()
                    .foregroundStyle(.white)
                    .shadow(color: .black.opacity(0.5), radius: 3)
                    .frame(maxWidth: .infinity)
                    .accessibilityLabel(counter.map { "Image \($0.replacingOccurrences(of: " / ", with: " of "))" } ?? "")
                // All media, only images or only videos & GIFs (#468); kept for next time.
                Menu {
                    Picker("Show", selection: Binding(get: { model.feed.kind }, set: { model.show($0) })) {
                        ForEach(BrowseMediaKind.allCases, id: \.self) { Text($0.label).tag($0) }
                    }
                } label: {
                    Image(systemName: "line.3.horizontal.decrease")
                        .font(.system(size: 17, weight: .semibold))
                        .foregroundStyle(.white)
                        .frame(width: 44, height: 44)
                        .contentShape(Circle())
                }
                .glassEffect(.regular.interactive(), in: .circle)
                .accessibilityLabel("Show: \(model.feed.kind.label)")
            }
        }
        .padding(.horizontal, 12)
        .padding(.top, 4)
    }

    /// The clip's time and the full-screen viewer's seek bar (an r/IlayFR request), while
    /// the overlay shows: tap or drag it to jump. The clip's own controls sit on this row
    /// (#465), under the post's.
    private var seekBar: some View {
        HStack(spacing: 10) {
            Button(action: model.togglePlay) {
                Image(systemName: model.ended ? "arrow.counterclockwise" : model.playing ? "pause.fill" : "play.fill")
                    .frame(width: 32, height: 32)
                    .contentShape(Rectangle())
            }
            .accessibilityLabel(model.ended ? "Replay" : model.playing ? "Pause" : "Play")
            // Not until the clip knows its length.
            if model.duration > 0 {
                Text(videoTime(model.position)).monospacedDigit()
                Scrubber(position: model.position, duration: model.duration, buffered: model.buffered) { model.seek(to: $0) }
                Text(videoTime(model.duration)).monospacedDigit()
            } else {
                Spacer(minLength: 0)
            }
            SpeedMenu(speed: model.speed, onPick: model.setSpeed)
            // A GIF has no sound to turn on (#323).
            if !model.silent {
                Button(action: model.toggleMute) {
                    Image(systemName: model.muted ? "speaker.slash.fill" : "speaker.wave.2.fill")
                        .frame(width: 32, height: 32)
                        .contentShape(Rectangle())
                }
                .accessibilityLabel(model.muted ? "Unmute" : "Mute")
            }
            RotateButton(state: model.dismiss)
        }
        .font(.caption)
        .foregroundStyle(.white)
        .tint(.white)
        .padding(.horizontal, 14)
        .padding(.vertical, 6)
        .glassEffect(.regular, in: .capsule)
    }

    private func details(_ post: Post) -> some View {
        let a = PostActions(post: post)
        let ov = app.postOverrides.effective(post)
        let colors = IlayTheme.voteColors(dark: true)
        let tick = { UIImpactFeedbackGenerator(style: .light).impactOccurred() }
        // With or without r/ and u/, as the setting has it everywhere else (#458).
        let prefix = app.settings.value.subredditPrefix
        let subreddit = subredditName(post.subredditPrefixed.isEmpty ? post.subreddit : post.subredditPrefixed, prefix: prefix)
        return VStack(spacing: 8) {
            HStack(alignment: .bottom, spacing: 12) {
                VStack(alignment: .leading, spacing: 4) {
                    // The community and the poster open from here: their pages belong to the
                    // screen beneath, so they open once the browser has gone.
                    HStack(spacing: 0) {
                        Text(subreddit)
                            .onTapGesture { model.close { a.openSubreddit() } }
                        Text(" · \(userName(post.author, prefix: prefix))")
                            .onTapGesture { model.close { a.openAuthor() } }
                        Text(" · \(timeAgo(post.createdUtc))")
                            .layoutPriority(1)
                        // The poster's flair, as on the cards (#415), and the post's under the title (r/IlayFR).
                        if let flair = post.authorFlair, app.settings.value.userFlairsPosts { FlairChip(flair: flair).padding(.leading, 6) }
                    }
                    .font(.footnote.weight(.semibold))
                    .lineLimit(1)
                    Text(post.title)
                        .font(.subheadline)
                        .lineLimit(model.titleExpanded ? 12 : 3)
                        .onTapGesture { withAnimation(.snappy) { model.titleExpanded.toggle() } }
                    if let flair = post.linkFlair, app.settings.value.postFlairs { FlairChip(flair: flair).padding(.top, 2) }
                }
                .foregroundStyle(.white)
                .shadow(color: .black.opacity(0.6), radius: 3)
                .frame(maxWidth: .infinity, alignment: .leading)
                .accessibilityElement(children: .combine)
                .accessibilityHint("Swipe up or down with three fingers for the next or previous post.")
                .accessibilityAction(named: "Next post") { model.scrollTo(model.index + 1) }
                .accessibilityAction(named: "Previous post") { model.scrollTo(model.index - 1) }
                .accessibilityAction(named: model.titleExpanded ? "Collapse title" : "Expand title") { model.titleExpanded.toggle() }
                .accessibilityAction(named: "Open subreddit") { model.close { a.openSubreddit() } }
                .accessibilityAction(named: "Open profile") { model.close { a.openAuthor() } }

                GlassEffectContainer(spacing: 10) {
                    VStack(spacing: 6) {
                        ViewerButton(icon: "arrow.up", label: ov.likes == true ? "Remove upvote" : "Upvote", color: ov.likes == true ? colors.up : .white) {
                            tick()
                            a.vote(1)
                        }
                        .accessibilityAddTraits(ov.likes == true ? .isSelected : [])
                        Text(compactNumber(ov.score))
                            .font(.footnote.weight(.bold))
                            .monospacedDigit()
                            .foregroundStyle(ov.likes == true ? colors.up : ov.likes == false ? colors.down : .white)
                            .shadow(color: .black.opacity(0.6), radius: 3)
                            .accessibilityLabel("Score \(ov.score)")
                        ViewerButton(icon: "arrow.down", label: ov.likes == false ? "Remove downvote" : "Downvote", color: ov.likes == false ? colors.down : .white) {
                            tick()
                            a.vote(-1)
                        }
                        .accessibilityAddTraits(ov.likes == false ? .isSelected : [])
                        ViewerButton(icon: "bubble.right", label: "Comments, \(ov.numComments)") {
                            model.close { a.openDetail() }
                        }
                        .padding(.top, 6)
                        Text(compactNumber(ov.numComments))
                            .font(.caption.weight(.semibold))
                            .monospacedDigit()
                            .foregroundStyle(.white)
                            .shadow(color: .black.opacity(0.6), radius: 3)
                            .accessibilityHidden(true)
                        ViewerButton(icon: ov.saved ? "bookmark.fill" : "bookmark", label: ov.saved ? "Unsave" : "Save") {
                            tick()
                            a.toggleSave()
                        }
                        .accessibilityAddTraits(ov.saved ? .isSelected : [])
                        ViewerButton(icon: "square.and.arrow.up", label: "Share") { a.share() }
                        // The post's sheet belongs to the screen beneath: it opens once the browser has gone.
                        ViewerButton(icon: "ellipsis", label: "More") { model.close { a.more() } }
                    }
                }
            }
            if model.isVideo, model.hasClip { seekBar }
        }
        .padding(.horizontal, 12)
        .padding(.bottom, 8)
    }
}
