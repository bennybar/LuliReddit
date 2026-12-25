import UIKit

/// PhotoView's scale state: double-tap cycles initial → covering → original size →
/// initial; after a pinch it goes back to initial.
enum ScaleState {
    case initial, covering, originalSize, zoomed

    var next: ScaleState {
        switch self {
        case .initial: .covering
        case .covering: .originalSize
        case .originalSize, .zoomed: .initial
        }
    }
}

/// A full-resolution image with pinch / double-tap zoom and pan (the PhotoView behaviour
/// of the Flutter build): min scale = contained, max = 4 × covered. While not zoomed its
/// own panning is off, so the pager can page and the viewer can swipe-to-dismiss; while
/// zoomed, UIKit's nested scroll views hand a pan that hits the edge back to the pager.
final class ZoomableImage: UIScrollView, UIScrollViewDelegate {
    private let imageView = UIImageView()
    private let spinner = UIActivityIndicatorView(style: .medium)
    private let broken = UIImageView(image: UIImage(systemName: "photo.badge.exclamationmark"))
    private var imageSize: CGSize?
    private var scaleState = ScaleState.initial
    private var loadTask: Task<Void, Never>?
    private var configuredFor = CGSize.zero
    /// A double-tap's animation is running: its end isn't a pinch's.
    private var stepping = false
    private(set) var isZoomed = false
    var onZoomChanged: (Bool) -> Void = { _ in }

    /// `maxPixelSize`: decode to fit it (0: full size, up to 8192). `placeholder`: a smaller copy to
    /// show until the image is in (a picture's circle, #287).
    init(url: String, maxPixelSize: Int = 0, placeholder: String? = nil) {
        // Full size, but no more than 8192 px a side: a huge scan decoded whole can use
        // more memory than the app is allowed.
        let maxPixelSize = maxPixelSize > 0 ? maxPixelSize : 8192
        super.init(frame: .zero)
        delegate = self
        contentInsetAdjustmentBehavior = .never
        showsHorizontalScrollIndicator = false
        showsVerticalScrollIndicator = false
        decelerationRate = .fast
        isScrollEnabled = false
        addSubview(imageView)
        spinner.color = .white
        spinner.startAnimating()
        addSubview(spinner)
        broken.tintColor = UIColor.white.withAlphaComponent(0.6)
        broken.isHidden = true
        addSubview(broken)
        guard let parsed = URL(string: url) else {
            showFailure()
            return
        }
        // Animated if it is: GIFs play in the viewer.
        if let hit = ImageLoader.shared.cached(url: parsed, maxPixelSize: maxPixelSize, animated: true) {
            show(hit)
        } else {
            loadTask = Task { [weak self] in
                if let placeholder = placeholder.flatMap(URL.init(string:)) {
                    // From the disk cache in a moment, while the full picture downloads.
                    async let thumb = ImageLoader.shared.image(url: placeholder, maxPixelSize: 512)
                    if let thumb = await thumb, let self, !Task.isCancelled, self.imageView.image == nil { self.show(thumb) }
                }
                let image = await ImageLoader.shared.image(url: parsed, maxPixelSize: maxPixelSize, animated: true)
                guard let self, !Task.isCancelled else { return }
                if let image { self.show(image) } else { self.showFailure() }
            }
        }
    }

    required init?(coder: NSCoder) { fatalError("init(coder:) has not been implemented") }

    deinit { loadTask?.cancel() }

    private func show(_ image: UIImage) {
        spinner.stopAnimating()
        spinner.isHidden = true
        imageView.image = image
        // One zoom unit is one image pixel per point, PhotoView's "original size".
        let size = CGSize(width: image.size.width * image.scale, height: image.size.height * image.scale)
        imageSize = size
        imageView.frame = CGRect(origin: .zero, size: size)
        contentSize = size
        configuredFor = .zero
        setNeedsLayout()
    }

    private func showFailure() {
        spinner.stopAnimating()
        spinner.isHidden = true
        broken.isHidden = false
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        spinner.center = CGPoint(x: bounds.midX, y: bounds.midY)
        broken.frame = CGRect(x: bounds.midX - 24, y: bounds.midY - 24, width: 48, height: 48)
        if bounds.size != configuredFor { configureZoom() }
    }

    /// Back to contained, for a new image or a new window size (rotation).
    private func configureZoom() {
        guard let imageSize, imageSize.width > 0, imageSize.height > 0, bounds.width > 0, bounds.height > 0 else { return }
        configuredFor = bounds.size
        let fit = min(bounds.width / imageSize.width, bounds.height / imageSize.height)
        minimumZoomScale = fit
        maximumZoomScale = fit * max(coveringScale(fit: fit) * 4, 3)
        zoomScale = fit
        scaleState = .initial
        updateZoomed()
        centre()
        contentOffset = CGPoint(x: -contentInset.left, y: -contentInset.top)
    }

    /// Relative to contained: the scale at which the image covers the whole screen.
    private func coveringScale(fit: CGFloat) -> CGFloat {
        guard let imageSize else { return 1 }
        return max(bounds.width / (imageSize.width * fit), bounds.height / (imageSize.height * fit))
    }

    /// The scale (relative to contained) for a PhotoView scale state, clamped to min/max.
    private func scale(for state: ScaleState) -> CGFloat {
        let fit = minimumZoomScale
        guard fit > 0 else { return 1 }
        let raw: CGFloat = switch state {
        case .initial, .zoomed: 1
        case .covering: coveringScale(fit: fit)
        case .originalSize: 1 / fit
        }
        return min(max(raw, 1), maximumZoomScale / fit)
    }

    /// PhotoView's nextScaleState: step through the cycle, skipping states that land on
    /// the current scale. Unlike PhotoView (which re-centres) it zooms into the tapped
    /// point, as Photos does.
    func doubleTapped(at point: CGPoint) {
        guard imageSize != nil else { return }
        func same(_ a: CGFloat, _ b: CGFloat) -> Bool { abs(a - b) < 0.001 }
        let current = scaleState
        var next = current.next
        var nextScale = scale(for: next)
        if current != .zoomed {
            let original = scale(for: current)
            var previous: CGFloat
            nextScale = original
            next = current
            repeat {
                previous = nextScale
                next = next.next
                nextScale = scale(for: next)
            } while same(previous, nextScale) && next != current
            if same(original, nextScale) { return }
        }
        scaleState = next
        stepping = true
        let target = nextScale * minimumZoomScale
        if next == .initial {
            setZoomScale(target, animated: true)
        } else {
            let centre = imageView.convert(point, from: self)
            let size = CGSize(width: bounds.width / target, height: bounds.height / target)
            zoom(to: CGRect(x: centre.x - size.width / 2, y: centre.y - size.height / 2, width: size.width, height: size.height), animated: true)
        }
    }

    // One-finger zoom: the tapped point (in the image) and where it sits on screen.
    private var slideAnchor: CGPoint = .zero
    private var slideOnScreen: CGPoint = .zero
    private var slideStartScale: CGFloat = 1

    /// The second tap of a double-tap went down at `point` and stays down: sliding zooms.
    func beginSlideZoom(at point: CGPoint) {
        slideAnchor = imageView.convert(point, from: self)
        slideOnScreen = CGPoint(x: point.x - contentOffset.x, y: point.y - contentOffset.y)
        slideStartScale = zoomScale
        panGestureRecognizer.isEnabled = false
    }

    /// Down zooms in, up zooms out (as Google Maps and Photos): `dy` points doubles or halves
    /// it per 120, about the tapped point.
    func slideZoom(dy: CGFloat) {
        guard imageSize != nil, minimumZoomScale > 0 else { return }
        scaleState = .zoomed
        zoomScale = min(max(slideStartScale * pow(2, dy / 120), minimumZoomScale), maximumZoomScale)
        let p = imageView.convert(slideAnchor, to: self)
        let minX = -contentInset.left, minY = -contentInset.top
        let maxX = max(minX, contentSize.width - bounds.width), maxY = max(minY, contentSize.height - bounds.height)
        contentOffset = CGPoint(x: min(max(p.x - slideOnScreen.x, minX), maxX), y: min(max(p.y - slideOnScreen.y, minY), maxY))
    }

    func endSlideZoom() {
        panGestureRecognizer.isEnabled = true
        if zoomScale / minimumZoomScale < 1.02 {
            zoomScale = minimumZoomScale
            scaleState = .initial
        }
    }

    /// A page the pager has left starts over.
    func resetZoom() {
        guard zoomScale != minimumZoomScale else { return }
        zoomScale = minimumZoomScale
        scaleState = .initial
    }

    private func centre() {
        contentInset = UIEdgeInsets(
            top: max(0, (bounds.height - contentSize.height) / 2),
            left: max(0, (bounds.width - contentSize.width) / 2),
            bottom: 0,
            right: 0
        )
    }

    private func updateZoomed() {
        let zoomed = minimumZoomScale > 0 && zoomScale / minimumZoomScale > 1.01
        isScrollEnabled = zoomed
        guard zoomed != isZoomed else { return }
        isZoomed = zoomed
        onZoomChanged(zoomed)
    }

    func viewForZooming(in scrollView: UIScrollView) -> UIView? { imageView }

    func scrollViewDidZoom(_ scrollView: UIScrollView) {
        centre()
        updateZoomed()
    }

    func scrollViewDidEndZooming(_ scrollView: UIScrollView, with view: UIView?, atScale scale: CGFloat) {
        if stepping {
            stepping = false
            return
        }
        scaleState = scale / minimumZoomScale < 1.02 ? .initial : .zoomed
        if scaleState == .initial { zoomScale = minimumZoomScale }
    }
}

/// Only takes a mostly horizontal drag: anything else is the swipe-to-dismiss.
private final class PagerScrollView: UIScrollView {
    override func gestureRecognizerShouldBegin(_ gesture: UIGestureRecognizer) -> Bool {
        if gesture === panGestureRecognizer {
            let v = panGestureRecognizer.velocity(in: self)
            if abs(v.y) > abs(v.x) { return false }
        }
        return super.gestureRecognizerShouldBegin(gesture)
    }
}

/// The pages of the image and gallery viewers. A single image is a pager of one. Keeps
/// the neighbours loaded (Kotlin's `beyondViewportPageCount = 1`) and nothing further.
final class ZoomablePager: DismissableContentView, UIScrollViewDelegate {
    private let urls: [String]
    private let placeholder: String?
    private let maxPixelSize: Int
    private let scroll = PagerScrollView()
    private var pages: [Int: ZoomableImage] = [:]
    private var index: Int
    private var laidOutFor = CGSize.zero
    private let onPageChanged: (Int) -> Void

    init(urls: [String], initialIndex: Int, placeholder: String? = nil, state: DismissState, maxPixelSize: Int = 0, onPageChanged: @escaping (Int) -> Void) {
        self.urls = urls
        self.placeholder = placeholder
        self.maxPixelSize = maxPixelSize
        self.index = min(max(initialIndex, 0), urls.count - 1)
        self.onPageChanged = onPageChanged
        super.init(state: state)
        scroll.delegate = self
        scroll.isPagingEnabled = true
        scroll.isDirectionalLockEnabled = true
        scroll.contentInsetAdjustmentBehavior = .never
        scroll.showsHorizontalScrollIndicator = false
        scroll.showsVerticalScrollIndicator = false
        scroll.alwaysBounceHorizontal = urls.count > 1
        contentRoot.addSubview(scroll)
        // A swipe from the very edge is the back gesture, not a page.
        scroll.panGestureRecognizer.require(toFail: edgePan)

        // Double-tap, and double-tap-hold-slide (one-finger zoom): a tap, then a press held
        // from the start. Released without sliding it's the double-tap.
        tapThenPress.numberOfTapsRequired = 1
        tapThenPress.minimumPressDuration = 0
        tapThenPress.addTarget(self, action: #selector(tapThenPressed))
        addGestureRecognizer(tapThenPress)
        singleTap.require(toFail: tapThenPress)
    }

    private let tapThenPress = UILongPressGestureRecognizer()
    private var pressStart: CGPoint = .zero
    private var sliding = false

    override var blocksDismiss: Bool { tapThenPress.state == .began || tapThenPress.state == .changed }

    required init?(coder: NSCoder) { fatalError("init(coder:) has not been implemented") }

    @objc private func tapThenPressed(_ gesture: UILongPressGestureRecognizer) {
        guard let page = pages[index] else { return }
        let y = gesture.location(in: self).y
        switch gesture.state {
        case .began:
            pressStart = gesture.location(in: self)
            sliding = false
            page.beginSlideZoom(at: gesture.location(in: page))
        case .changed:
            if !sliding, abs(y - pressStart.y) > 10 { sliding = true }
            if sliding { page.slideZoom(dy: y - pressStart.y) }
        case .ended:
            page.endSlideZoom()
            if !sliding { page.doubleTapped(at: gesture.location(in: page)) }
        default:
            page.endSlideZoom()
        }
    }

    override func layoutSubviews() {
        super.layoutSubviews()
        guard contentRoot.bounds.size != laidOutFor, contentRoot.bounds.width > 0 else { return }
        laidOutFor = contentRoot.bounds.size
        // Rotation: same page, new geometry. Setting the offset below mustn't read as a swipe.
        scroll.delegate = nil
        scroll.frame = contentRoot.bounds
        scroll.contentSize = CGSize(width: laidOutFor.width * CGFloat(urls.count), height: laidOutFor.height)
        scroll.contentOffset = CGPoint(x: laidOutFor.width * CGFloat(index), y: 0)
        scroll.delegate = self
        for (i, page) in pages { page.frame = frame(ofPage: i) }
        tile()
    }

    private func frame(ofPage i: Int) -> CGRect {
        CGRect(x: laidOutFor.width * CGFloat(i), y: 0, width: laidOutFor.width, height: laidOutFor.height)
    }

    private func tile() {
        let wanted = max(index - 1, 0)...min(index + 1, urls.count - 1)
        for (i, page) in pages where !wanted.contains(i) {
            page.removeFromSuperview()
            pages[i] = nil
        }
        for i in wanted where pages[i] == nil {
            let page = ZoomableImage(url: urls[i], maxPixelSize: maxPixelSize, placeholder: i == index ? placeholder : nil)
            page.frame = frame(ofPage: i)
            page.onZoomChanged = { [weak self] zoomed in
                if let self, i == self.index { self.state.zoomed = zoomed }
            }
            scroll.addSubview(page)
            pages[i] = page
        }
    }

    func scrollViewDidScroll(_ scrollView: UIScrollView) {
        guard laidOutFor.width > 0 else { return }
        let page = min(max(Int((scrollView.contentOffset.x / laidOutFor.width).rounded()), 0), urls.count - 1)
        guard page != index else { return }
        index = page
        state.zoomed = pages[page]?.isZoomed ?? false
        onPageChanged(page)
        tile()
    }

    func scrollViewDidEndDecelerating(_ scrollView: UIScrollView) {
        for (i, page) in pages where i != index { page.resetZoom() }
    }
}
