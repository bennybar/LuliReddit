import SwiftUI

/// A video post's playable URL, without any network lookup: Reddit's own stream when it
/// hosts the video, a direct file link as-is, and otherwise Reddit's mp4 copy of the
/// embed (e.g. RedGifs), whose own URL is a web page.
func postVideoUrl(_ p: Post) -> String {
    if let own = p.hlsUrl ?? p.fallbackVideoUrl {
        // Reddit gives each video several addresses; the players try the others when
        // this one won't play (#371: an HLS playlist answering 403). Its plain mp4 only:
        // AVPlayer doesn't play the DASH manifest Android tries first.
        VideoFallbacks.remember(own, [p.fallbackVideoUrl].compactMap { $0 })
        return own
    }
    let direct = resolveVideoUrl(p.url)
    if let uri = URL(string: direct), isVideoUrl(uri) { return direct }
    return p.gifMp4Url ?? direct
}

/// Whether `p` plays in its card by itself (with autoplay on and not blurred): a video
/// Ilay can play, or a GIF through Reddit's mp4 of it. A GIF used to show one still
/// frame until tapped (#323).
func playsInline(_ p: Post) -> Bool {
    switch p.type {
    case .video: !isExternalVideo(p)
    case .gif: p.gifMp4Url != nil
    default: false
    }
}

/// What plays in place of `p`'s picture: a GIF's mp4, a video's own stream; nil if it
/// doesn't play inline. The post page (#418), and a card once its spoiler is revealed.
func inlineClip(_ p: Post) -> String? {
    guard playsInline(p) else { return nil }
    if p.type == .gif { return p.gifMp4Url }
    let url = postVideoUrl(p)
    return url.isEmpty || url.lowercased().hasSuffix(".gif") ? nil : url
}

/// A video post Ilay can't play itself: a YouTube / Vimeo / other embed with no
/// Reddit-hosted copy or direct file. It opens in its own app or the browser (it used
/// to land on a "can't be played" error screen).
func isExternalVideo(_ p: Post) -> Bool {
    if p.type != .video || p.hlsUrl != nil || p.fallbackVideoUrl != nil || p.gifMp4Url != nil { return false }
    if Redgifs.id(p.url) != nil { return false }
    guard let u = URL(string: resolveVideoUrl(p.url)) else { return true }
    return !isVideoUrl(u)
}

/// Where an external video plays, for its feed label ("YouTube").
func externalVideoSource(_ p: Post) -> String {
    var d = p.domain.lowercased()
    if d.hasPrefix("www.") { d.removeFirst(4) }
    if d.hasPrefix("m.") { d.removeFirst(2) }
    if d == "youtu.be" || d.hasSuffix("youtube.com") { return "YouTube" }
    if d.hasSuffix("vimeo.com") { return "Vimeo" }
    if d.hasSuffix("twitch.tv") { return "Twitch" }
    if d.hasSuffix("streamable.com") { return "Streamable" }
    return d.isEmpty ? "Video" : d
}

/// The RedGifs posts `openPostVideo` is looking up now, by id.
@MainActor private var resolvingVideos: Set<String> = []

/// Opens a video post full-screen. RedGifs clips are resolved to their HD file (with
/// sound) first, falling back to Reddit's silent mp4 copy.
@MainActor func openPostVideo(_ nav: AppNavigator, _ post: Post) async {
    if isExternalVideo(post) {
        nav.openExternal(post.url)
        return
    }
    var src = postVideoUrl(post)
    var download = post.fallbackVideoUrl ?? src
    // RedGifs' own file whatever else Reddit sends with the post, as the feed plays it (#469).
    if Redgifs.id(post.url) != nil {
        // The lookup takes a moment: another tap meanwhile would open a second viewer over the first.
        guard resolvingVideos.insert(post.id).inserted else { return }
        defer { resolvingVideos.remove(post.id) }
        if let hd = await Redgifs.shared.resolve(post.url) {
            src = hd
            download = hd
        } else {
            // Say so, rather than leave it looking like the sound is broken (#323).
            nav.showSnackbar("Couldn't reach RedGifs, so this is Reddit's copy, which has no sound")
        }
    }
    nav.openVideo(src, title: post.title, downloadUrl: download, externalUrl: post.url)
}

/// Downloads a media file to Photos' "Ilay" album, with a cancellable progress dialog
/// showing downloaded / total size.
@MainActor func saveMediaToGallery(_ url: String, isVideo: Bool, title: String? = nil) async {
    await saveMedia(url, isVideo: isVideo, title: title)
}

/// A gallery as a carousel (#30), for the post screen: a large image with the next ones
/// peeking beside it, each opening the full-screen viewer at that image. Feeds use it
/// too unless Settings › Gallery carousel in feeds is off (then `GalleryCarousel`, one
/// image at a time). Kotlin's Material 3 carousel, kept as is on iOS.
struct GalleryM3Carousel: View {
    let images: [GalleryImage]
    var title: String? = nil
    var height: CGFloat = 300
    /// A spoiler / NSFW gallery's label (#165): each image gets its own cover, so you
    /// can still swipe through them; revealing one reveals them all.
    var cover: String? = nil
    /// The post's id: a reveal also counts on its post page / feed card (`RevealedMedia`).
    var revealKey = ""
    /// Shown under the first image until it loads (the Reddit Home card's photo).
    var placeholder: URL? = nil
    /// Its images' corners: Settings › Corner roundness (#283).
    var radius: CGFloat = 28

    @State private var revealed = false

    private func reveal() {
        if revealKey.isEmpty { revealed = true } else { RevealedMedia.shared.insert(revealKey) }
    }

    var body: some View {
        let covered = cover != nil && !revealed && !RevealedMedia.shared.contains(revealKey)
        if !images.isEmpty {
            VStack(alignment: .leading, spacing: 8) {
                KeylineCarousel(
                    items: Array(images.indices),
                    height: height,
                    // One big image, a medium and a small one peeking.
                    keylines: { w in
                        let small: CGFloat = 40, medium = w * 0.2
                        return [w - medium - small - 16, medium, small]
                    },
                    cornerRadius: radius,
                    onTap: { if covered { reveal() } else { app.navigator.openGallery(images, title: title, initialIndex: $0) } },
                    label: { "Image \($0 + 1) of \(images.count)" }
                ) { i in
                    GalleryImageView(url: URL(string: images[i].url), placeholder: i == 0 ? placeholder : nil).zoomSource(galleryKey: revealKey, page: i)
                        // Just the eye: the carousel lays every image out full size and masks
                        // the narrow ones, so a label would be cut off; the caption says it
                        // (only then: no "tap one to view" under every gallery, #256).
                        .overlay { if covered, let cover { MediaCover(label: cover, iconOnly: true) } }
                }
                if covered, let cover {
                    Label("\(cover) · \(images.count) images", systemImage: "photo.on.rectangle")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                        .padding(.leading, 4)
                }
            }
        }
    }
}

/// An inline, swipeable gallery preview with a page counter and dot indicator. Tapping
/// any image opens the full-screen viewer at that index. With `height` it's a
/// fixed-height (cover-cropped) banner instead of sizing to the first image's aspect ratio.
/// A gallery image; the first one shows `placeholder` (already on screen a moment ago)
/// until its own copy loads, instead of a blank.
private struct GalleryImageView: View {
    let url: URL?
    let placeholder: URL?

    var body: some View {
        if let placeholder {
            RemoteImage(url: url) { StandInImage(url: placeholder) }
        } else {
            RemoteImage(url: url)
        }
    }
}

struct GalleryCarousel: View {
    let images: [GalleryImage]
    var title: String? = nil
    var height: CGFloat? = nil
    var radius: CGFloat = 16
    /// A spoiler / NSFW gallery's label (#165): each image gets its own cover, so you
    /// can still swipe through them; revealing one reveals them all.
    var cover: String? = nil
    /// The post's id: a reveal also counts on its post page / feed card (`RevealedMedia`).
    var revealKey = ""
    /// Shown under the first image until it loads (the Reddit Home card's photo).
    var placeholder: URL? = nil

    @State private var page: Int? = 0
    @State private var revealed = false

    private func reveal() {
        if revealKey.isEmpty { revealed = true } else { RevealedMedia.shared.insert(revealKey) }
    }

    private var aspect: CGFloat {
        guard let first = images.first, let w = first.width, let h = first.height, h > 0 else { return 16.0 / 9.0 }
        return min(max(CGFloat(w) / CGFloat(h), 0.5), 2)
    }

    var body: some View {
        if !images.isEmpty {
            pager
                .frame(maxWidth: .infinity)
                .frame(height: height)
                .aspectRatio(height == nil ? aspect : nil, contentMode: .fit)
                .clipShape(.rect(cornerRadius: radius))
                .overlay(alignment: .topTrailing) {
                    Label("\((page ?? 0) + 1)/\(images.count)", systemImage: "photo.on.rectangle")
                        .labelStyle(.titleAndIcon)
                        .font(.caption.bold())
                        .foregroundStyle(.white)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(.black.opacity(0.54), in: .capsule)
                        .padding(8)
                }
                .overlay(alignment: .bottom) {
                    if images.count > 1 {
                        HStack(spacing: 4) {
                            ForEach(images.indices, id: \.self) { i in
                                Circle()
                                    .fill(i == (page ?? 0) ? Color.white : Color.white.opacity(0.54))
                                    .frame(width: 6, height: 6)
                            }
                        }
                        .padding(.bottom, 8)
                        .allowsHitTesting(false)
                    }
                }
        }
    }

    private var pager: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            LazyHStack(spacing: 0) {
                ForEach(images.indices, id: \.self) { i in
                    Button {
                        if cover != nil && !revealed && !RevealedMedia.shared.contains(revealKey) { reveal() } else { app.navigator.openGallery(images, title: title, initialIndex: i) }
                    } label: {
                        // Gallery images are full size (often 12MP photos): RemoteImage
                        // decodes them to the slot.
                        GalleryImageView(url: URL(string: images[i].url), placeholder: i == 0 ? placeholder : nil).zoomSource(galleryKey: revealKey, page: i)
                            .overlay { if let cover, !revealed, !RevealedMedia.shared.contains(revealKey) { MediaCover(label: cover) } }
                    }
                    .buttonStyle(.plain)
                    .containerRelativeFrame(.horizontal)
                    .id(i)
                }
            }
            .scrollTargetLayout()
        }
        .scrollTargetBehavior(.paging)
        .scrollPosition(id: $page)
    }
}

/// Wraps media with a blur + "NSFW" label until tapped to reveal. When `blur` is false it
/// renders `content` unchanged.
///
/// Given Reddit's pre-blurred copy (`blurredImageUrl`) it just draws that: a live blur
/// re-renders the media on every frame, which is one of the most expensive things a
/// scrolling list can do. Without one it covers the media with a solid fill, for the
/// same reason. While covered, inline videos inside don't autoplay (`mediaCovered`).
///
/// `id` names the item shown (a post's id in a feed cell): a reveal belongs to that
/// id only, so a reused cell showing another post starts covered in the very same
/// frame, without `.id(...)` tearing down (and reloading) the media inside.
struct NsfwBlur<Content: View>: View {
    let blur: Bool
    var blurredImageUrl: String? = nil
    var label = "NSFW"
    var id = ""
    /// The media's own corner radius, so the cover's corners match it (#165).
    var radius: CGFloat = 16
    @ViewBuilder let content: () -> Content

    // Not persisted: like Flutter, an item scrolled away and back is blurred again.
    // Keyed by `id` rather than a plain Bool: cell reuse would otherwise carry a
    // reveal over to the next post in the same cell (and onChange would let it show
    // uncovered for a frame).
    @State private var revealedId: String?

    var body: some View {
        Group {
            if !blur || revealedId == id || RevealedMedia.shared.contains(id) {
                content()
            } else {
                ZStack {
                    // Kept (hidden) for its size, and so the reveal paints at once.
                    content()
                        .environment(\.mediaCovered, true)
                        .hidden()
                    Group {
                        if let blurredImageUrl {
                            RemoteImage(url: URL(string: blurredImageUrl)) { Color.black }
                        } else {
                            Color(.darkGray)
                        }
                    }
                    Color.black.opacity(0.25)
                    CoverLabel(label: label)
                }
                .clipShape(.rect(cornerRadius: radius))
                .contentShape(Rectangle())
                .onTapGesture { if id.isEmpty { revealedId = id } else { RevealedMedia.shared.insert(id) } }
            }
        }
        .onDisappear { revealedId = nil }
    }
}

/// The eye and "NSFW · tap to view" on covered media; just the eye where it doesn't fit.
private struct CoverLabel: View {
    let label: String
    var iconOnly = false

    var body: some View {
        if iconOnly {
            Image(systemName: "eye.slash.fill").font(.system(size: 28)).foregroundStyle(.white)
        } else {
            full
        }
    }

    private var full: some View {
        ViewThatFits {
            VStack(spacing: 8) {
                Image(systemName: "eye.slash.fill").font(.system(size: 28))
                Text("\(label) · tap to view").bold().multilineTextAlignment(.center)
            }
            Image(systemName: "eye.slash.fill").font(.system(size: 22))
        }
        .foregroundStyle(.white)
        .padding(8)
    }
}

/// A gallery image's cover (#165): a solid fill (a live blur per image would cost every
/// scroll frame) with the label.
private struct MediaCover: View {
    let label: String
    var iconOnly = false

    var body: some View {
        ZStack {
            Color(.darkGray)
            Color.black.opacity(0.25)
            CoverLabel(label: label, iconOnly: iconOnly)
        }
    }
}

/// Spoiler / NSFW posts revealed, by post id: one reveal covers the feed card and the
/// post page. Until a feed is refreshed, which covers them again (#535).
@MainActor @Observable final class RevealedMedia {
    static let shared = RevealedMedia()
    private(set) var ids: Set<String> = []

    func contains(_ id: String) -> Bool { !id.isEmpty && ids.contains(id) }
    func insert(_ id: String) { if !id.isEmpty { ids.insert(id) } }
    func clear() { if !ids.isEmpty { ids = [] } }
}

/// The communities marked NSFW whose page is open, under a post or Browse media too: Settings ›
/// Blur NSFW media › Also in NSFW communities, off, doesn't blur their posts meanwhile (#535).
@MainActor @Observable final class OpenNsfwCommunities {
    static let shared = OpenNsfwCommunities()
    private(set) var names: [String] = []

    func open(_ name: String) { names.append(name) }
    func close(_ name: String) { if let i = names.firstIndex(of: name) { names.remove(at: i) } }
}

/// Whether [p] is covered for being NSFW (a spoiler is covered anyway).
@MainActor func blursNsfw(_ p: Post) -> Bool {
    let s = app.settings.value
    return p.over18 && s.blurNsfw && (s.blurNsfwInCommunities || !OpenNsfwCommunities.shared.names.contains(p.subreddit.lowercased()))
}
