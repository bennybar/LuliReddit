import AVFoundation
import SwiftUI

/// The state of a full-screen video. Built before the viewer opens and owned by its
/// controller, so leaving always releases the player, even mid-load.
@MainActor @Observable final class VideoViewerModel {
    let url: String
    let title: String?
    let downloadUrl: String?
    let externalUrl: String?
    /// A GIF's mp4, which has no sound: the audio session is left alone, and no mute button (#323).
    let gif: Bool
    let dismiss: DismissState
    @ObservationIgnored let player: AVPlayer
    /// The feed card's own player (see `InlineVideoPool.borrow`): given back on close, not torn down.
    @ObservationIgnored private let borrowed: Bool

    var muted = app.settings.value.viewerMuted
    /// Playback speed (#260): each video starts at 1×.
    var speed: Float = 1
    var error: String?
    var ready = false
    var playing = false
    /// Stopped at the end (Loop videos off, #156): the play button replays.
    var ended = false
    var hideTick = 0
    var position = 0.0
    var duration = 0.0
    var buffered = 0.0

    /// Playing, or meant to be: what returning from the background restores.
    @ObservationIgnored private var wanted = true
    @ObservationIgnored private var resumeAfterBackground = false
    /// Paused only while the audio session switches (see `toggleMute`): still "playing".
    @ObservationIgnored private var switchingSession = false
    @ObservationIgnored private var observations: [NSKeyValueObservation] = []
    @ObservationIgnored private var observers: [NSObjectProtocol] = []
    /// The address playing now: the video's other ones are tried in turn when it fails (#371).
    @ObservationIgnored private var playingSrc: String
    /// A RedGifs clip's address was asked for again after it failed: once (and once more per Retry).
    @ObservationIgnored private var reresolved = false
    @ObservationIgnored private var released = false

    init(url: String, title: String?, downloadUrl: String?, externalUrl: String?, gif: Bool = false, close: @escaping () -> Void) {
        self.url = url
        self.title = title
        self.downloadUrl = downloadUrl
        self.externalUrl = externalUrl
        self.gif = gif
        playingSrc = url
        dismiss = DismissState(close: close)
        // Settings › Open videos without controls (#365): just the video until a tap.
        dismiss.showControls = !app.settings.value.viewerControlsHidden
        let pool = app.media.inlinePlayer
        // The clip playing in the feed: carry on with it, from the same frame and with
        // nothing downloaded again.
        if let lent = pool.borrow(url) {
            player = lent
            borrowed = true
            ready = true
        } else {
            player = AVPlayer()
            borrowed = false
            player.actionAtItemEnd = .none
            observers.append(observeVideoEnd(of: player))
        }
        // Settings › Loop videos (#156); a GIF always loops. Off, it stops at the end
        // (a clip borrowed from the feed is rewound by the feed's loop; it stops there).
        if !gif && !app.settings.value.loopVideos {
            observers.append(NotificationCenter.default.addObserver(forName: AVPlayerItem.didPlayToEndTimeNotification, object: nil, queue: .main) { [weak self] note in
                MainActor.assumeIsolated {
                    guard let self, note.object as? AVPlayerItem === self.player.currentItem else { return }
                    self.wanted = false
                    self.player.pause()
                    self.ended = true
                    // The replay button, even when it opened without controls (as on Android).
                    self.dismiss.showControls = true
                }
            })
        }
        player.isMuted = muted
        // Muted, it leaves the audio session alone, so the user's music keeps playing.
        VideoAudio.shared.setAudible(!muted && !gif)
        observe()
        if borrowed {
            player.play()
            hideTick += 1
            refreshTimes()
        } else if !load(url, startAt: pool.position(url)) { // carrying on from where the feed card was
            error = videoErrorText(nil)
        }
    }

    /// Starts `source` from `startAt`; false if it isn't a playable address.
    @discardableResult private func load(_ source: String, startAt: CMTime?) -> Bool {
        guard let asset = videoAsset(source) else { return false }
        playingSrc = source
        // Not ready again until this address is: that's when it's moved to `startAt`.
        ready = false
        let item = AVPlayerItem(asset: asset)
        observations.append(item.observe(\.status) { [weak self] item, _ in
            DispatchQueue.main.async { MainActor.assumeIsolated { self?.itemStatusChanged(item, startAt: startAt) } }
        })
        player.replaceCurrentItem(with: item)
        player.play()
        return true
    }

    private func observe() {
        observations.append(player.observe(\.timeControlStatus, options: [.initial]) { [weak self] player, _ in
            let on = player.timeControlStatus != .paused
            DispatchQueue.main.async { MainActor.assumeIsolated { self?.playing = on } }
        })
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
            muted: { [weak self] in self.map { $0.muted || $0.gif } ?? true },
            resume: { [weak self] in
                if self?.wanted == true { self?.player.play() }
            }
        ))
    }

    /// The error screen's Retry: from its first address again (a RedGifs one is asked for
    /// again if it still fails).
    func retry() {
        error = nil
        reresolved = false
        let at = player.currentTime()
        if !load(url, startAt: at.isNumeric && at.seconds > 0 ? at : nil) { error = videoErrorText(nil) }
    }

    private func itemStatusChanged(_ item: AVPlayerItem, startAt: CMTime?) {
        switch item.status {
        case .failed:
            Analytics.mediaError(host: (item.asset as? AVURLAsset)?.url.host, type: "video")
            // From where it stopped, when it failed part way through.
            let played = player.currentTime()
            let at = played.isNumeric && played.seconds > 0 ? played : startAt
            // Reddit refused its stream (#371, an HLS playlist answering 403): its plain
            // mp4 of the same video, silent but better than nothing; RedGifs' SD file when
            // the HD one is more than the phone can decode (#469). Then giving up.
            if item === player.currentItem, let next = VideoFallbacks.next(url, playingSrc), load(next, startAt: at) { return }
            if !reresolved, let page = externalUrl, Redgifs.id(page) != nil, item === player.currentItem {
                // RedGifs' addresses stop working after a while, or on another network:
                // ask for them again, once, before giving up.
                reresolved = true
                Task { [weak self] in
                    await Redgifs.shared.forget(page)
                    let fresh = await Redgifs.shared.resolve(page)
                    guard let self, !self.released else { return }
                    if let fresh, self.load(fresh, startAt: at) { return }
                    self.error = videoErrorText(item.error)
                }
                return
            }
            error = videoErrorText(item.error)
        case .readyToPlay where !ready:
            if let startAt { player.seek(to: startAt, toleranceBefore: .zero, toleranceAfter: .zero) }
            ready = true
            hideTick += 1
            refreshTimes()
        default:
            break
        }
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
        hideTick += 1
    }

    /// The "−10 s" / "+10 s" after a double tap on a side (#379).
    var seekFlash: SeekFlash?

    /// A double tap (or a tap right after one) on the left or right third: 10 s back or forward.
    func seekIn(_ zone: TapZone) {
        seekFlash = nextSeek(seekFlash, zone, now: Date())
        seekBy(Double(zone == .back ? -seekStepSeconds : seekStepSeconds))
    }

    func seekBy(_ seconds: Double) {
        let max = duration > 0 ? duration : Double.greatestFiniteMagnitude
        seek(to: Swift.min(Swift.max(player.currentTime().seconds.finiteOrZero + seconds, 0), max))
    }

    func togglePlay() {
        if ended {
            ended = false
            wanted = true
            player.seek(to: .zero, toleranceBefore: .zero, toleranceAfter: .zero)
            player.play()
            hideTick += 1
            return
        }
        if player.rate != 0 || (wanted && switchingSession) {
            wanted = false
            player.pause()
        } else {
            wanted = true
            player.play()
        }
        hideTick += 1
    }

    func setSpeed(_ s: Float) {
        speed = s
        // `play()` plays at the default rate, so it sticks through pause and replay.
        player.defaultRate = s
        if player.rate != 0 { player.rate = s }
        hideTick += 1
    }

    func toggleMute() {
        muted.toggle()
        player.isMuted = muted
        // Muted gives the session back, so the user's music returns.
        switchingSession = true
        VideoAudio.shared.setAudible(!muted, player: player) { [weak self] in
            self?.switchingSession = false
            if self?.wanted == true { self?.player.play() }
        }
        hideTick += 1
    }

    /// The viewer is gone.
    func release() {
        released = true
        observations.removeAll()
        observers.forEach(NotificationCenter.default.removeObserver)
        observers.removeAll()
        // The feed card's player goes back at 1× (#260).
        player.defaultRate = 1
        if player.rate != 0 { player.rate = 1 }
        if borrowed {
            app.media.inlinePlayer.giveBack()
        } else {
            player.pause()
            player.replaceCurrentItem(with: nil)
        }
    }
}

extension Double {
    var finiteOrZero: Double { isFinite ? self : 0 }
}

/// "01:05", "1:02:03": a clip's position and length, in the viewer and Browse media.
func videoTime(_ seconds: Double) -> String {
    let total = Int(max(seconds, 0))
    let (h, m, s) = (total / 3600, total / 60 % 60, total % 60)
    return h > 0 ? String(format: "%d:%02d:%02d", h, m, s) : String(format: "%02d:%02d", m, s)
}

/// Full-screen video player, with sound unless Settings → Open videos muted.
struct VideoViewer: View {
    let model: VideoViewerModel
    private var state: DismissState { model.dismiss }
    private var link: String { model.externalUrl ?? model.url }
    private var controls: Bool { state.showControls && abs(state.drag) < 8 }

    /// "−10 s" / "+10 s" on the side that was double-tapped, gone shortly after the last tap.
    private func seekFlashView(_ flash: SeekFlash) -> some View {
        let back = flash.zone == .back
        return HStack {
            if !back { Spacer() }
            VStack(spacing: 4) {
                Image(systemName: back ? "backward.fill" : "forward.fill")
                Text(back ? "−\(flash.seconds) s" : "+\(flash.seconds) s").font(.footnote.weight(.semibold)).monospacedDigit()
            }
            .foregroundStyle(.white)
            .padding(18)
            .background(.black.opacity(0.45), in: .circle)
            .padding(.horizontal, 32)
            if back { Spacer() }
        }
        .allowsHitTesting(false)
        .accessibilityHidden(true)
        .task(id: flash) {
            try? await Task.sleep(for: .seconds(seekChain + 0.25))
            if !Task.isCancelled, model.seekFlash == flash { model.seekFlash = nil }
        }
    }

    /// What restarts the auto-hide.
    private struct HideKey: Hashable {
        let controls, playing: Bool
        let tick: Int
    }

    var body: some View {
        ZStack {
            DismissBackground(state: state)
            if let _ = model.error {
                errorView
            } else {
                // Tapping the video only toggles the overlay: it never changes play state.
                VideoSurface(player: model.player, state: state, onShowControls: { model.hideTick += 1 },
                             seekFlash: { model.seekFlash }, onSeek: { model.seekIn($0) })
                    .opacity(model.ready ? 1 : 0)
                    .ignoresSafeArea()
                if !model.ready { ProgressView().tint(.white).controlSize(.large) }
                if let flash = model.seekFlash { seekFlashView(flash) }
            }

            // Playback controls overlay (tap the video to show/hide).
            if model.error == nil, model.ready {
                Color.black.opacity(0.26).ignoresSafeArea().allowsHitTesting(false)
                    .opacity(controls ? 1 : 0)
                centreButtons.opacity(controls ? 1 : 0).allowsHitTesting(controls)
                VStack {
                    Spacer()
                    bottomBar
                }
                .opacity(controls ? 1 : 0)
                .allowsHitTesting(controls)
            }

            VStack {
                ViewerControls(
                    title: model.title,
                    sourceUrl: link,
                    // A direct mp4 for saving; an HLS playlist only when it's Reddit's own,
                    // whose mp4 the save finds from it (#261).
                    downloadUrl: model.downloadUrl.flatMap { $0.contains(".m3u8") && URL(string: $0)?.host != "v.redd.it" ? nil : $0 },
                    downloadIsVideo: true,
                    close: state.close
                )
                Spacer()
            }
            .opacity(controls || model.error != nil ? 1 : 0)
            .allowsHitTesting(controls || model.error != nil)
        }
        .animation(.easeOut(duration: 0.15), value: controls)
        .accessibilityAction(.escape) { state.close() }
        // The screen stays on while a clip plays (#211): watching isn't touching.
        .onChange(of: model.playing, initial: true) { _, on in UIApplication.shared.isIdleTimerDisabled = on }
        .onDisappear { UIApplication.shared.isIdleTimerDisabled = false }
        // Position for the time labels / scrubber, while the controls are up.
        .task(id: controls && model.ready) {
            guard controls && model.ready else { return }
            while !Task.isCancelled {
                model.refreshTimes()
                try? await Task.sleep(for: .milliseconds(200))
            }
        }
        // Only auto-hide while playing; keep controls up when paused.
        .task(id: HideKey(controls: controls, playing: model.playing, tick: model.hideTick)) {
            guard controls, model.playing else { return }
            try? await Task.sleep(for: .seconds(3))
            if !Task.isCancelled { state.showControls = false }
        }
    }

    private var errorView: some View {
        VStack(spacing: 14) {
            Image(systemName: "video.slash")
                .font(.system(size: 44))
                .foregroundStyle(.white.opacity(0.54))
            Text(model.error ?? videoErrorText(nil))
                .multilineTextAlignment(.center)
                .foregroundStyle(.white.opacity(0.7))
            Button("Retry", systemImage: "arrow.clockwise") { model.retry() }
                .buttonStyle(.glassProminent)
                .padding(.top, 6)
            Button("Open in browser", systemImage: "safari") { openExternally(link) }
                .buttonStyle(.glass)
        }
        .padding(28)
    }

    private var centreButtons: some View {
        GlassEffectContainer(spacing: 28) {
            HStack(spacing: 28) {
                ViewerButton(icon: "gobackward.10", label: "Back 10 seconds", size: 56, iconSize: 24) { model.seekBy(-10) }
                ViewerButton(icon: model.ended ? "arrow.counterclockwise" : model.playing ? "pause.fill" : "play.fill", label: model.ended ? "Replay" : "Play/pause", size: 72, iconSize: 32) {
                    model.togglePlay()
                }
                ViewerButton(icon: "goforward.10", label: "Forward 10 seconds", size: 56, iconSize: 24) { model.seekBy(10) }
            }
        }
    }

    /// Bottom: time + draggable scrubber + mute.
    private var bottomBar: some View {
        HStack(spacing: 10) {
            Text(videoTime(model.position)).monospacedDigit()
            Scrubber(position: model.position, duration: model.duration, buffered: model.buffered) { model.seek(to: $0) }
            Text(videoTime(model.duration)).monospacedDigit()
            SpeedMenu(speed: model.speed, onPick: model.setSpeed)
            // A GIF has no sound to turn on (#323).
            if !model.gif {
                Button(action: model.toggleMute) {
                    Image(systemName: model.muted ? "speaker.slash.fill" : "speaker.wave.2.fill")
                        .frame(width: 32, height: 32)
                        .contentShape(Rectangle())
                }
                .accessibilityLabel(model.muted ? "Unmute" : "Mute")
            }
            RotateButton(state: state) { model.hideTick += 1 }
        }
        .font(.caption)
        .foregroundStyle(.white)
        .tint(.white)
        .padding(.horizontal, 14)
        .padding(.vertical, 6)
        .glassEffect(.regular, in: .capsule)
        .padding(.horizontal, 16)
        .padding(.bottom, 12)
    }
}

/// Turns the clip to landscape and back (#496): the viewer's and Browse media's controls.
/// Landscape from portrait, so a wide clip fills the screen with the phone's rotation
/// locked; portrait from landscape, also when the phone turned it, so the button always
/// does something. The viewer holds it there (`MediaViewerController.held`) until it
/// closes, so the rest of the app never stays stuck in landscape.
struct RotateButton: View {
    let state: DismissState
    var onTap: () -> Void = {}

    var body: some View {
        Button {
            (topViewController() as? MediaViewerController)?.held = state.landscape ? .portrait : .landscape
            onTap()
        } label: {
            Image(systemName: state.landscape ? "iphone" : "rotate.right")
                .frame(width: 32, height: 32)
                .contentShape(Rectangle())
        }
        .accessibilityLabel(state.landscape ? "Back to portrait" : "Rotate")
    }
}

/// The playback speeds a video can play at (#260), as Sync offers.
let videoSpeeds: [Float] = [0.5, 1, 1.25, 1.5, 2, 4]

/// "0.5×", "1×", "1.25×", "2×".
func speedLabel(_ speed: Float) -> String {
    let n = speed.rounded() == speed ? String(Int(speed)) : String(speed)
    return n + "×"
}

/// The video's playback speed (#260): its label ("1×", "2×") opening the speeds. Shared by
/// the full-screen viewer and Browse media.
struct SpeedMenu: View {
    let speed: Float
    let onPick: (Float) -> Void

    var body: some View {
        Menu {
            ForEach(videoSpeeds, id: \.self) { s in
                Button {
                    onPick(s)
                } label: {
                    if s == speed { Label(speedLabel(s), systemImage: "checkmark") } else { Text(speedLabel(s)) }
                }
            }
        } label: {
            Text(speedLabel(speed))
                .font(.subheadline.weight(.semibold))
                .monospacedDigit()
                .frame(minWidth: 32, minHeight: 32)
                .contentShape(Rectangle())
        }
        .accessibilityLabel("Playback speed")
        .accessibilityValue(speedLabel(speed))
    }
}

/// A clip's surface. Pinch zooms, one finger pans while zoomed. A double tap on the left or
/// right third seeks 10 s back or forward (#379, the full-screen viewer, which sets
/// `onSeek`); in the middle, and anywhere in Browse media (#494), it zooms in or back out.
class VideoSurfaceView: DismissableContentView {
    let playerLayer = AVPlayerLayer()
    var onShowControls: () -> Void = {}
    var seekFlash: () -> SeekFlash? = { nil }
    var onSeek: ((TapZone) -> Void)?
    let zoomView = UIView()
    private let pinch = UIPinchGestureRecognizer()
    private let zoomPan = UIPanGestureRecognizer()
    private let doubleTap = UITapGestureRecognizer()
    private var scale: CGFloat = 1
    private var offset = CGPoint.zero
    /// What this clip last told `state`: Browse media's pages share one, and a page laid
    /// out beside a zoomed one mustn't call it whole again.
    private var zoomed = false

    override init(state: DismissState) {
        super.init(state: state)
        contentRoot.addSubview(zoomView)
        zoomView.layer.addSublayer(playerLayer)
        pinch.addTarget(self, action: #selector(pinched))
        pinch.delegate = self
        addGestureRecognizer(pinch)
        zoomPan.addTarget(self, action: #selector(zoomPanned))
        zoomPan.delegate = self
        addGestureRecognizer(zoomPan)
        doubleTap.numberOfTapsRequired = 2
        doubleTap.addTarget(self, action: #selector(doubleTapped))
        addGestureRecognizer(doubleTap)
        singleTap.require(toFail: doubleTap)
    }

    required init?(coder: NSCoder) { fatalError("init(coder:) has not been implemented") }

    override func layoutSubviews() {
        super.layoutSubviews()
        CATransaction.begin()
        CATransaction.setDisableActions(true)
        zoomView.bounds = contentRoot.bounds
        zoomView.center = CGPoint(x: contentRoot.bounds.midX, y: contentRoot.bounds.midY)
        playerLayer.frame = zoomView.bounds
        CATransaction.commit()
        applyZoom()
    }

    override func tappedContent() {
        // Another tap right after a seek, on its side, seeks again.
        let zone = TapZone(x: singleTap.location(in: self).x, width: bounds.width)
        if scale <= 1, let onSeek, continuesSeek(seekFlash(), zone, now: Date()) {
            onSeek(zone)
            return
        }
        super.tappedContent()
        if state.showControls { onShowControls() }
    }

    /// Keeps the zoomed video covering the screen: it pans at most to its edges.
    private func applyZoom() {
        let maxX = bounds.width * (scale - 1) / 2, maxY = bounds.height * (scale - 1) / 2
        offset = CGPoint(x: min(max(offset.x, -maxX), maxX), y: min(max(offset.y, -maxY), maxY))
        zoomView.transform = CGAffineTransform(translationX: offset.x, y: offset.y).scaledBy(x: scale, y: scale)
        if zoomed != (scale > 1) {
            zoomed = scale > 1
            state.zoomed = zoomed
        }
    }

    /// Back to whole: Browse media's clip, once paged away from.
    func resetZoom() {
        scale = 1
        offset = .zero
        applyZoom()
    }

    @objc private func pinched(_ g: UIPinchGestureRecognizer) {
        scale = min(max(scale * g.scale, 1), 5)
        g.scale = 1
        if scale <= 1 { offset = .zero }
        applyZoom()
    }

    @objc private func zoomPanned(_ g: UIPanGestureRecognizer) {
        let t = g.translation(in: self)
        g.setTranslation(.zero, in: self)
        offset = CGPoint(x: offset.x + t.x, y: offset.y + t.y)
        applyZoom()
    }

    @objc private func doubleTapped(_ g: UITapGestureRecognizer) {
        let zone = TapZone(x: g.location(in: self).x, width: bounds.width)
        if scale <= 1, zone != .middle, let onSeek {
            onSeek(zone)
            return
        }
        if scale > 1 {
            scale = 1
            offset = .zero
        } else {
            scale = 2.5
            let at = g.location(in: self)
            offset = CGPoint(x: (bounds.midX - at.x) * (scale - 1), y: (bounds.midY - at.y) * (scale - 1))
        }
        UIView.animate(springDuration: 0.3) { applyZoom() }
    }

    override func gestureRecognizerShouldBegin(_ gesture: UIGestureRecognizer) -> Bool {
        // One finger only pans once zoomed in, so it doesn't take the swipe to close.
        if gesture === zoomPan { return scale > 1 || zoomPan.numberOfTouches > 1 }
        return super.gestureRecognizerShouldBegin(gesture)
    }

    @objc func gestureRecognizer(_ a: UIGestureRecognizer, shouldRecognizeSimultaneouslyWith b: UIGestureRecognizer) -> Bool {
        (a === pinch && b === zoomPan) || (a === zoomPan && b === pinch)
    }
}

private struct VideoSurface: UIViewRepresentable {
    let player: AVPlayer
    let state: DismissState
    let onShowControls: () -> Void
    let seekFlash: () -> SeekFlash?
    let onSeek: (TapZone) -> Void

    func makeUIView(context: Context) -> VideoSurfaceView {
        let view = VideoSurfaceView(state: state)
        view.playerLayer.player = player
        view.playerLayer.videoGravity = .resizeAspect
        view.onShowControls = onShowControls
        view.seekFlash = seekFlash
        view.onSeek = onSeek
        return view
    }

    func updateUIView(_ view: VideoSurfaceView, context: Context) {}
}

/// An ~8pt thick progress bar you can tap or drag to seek.
struct Scrubber: View {
    let position: Double
    let duration: Double
    let buffered: Double
    let onSeek: (Double) -> Void

    @State private var dragFraction: Double?

    private func fraction(_ value: Double) -> Double {
        duration > 0 ? min(max(value / duration, 0), 1) : 0
    }

    var body: some View {
        let played = dragFraction ?? fraction(position)
        GeometryReader { geo in
            let width = geo.size.width
            ZStack(alignment: .leading) {
                Capsule().fill(.white.opacity(0.24))
                Capsule().fill(.white.opacity(0.38)).frame(width: width * fraction(buffered))
                Capsule().fill(.white).frame(width: width * played)
            }
            .frame(height: 8)
            .frame(maxHeight: .infinity)
            .contentShape(Rectangle())
            .gesture(
                DragGesture(minimumDistance: 0)
                    .onChanged { dragFraction = min(max($0.location.x / max(width, 1), 0), 1) }
                    .onEnded { _ in
                        if let f = dragFraction, duration > 0 { onSeek(f * duration) }
                        dragFraction = nil
                    }
            )
        }
        .frame(height: 26)
        // A seek bar for screen readers: position read out, swipe up / down to seek.
        .accessibilityElement()
        .accessibilityLabel("Video position")
        .accessibilityValue("\(Int(played * 100)) percent")
        .accessibilityAdjustableAction { direction in
            guard duration > 0 else { return }
            let step = direction == .increment ? 0.1 : -0.1
            onSeek(min(max(fraction(position) + step, 0), 1) * duration)
        }
    }
}

/// What the full-screen player says when a video can't be played at all, by its error
/// (#371: every failure used to say the format wasn't supported).
func videoErrorText(_ error: Error?) -> String {
    guard let error else { return "This video couldn't be played in the app." }
    var chain: [NSError] = []
    var next: NSError? = error as NSError
    while let e = next, chain.count < 5 {
        chain.append(e)
        next = e.userInfo[NSUnderlyingErrorKey] as? NSError
    }
    // CoreMedia's HTTP statuses: -12660 is 403, -12938 is 404.
    let refused = chain.contains { e in
        (e.domain == "CoreMediaErrorDomain" && [-12660, -12938].contains(e.code))
            || e.localizedDescription.contains("HTTP 403") || e.localizedDescription.contains("HTTP 404")
    }
    if refused { return "Reddit didn't let Ilay load this video. It may have been removed, or be restricted." }
    if chain.contains(where: { $0.domain == NSURLErrorDomain }) {
        return "Couldn't load this video. Check your connection and try again."
    }
    let formatCodes = [AVError.Code.fileFormatNotRecognized, .decoderNotFound, .decodeFailed, .failedToParse].map(\.rawValue)
    if chain.contains(where: { $0.domain == AVFoundationErrorDomain && formatCodes.contains($0.code) }) {
        return "This video can't be played in the app: its format isn't supported on this device."
    }
    return "This video couldn't be played in the app."
}
