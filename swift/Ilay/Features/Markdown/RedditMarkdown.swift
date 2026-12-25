import SwiftUI

/// Reddit-flavoured markdown: paragraphs, headings, lists, quotes (accent bar),
/// code, tables, links (`app.navigator.openLink` by default), `>!spoilers!<` (tap to
/// reveal), `^superscript` / `^(words)`, strikethrough.
///
/// Parsing is cached (`RedditMarkdownParser.parse`); inline text is built into one
/// `AttributedString` per paragraph, so links and spoilers don't break the line, and
/// a plain paragraph is just `Text(verbatim:)`: most comments are one of those.
///
/// `media`: `media_metadata` id → URL (`Comment.media`), for `![gif](giphy|…)` and
/// `![img](id)` refs left in the text.
struct RedditMarkdown: View {
    let text: String
    var media: [String: String] = [:]
    var fontSize: CGFloat = 15
    var color: Color? = nil
    /// One text block, ellipsized (previews). Blocks flatten into lines.
    var maxLines: Int? = nil
    var selectable = false
    var onLinkClick: ((String) -> Void)? = nil
    /// With `selectable`: a long press opens the text to select from, with "Quote" in the
    /// selection's menu, handed the selected text (#337).
    var onQuote: ((String) -> Void)? = nil

    /// Follows Dynamic Type, which `Settings.textScale` drives (see `ilayTheme`).
    @ScaledMetric(relativeTo: .body) private var dynamicScale: CGFloat = 1
    // Cells are reused: both are kept with the text they belong to, and a new text
    // ignores them (Kotlin's `remember(text)`).
    @State private var revealed: (text: String, spoilers: Set<Int>) = ("", [])
    @State private var parsedLate: (text: String, doc: MdDocument)?

    /// Up to here a parse takes a fraction of a frame (see the performance test), so a
    /// missed cache is parsed right here: the cell gets its real height on its first
    /// pass, instead of a jump. Longer bodies are parsed off the main actor.
    private static let parseInlineLimit = 4096

    private var document: MdDocument? {
        if let parsedLate, parsedLate.text == text { return parsedLate.doc }
        if let hit = RedditMarkdownParser.cached(text) { return hit }
        return text.utf8.count <= Self.parseInlineLimit ? RedditMarkdownParser.parse(text) : nil
    }

    var body: some View {
        if selectable, let onQuote {
            // Android adds Quote to the selection's own menu. Here a text's selection is the
            // whole paragraph and its menu can't be added to, so a long press opens the text
            // in the sheet a comment's "Select text" does, where a part of it can be quoted.
            styled
                .contentShape(.rect)
                .onLongPressGesture {
                    UIImpactFeedbackGenerator(style: .light).impactOccurred()
                    showSelectText(text, onQuote: onQuote)
                }
        } else if selectable {
            styled.textSelection(.enabled)
        } else {
            styled
        }
    }

    private var styled: some View {
        let size = fontSize * dynamicScale
        return Group {
            if let doc = document {
                if doc.spoilerCount > 0 {
                    content(doc, size: size).textRenderer(SpoilerRenderer())
                } else {
                    content(doc, size: size)
                }
            } else {
                // A long body's first frame: its raw text, about the right height.
                Text(verbatim: text)
                    .lineLimit(maxLines)
                    .task(id: text) {
                        let text = text
                        let doc = await Task.detached(priority: .userInitiated) { RedditMarkdownParser.parse(text) }.value
                        parsedLate = (text, doc)
                    }
            }
        }
        .font(.system(size: size))
        .lineSpacing(size * MdMetrics.lineSpacing)
        .foregroundColor(color)
        .environment(\.openURL, OpenURLAction { url in
            guard let action = MdAction(url) else { return .systemAction }
            switch action {
            case .link(let href):
                if let onLinkClick { onLinkClick(href) } else { app.navigator.openLink(href) }
            case .reveal(let index):
                let current = revealed.text == text ? revealed.spoilers : []
                revealed = (text, current.union([index]))
            }
            return .handled
        })
    }

    @ViewBuilder private func content(_ doc: MdDocument, size: CGFloat) -> some View {
        let context = MdContext(size: size, media: media, revealed: revealed.text == text ? revealed.spoilers : [])
        if let maxLines {
            // Previews: one text block, ellipsized.
            context.text(flattenInlines(doc.blocks))
                .lineLimit(maxLines)
                .truncationMode(.tail)
        } else if doc.isRtl {
            // Hebrew / Arabic / Persian text reads from the right: lay the blocks out
            // right-to-left (alignment, list bullets, quote bar), not just the glyphs.
            // Full width, so the text can sit against the right edge.
            MdBlocks(blocks: doc.blocks, context: context)
                .frame(maxWidth: .infinity, alignment: .leading)
                .environment(\.layoutDirection, .rightToLeft)
        } else {
            MdBlocks(blocks: doc.blocks, context: context)
        }
    }
}

enum MdMetrics {
    /// Kotlin's 1.45em line height, on top of SF's own (about 1.2em).
    static let lineSpacing: CGFloat = 0.25
    /// Reddit's `# … ######` over the 15pt body, as Kotlin's type scale gives them.
    static let headingScale: [CGFloat] = [1.6, 1.47, 1.07, 1.07, 1.07, 1.07]
    static let codeBackground = Color(uiColor: .tertiarySystemFill)
    /// Opaque: with a translucent colour the text would show through its own background.
    static let spoilerHidden = Color(uiColor: .systemGray)
    static let spoilerRevealed = Color(uiColor: .tertiarySystemFill)
    static let spoilerCorner: CGFloat = 5
    /// Downsample size of inline images: the widest iPhone screen, in pixels.
    static let imagePixels = 1320
}

/// Marks a spoiler's text for `SpoilerRenderer`.
private struct SpoilerBox: TextAttribute {
    let hidden: Bool
}

/// Marks a link's text, so `MdText` can find where it is drawn.
private struct LinkRun: TextAttribute {
    let href: String
}

/// Spoilers as one rounded box per line they cover (#517): solid, with the text left
/// out, until tapped; a light tint once shown. Only set on a text that has spoilers.
private struct SpoilerRenderer: TextRenderer {
    func draw(layout: Text.Layout, in ctx: inout GraphicsContext) {
        for line in layout {
            // A spoiler split into runs (a bold word, a link) is one box.
            var boxes: [(rect: CGRect, hidden: Bool)] = []
            for run in line {
                guard let box = run[SpoilerBox.self] else { continue }
                let r = run.typographicBounds.rect
                if let last = boxes.last, last.hidden == box.hidden,
                   abs(last.rect.maxX - r.minX) < 1 || abs(r.maxX - last.rect.minX) < 1 {
                    boxes[boxes.count - 1].rect = last.rect.union(r)
                } else {
                    boxes.append((r, box.hidden))
                }
            }
            for b in boxes {
                ctx.fill(
                    Path(roundedRect: b.rect.insetBy(dx: -1, dy: 0), cornerRadius: MdMetrics.spoilerCorner),
                    with: .color(b.hidden ? MdMetrics.spoilerHidden : MdMetrics.spoilerRevealed)
                )
            }
            for run in line where run[SpoilerBox.self]?.hidden != true { ctx.draw(run) }
        }
    }
}

/// What a tap on a run means, carried in its link. A real destination can be
/// anything (malformed links are common) and `URL` wouldn't take it, so it travels
/// percent-encoded in our own scheme and the caller gets the text as written.
private enum MdAction {
    case link(String)
    case reveal(Int)

    private static let scheme = "ilaymd"

    var url: URL? {
        switch self {
        case .link(let href):
            let encoded = href.addingPercentEncoding(withAllowedCharacters: .alphanumerics) ?? ""
            return URL(string: "\(Self.scheme)://link?\(encoded)")
        case .reveal(let index):
            return URL(string: "\(Self.scheme)://spoiler?\(index)")
        }
    }

    init?(_ url: URL) {
        guard url.scheme == Self.scheme, let query = url.query(percentEncoded: true) else { return nil }
        if url.host == "spoiler" {
            guard let index = Int(query) else { return nil }
            self = .reveal(index)
        } else {
            self = .link(query.removingPercentEncoding ?? query)
        }
    }
}

private struct MdContext {
    let size: CGFloat
    let media: [String: String]
    let revealed: Set<Int>

    /// `size`/`weight` are set for a run only where they differ from the view's font,
    /// which keeps a plain run's attributes empty.
    func linked(_ inlines: [MdInline], size runSize: CGFloat? = nil, weight: Font.Weight? = nil) -> MdText {
        MdText(text: text(inlines, size: runSize, weight: weight), hasLinks: inlines.contains { $0.link != nil })
    }

    func text(_ inlines: [MdInline], size runSize: CGFloat? = nil, weight: Font.Weight? = nil) -> Text {
        if inlines.count == 1, runSize == nil, weight == nil, let only = inlines.first,
           only.style.isEmpty, only.link == nil, only.spoiler < 0 {
            return Text(verbatim: only.text)
        }
        // The parse is cached, but building the runs (fonts, links, spoilers) again on
        // every cell bind was most of a comment's configure cost while scrolling.
        let key = MdTextKey(MdTextKey.Fields(
            inlines: inlines, size: size, runSize: runSize, weight: weight, revealed: revealed
        ))
        if let hit = Self.built.object(forKey: key) { return hit.text }
        let base = runSize ?? size
        // A spoiler is its own Text carrying `SpoilerBox`, so `SpoilerRenderer` can find it,
        // and a link one carrying `LinkRun`, for `MdText`; the rest is joined into plain
        // stretches between them.
        var parts: [Text] = []
        var out = AttributedString()
        var outSpoiler = -1
        var outLink: String?
        func flush() {
            guard !out.characters.isEmpty else { return }
            var t = Text(out)
            if outSpoiler >= 0 { t = t.customAttribute(SpoilerBox(hidden: !revealed.contains(outSpoiler))) }
            if let outLink { t = t.customAttribute(LinkRun(href: outLink)) }
            parts.append(t)
            out = AttributedString()
        }
        for r in inlines {
            // A hidden spoiler's tap reveals it: no link yet.
            let link = r.spoiler >= 0 && !revealed.contains(r.spoiler) ? nil : r.link
            if r.spoiler != outSpoiler || link != outLink {
                flush()
                outSpoiler = r.spoiler
                outLink = link
            }
            var run = AttributedString(r.text)
            if !r.style.isEmpty || runSize != nil || weight != nil {
                let scale: CGFloat = r.has(.sup) ? 0.75 : r.has(.code) ? 0.9 : 1
                var font = Font.system(
                    size: base * scale,
                    weight: r.has(.bold) ? .bold : weight ?? .regular,
                    design: r.has(.code) ? .monospaced : .default
                )
                if r.has(.italic) { font = font.italic() }
                run.font = font
                if r.has(.strike) { run.strikethroughStyle = .single }
                if r.has(.code) { run.backgroundColor = MdMetrics.codeBackground }
                if r.has(.sup) { run.baselineOffset = base * 0.35 }
            }
            if r.spoiler >= 0, !revealed.contains(r.spoiler) {
                // SpoilerRenderer draws its box and leaves its glyphs out, emojis
                // included (a text colour doesn't hide those, #517).
                run.link = MdAction.reveal(r.spoiler).url
            } else if let href = r.link {
                run.link = MdAction.link(href).url
            }
            out.append(run)
        }
        flush()
        let text = parts.dropFirst().reduce(parts.first ?? Text(verbatim: "")) { Text("\($0)\($1)") }
        Self.built.setObject(MdTextKey.Built(text), forKey: key)
        return text
    }

    /// Built paragraphs, by everything that goes into them. The colours are dynamic
    /// (`UIColor`), so a theme change doesn't need its own key.
    private static let built: NSCache<MdTextKey, MdTextKey.Built> = {
        let c = NSCache<MdTextKey, MdTextKey.Built>()
        c.countLimit = 2000
        return c
    }()

    /// A ref from `media_metadata`, or a picker GIF Reddit sent with no URL.
    func imageURL(_ ref: String) -> URL? {
        if ref.hasPrefix("http") { return URL(string: ref) }
        return (media[ref] ?? giphyUrl(ref)).flatMap(URL.init(string:))
    }
}

/// A block's text. On a link the press is the link's own (#451): a tap opens it as
/// before, a long press offers Copy / Share / Open in browser (the address is often
/// hidden behind its words) instead of the row's menu or a text selection. The text's
/// layout says where its links are drawn; a text without links is left as it is.
private struct MdText: View {
    let text: Text
    let hasLinks: Bool

    @Environment(\.openURL) private var openURL

    var body: some View {
        if hasLinks {
            text.overlayPreferenceValue(Text.LayoutKey.self) { layouts in
                GeometryReader { geo in
                    let areas = Self.areas(layouts, geo)
                    ForEach(areas.indices, id: \.self) { i in
                        MdLinkArea(href: areas[i].href) {
                            if let target = MdAction.link(areas[i].href).url { openURL(target) }
                        }
                        .frame(width: areas[i].rect.width, height: areas[i].rect.height)
                        .position(x: areas[i].rect.midX, y: areas[i].rect.midY)
                    }
                }
            }
        } else {
            text
        }
    }

    /// Each link's box on each line it covers; a link split into runs (a bold word) is one box.
    private static func areas(_ layouts: Text.LayoutKey.Value, _ geo: GeometryProxy) -> [(rect: CGRect, href: String)] {
        var out: [(rect: CGRect, href: String)] = []
        for anchored in layouts {
            let origin = geo[anchored.origin]
            for line in anchored.layout {
                for run in line {
                    guard let link = run[LinkRun.self] else { continue }
                    let r = run.typographicBounds.rect.offsetBy(dx: origin.x, dy: origin.y)
                    if let last = out.last, last.href == link.href, last.rect.maxY > r.minY, r.maxY > last.rect.minY,
                       abs(last.rect.maxX - r.minX) < 1 || abs(r.maxX - last.rect.minX) < 1 {
                        out[out.count - 1].rect = last.rect.union(r)
                    } else {
                        out.append((r, link.href))
                    }
                }
            }
        }
        return out
    }
}

/// A link's box over its text, taking its tap and its long press. A UIKit view, so the
/// press can be kept from what's around it: the thread's list asks for it by class too.
private struct MdLinkArea: UIViewRepresentable {
    let href: String
    let onTap: () -> Void

    final class Coordinator: NSObject, UIGestureRecognizerDelegate {
        var href = ""
        var onTap: () -> Void = {}

        @objc func tapped() { onTap() }

        @objc func held(_ press: UILongPressGestureRecognizer) {
            guard press.state == .began else { return }
            UIImpactFeedbackGenerator(style: .light).impactOccurred()
            showLinkActionsSheet(href)
        }

        /// Everything else under the finger (the row's tap to collapse, its menu, a text
        /// selection) waits for these two, and doesn't happen once one of them has.
        /// A scroll starting on the link: let it go.
        func gestureRecognizer(_ gestureRecognizer: UIGestureRecognizer, shouldBeRequiredToFailBy other: UIGestureRecognizer) -> Bool {
            other.view !== gestureRecognizer.view && !(other is UIPanGestureRecognizer)
        }
    }

    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context: Context) -> MdLinkAreaView {
        let view = MdLinkAreaView()
        let tap = UITapGestureRecognizer(target: context.coordinator, action: #selector(Coordinator.tapped))
        let press = UILongPressGestureRecognizer(target: context.coordinator, action: #selector(Coordinator.held))
        for recognizer in [tap, press] {
            recognizer.delegate = context.coordinator
            view.addGestureRecognizer(recognizer)
        }
        return view
    }

    func updateUIView(_ view: MdLinkAreaView, context: Context) {
        context.coordinator.href = href
        context.coordinator.onTap = onTap
    }
}

/// `MdLinkArea`'s view: a long press on it is the link's, not its row's.
final class MdLinkAreaView: UIView {}

/// A link's long press in a post or comment (#451): its address, and Copy / Share / Open in browser.
/// (Kotlin's is in PostSheets.kt.)
@MainActor func showLinkActionsSheet(_ href: String) {
    // Reddit's own relative links (/r/…, /u/…) as the full address.
    let url = href.hasPrefix("/") ? "https://www.reddit.com\(href)" : href
    Task {
        // After the sheet has gone: sharing opens a sheet of its own.
        let pick: Int? = await Overlays.show(detents: [.medium]) { done in
            List {
                Section {
                    Button { done(0) } label: { Label("Copy link", systemImage: "doc.on.doc") }
                    Button { done(1) } label: { Label("Share link", systemImage: "square.and.arrow.up") }
                    Button { done(2) } label: { Label("Open in browser", systemImage: "safari") }
                } header: {
                    Text(verbatim: url).lineLimit(3).textCase(nil)
                }
            }
            .foregroundStyle(.primary)
        }
        switch pick {
        case 0: copyToClipboard(url)
        case 1: app.navigator.share(url)
        case 2: app.navigator.openInBrowser(url)
        default: break
        }
    }
}

/// NSCache wants object keys: this one compares by its fields.
private final class MdTextKey: NSObject {
    struct Fields: Hashable {
        let inlines: [MdInline]
        let size: CGFloat
        let runSize: CGFloat?
        let weight: Font.Weight?
        let revealed: Set<Int>
    }

    final class Built {
        let text: Text
        init(_ text: Text) { self.text = text }
    }

    let fields: Fields
    init(_ fields: Fields) { self.fields = fields }

    override var hash: Int { fields.hashValue }
    override func isEqual(_ object: Any?) -> Bool { (object as? MdTextKey)?.fields == fields }
}

private struct MdBlocks: View {
    let blocks: [MdBlock]
    let context: MdContext

    var body: some View {
        // The usual comment: one block, no stack around it.
        if blocks.count == 1 {
            MdBlockView(block: blocks[0], context: context)
        } else {
            VStack(alignment: .leading, spacing: 8) {
                ForEach(blocks.indices, id: \.self) { MdBlockView(block: blocks[$0], context: context) }
            }
        }
    }
}

private struct MdBlockView: View {
    let block: MdBlock
    let context: MdContext

    var body: some View {
        switch block {
        case .paragraph(let inlines):
            context.linked(inlines)
        case .heading(let level, let inlines):
            let size = context.size * MdMetrics.headingScale[min(max(level - 1, 0), 5)]
            context.linked(inlines, size: size, weight: .semibold)
                .accessibilityAddTraits(.isHeader)
        case .quote(let blocks):
            // Reddit-style blockquote: leading accent bar + subtle background,
            // readable text (the old light-blue box was low-contrast in dark mode).
            MdBlocks(blocks: blocks, context: context)
                .foregroundStyle(.secondary)
                .padding(.horizontal, 12)
                .padding(.vertical, 6)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(MdMetrics.codeBackground)
                .overlay(alignment: .leading) {
                    Rectangle().fill(.tint).frame(width: 3)
                }
        case .list(let ordered, let start, let items):
            VStack(alignment: .leading, spacing: 4) {
                ForEach(items.indices, id: \.self) { i in
                    HStack(alignment: .firstTextBaseline, spacing: 6) {
                        Text(verbatim: ordered ? "\(start + i)." : "•")
                            .frame(minWidth: 22, alignment: .trailing)
                        MdBlocks(blocks: items[i], context: context)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
            }
        case .code(let code):
            // Code reads left to right, whatever the language around it.
            ScrollView(.horizontal) {
                Text(verbatim: code)
                    .font(.system(size: context.size * 0.9, design: .monospaced))
                    .fixedSize()
                    .padding(8)
            }
            .scrollBounceBehavior(.basedOnSize, axes: .horizontal)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(MdMetrics.codeBackground, in: .rect(cornerRadius: 8))
            .environment(\.layoutDirection, .leftToRight)
        case .table(let header, let rows, let align):
            MdTable(header: header, rows: rows, align: align, context: context)
        case .image(let url, let alt):
            if let resolved = context.imageURL(url) {
                MdImage(url: resolved, alt: alt)
            } else if !alt.isEmpty {
                Text(verbatim: alt)
            }
        case .rule:
            Divider()
        }
    }
}

/// Each column is as wide as its widest cell; cells don't wrap (the table scrolls).
private struct MdTable: View {
    let header: [[MdInline]]
    let rows: [[[MdInline]]]
    let align: [Int]
    let context: MdContext

    var body: some View {
        let columns = max(header.count, rows.map(\.count).max() ?? 0)
        ScrollView(.horizontal) {
            Grid(alignment: .leading, horizontalSpacing: 0, verticalSpacing: 0) {
                GridRow {
                    ForEach(0..<columns, id: \.self) { c in
                        cell(c < header.count ? header[c] : [], column: c, isHeader: true)
                    }
                }
                ForEach(rows.indices, id: \.self) { r in
                    GridRow {
                        ForEach(0..<columns, id: \.self) { c in
                            cell(c < rows[r].count ? rows[r][c] : [], column: c, isHeader: false)
                        }
                    }
                }
            }
            .clipShape(.rect(cornerRadius: 8))
            .overlay {
                RoundedRectangle(cornerRadius: 8).strokeBorder(Color(uiColor: .separator))
            }
            .padding(0.5)
        }
        .scrollBounceBehavior(.basedOnSize, axes: .horizontal)
    }

    private func cell(_ inlines: [MdInline], column: Int, isHeader: Bool) -> some View {
        let a = column < align.count ? align[column] : -1
        return context.linked(inlines, weight: isHeader ? .bold : nil)
            .fixedSize()
            .padding(.horizontal, 10)
            .padding(.vertical, 6)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: a == 0 ? .center : a == 1 ? .trailing : .leading)
            .background(isHeader ? MdMetrics.codeBackground : .clear)
            .overlay {
                Rectangle().strokeBorder(Color(uiColor: .separator), lineWidth: 0.25)
            }
    }
}

/// At its own size, one image pixel per point like Kotlin's (an emote stays small),
/// shrunk to fit the width; tapping opens it. The size is only known after loading:
/// the loaded image stays in `ImageLoader`'s memory cache, so `RemoteImage` paints it
/// in its first frame and a reused cell has its height right away.
private struct MdImage: View {
    let url: URL
    let alt: String

    @State private var loaded: (url: URL, size: CGSize)?
    @State private var failed: URL?
    @Environment(\.openURL) private var openURL

    private var size: CGSize? {
        if let loaded, loaded.url == url { return loaded.size }
        return ImageLoader.shared.cached(url: url, maxPixelSize: MdMetrics.imagePixels, animated: true).map(Self.pixels)
    }

    private static func pixels(_ image: UIImage) -> CGSize {
        let first = image.images?.first ?? image
        return CGSize(width: first.size.width * first.scale, height: first.size.height * first.scale)
    }

    var body: some View {
        Group {
            if let size, size.width > 0, size.height > 0 {
                Button {
                    if let target = MdAction.link(url.absoluteString).url { openURL(target) }
                } label: {
                    RemoteImage(url: url, contentMode: .fit, animated: true, maxPixelSize: MdMetrics.imagePixels)
                        .aspectRatio(size.width / size.height, contentMode: .fit)
                        .frame(maxWidth: size.width, maxHeight: 400)
                        .clipShape(.rect(cornerRadius: 12))
                }
                .buttonStyle(.plain)
                .accessibilityLabel(alt)
            } else if failed == url {
                if !alt.isEmpty { Text(verbatim: alt) }
            } else {
                Color(uiColor: .secondarySystemFill)
                    .frame(height: 120)
                    .clipShape(.rect(cornerRadius: 12))
                    .task(id: url) {
                        let url = url
                        guard let image = await ImageLoader.shared.image(url: url, maxPixelSize: MdMetrics.imagePixels, animated: true) else {
                            if !Task.isCancelled { failed = url }
                            return
                        }
                        loaded = (url, Self.pixels(image))
                    }
            }
        }
    }
}
