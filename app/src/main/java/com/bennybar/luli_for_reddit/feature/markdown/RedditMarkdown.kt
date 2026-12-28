package com.bennybar.luli_for_reddit.feature.markdown

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.collection.MutableObjectList
import androidx.compose.foundation.text.contextmenu.builder.TextContextMenuBuilderScope
import androidx.compose.foundation.text.contextmenu.builder.item
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuItem
import androidx.compose.foundation.text.contextmenu.data.TextContextMenuKeys
import androidx.compose.foundation.text.contextmenu.modifier.appendTextContextMenuComponents
import androidx.compose.foundation.text.contextmenu.modifier.filterTextContextMenuComponents
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.bennybar.luli_for_reddit.feature.media.MediaSources
import com.bennybar.luli_for_reddit.feature.media.mediaSource
import com.bennybar.luli_for_reddit.feature.media.rememberPauseWhileScrolling
import com.bennybar.luli_for_reddit.nav.LocalNavigator

/**
 * Reddit-flavoured markdown: paragraphs, headings, lists, quotes
 * (accent bar), code, tables, links (LocalNavigator.openLink by default),
 * `>!spoilers!<` (tap to reveal), `^superscript` / `^(words)`, strikethrough.
 *
 * Parsing is cached ([RedditMarkdownParser.parse]); inline text is built
 * into one AnnotatedString per paragraph with LinkAnnotations, so links and
 * spoilers don't break the line.
 */
@Composable
fun RedditMarkdown(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 15.sp,
    color: Color = Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    selectable: Boolean = false,
    onLinkClick: ((String) -> Unit)? = null,
    /** With [selectable]: a "Quote" item beside Copy, handed the selected text (#337). */
    onQuote: ((String) -> Unit)? = null,
) {
    val doc = remember(text) { RedditMarkdownParser.parse(text) }
    val nav = LocalNavigator.current
    val cs = MaterialTheme.colorScheme
    val typo = MaterialTheme.typography
    val textColor = color.takeOrElse { LocalContentColor.current }
    var revealed by remember(text) { mutableStateOf(emptySet<Int>()) }
    val onLink: (String) -> Unit = onLinkClick ?: { nav.openLink(it) }

    val ctx = MdContext(
        base = typo.bodyMedium.copy(fontSize = fontSize, lineHeight = 1.45.em, color = textColor, textDirection = TextDirection.Content),
        fontSize = fontSize,
        textColor = textColor,
        link = cs.primary,
        codeBg = cs.surfaceContainerHighest,
        quoteBg = cs.surfaceContainerHighest,
        quoteBar = cs.primary,
        quoteText = cs.onSurfaceVariant,
        spoiler = cs.onSurfaceVariant,
        revealedBg = cs.surfaceContainerHighest,
        border = cs.outlineVariant,
        headings = listOf(typo.headlineSmall, typo.titleLarge, typo.titleMedium, typo.bodyLarge, typo.bodyLarge, typo.bodyLarge),
        revealed = revealed,
        onReveal = { revealed = revealed + it },
        onLink = onLink,
    )

    if (maxLines != Int.MAX_VALUE) {
        // Previews: one text block, ellipsized.
        val flat = remember(doc) { flattenInlines(doc.blocks) }
        val s = remember(flat, revealed, textColor, cs.primary, fontSize) { ctx.annotate(flat) }
        var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
        Text(
            s,
            modifier.spoilerBoxes(s, ctx) { layout },
            style = ctx.base,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { layout = it },
        )
        return
    }
    // Hebrew / Arabic / Persian text reads from the right: lay the blocks out
    // right-to-left (alignment, list bullets, quote bar), not just the glyphs.
    val rtl = remember(doc) { isMostlyRtl(flattenInlines(doc.blocks).joinToString("") { it.text }) }
    val direction = if (rtl) LayoutDirection.Rtl else LocalLayoutDirection.current
    // Full width when RTL, so the text can sit against the right edge.
    val box = if (rtl) modifier.fillMaxWidth() else modifier
    CompositionLocalProvider(LocalLayoutDirection provides direction) {
        if (selectable && onQuote != null) {
            QuotableSelection(box, onQuote) { Blocks(doc.blocks, ctx, Modifier) }
        } else if (selectable) {
            SelectionContainer(box) { Blocks(doc.blocks, ctx, Modifier) }
        } else {
            Blocks(doc.blocks, ctx, box)
        }
    }
}

/**
 * A selection whose menu has "Quote" beside Copy (#337). Compose doesn't hand
 * out the selected text, so Quote runs the menu's own Copy into a stand-in
 * clipboard that passes the text to [onQuote] instead (the real clipboard is
 * left alone); Copy itself still copies.
 */
@Composable
private fun QuotableSelection(modifier: Modifier, onQuote: (String) -> Unit, content: @Composable () -> Unit) {
    val real = LocalClipboard.current
    val latest by rememberUpdatedState(onQuote)
    val quoting = remember(real) { QuoteClipboard(real) }
    CompositionLocalProvider(LocalClipboard provides quoting) {
        SelectionContainer(
            modifier
                .appendTextContextMenuComponents {
                    quoting.copyItem = null // found again by the filter below, on every showing
                    item(QuoteMenuKey, "Quote") {
                        val copy = quoting.copyItem
                        if (copy != null) {
                            quoting.onText = { latest(it) }
                            copy.onClick(this)
                            quoting.onText = null
                        }
                        close()
                    }
                    moveLastToFront()
                }
                // Filters run after every builder: the place to find this showing's Copy.
                .filterTextContextMenuComponents { c ->
                    if (c.key === TextContextMenuKeys.CopyKey && c is TextContextMenuItem) quoting.copyItem = c
                    true
                },
        ) { content() }
    }
}

private object QuoteMenuKey

/**
 * Quote first in the menu, before Copy (#363). Compose only appends: the selection's own
 * items (Copy, Select all, Ask Gemini…) are already in the list when this builder runs, and
 * the menu shows them in list order. So the item just added moves to the front of the
 * builder's list, found by its contents rather than its (minified) field name. If that
 * ever fails, Quote simply stays last.
 */
private fun TextContextMenuBuilderScope.moveLastToFront() {
    runCatching {
        for (field in javaClass.declaredFields) {
            field.isAccessible = true
            val list = field.get(this) as? MutableObjectList<*> ?: continue
            if (list.isEmpty() || list.last() !is TextContextMenuItem) continue
            @Suppress("UNCHECKED_CAST")
            val items = list as MutableObjectList<Any?>
            items.add(0, items.removeAt(items.lastIndex))
            return
        }
    }
}

/** The clipboard, except while Quote runs Copy: then the text goes to [onText]. */
private class QuoteClipboard(private val real: Clipboard) : Clipboard {
    var copyItem: TextContextMenuItem? = null
    var onText: ((String) -> Unit)? = null

    override suspend fun getClipEntry(): ClipEntry? = real.getClipEntry()

    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
        val to = onText ?: return real.setClipEntry(clipEntry)
        onText = null
        val data = clipEntry?.clipData ?: return
        if (data.itemCount > 0) data.getItemAt(0).text?.toString()?.let(to)
    }

    override val nativeClipboard get() = real.nativeClipboard
}

/** More right-to-left letters (Hebrew, Arabic…) than left-to-right ones. */
internal fun isMostlyRtl(text: String): Boolean {
    var rtl = 0
    var ltr = 0
    for (ch in text) {
        when (Character.getDirectionality(ch)) {
            Character.DIRECTIONALITY_RIGHT_TO_LEFT, Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC -> rtl++
            Character.DIRECTIONALITY_LEFT_TO_RIGHT -> ltr++
        }
    }
    return rtl > ltr
}

@Immutable
private class MdContext(
    val base: TextStyle,
    val fontSize: TextUnit,
    val textColor: Color,
    val link: Color,
    val codeBg: Color,
    val quoteBg: Color,
    val quoteBar: Color,
    val quoteText: Color,
    val spoiler: Color,
    val revealedBg: Color,
    val border: Color,
    val headings: List<TextStyle>,
    val revealed: Set<Int>,
    val onReveal: (Int) -> Unit,
    val onLink: (String) -> Unit,
) {
    fun withColor(c: Color) = MdContext(
        base.copy(color = c), fontSize, c, link, codeBg, quoteBg, quoteBar, quoteText, spoiler, revealedBg, border,
        headings, revealed, onReveal, onLink,
    )

    fun annotate(inlines: List<MdInline>, size: TextUnit = fontSize): AnnotatedString = buildAnnotatedString {
        for (r in inlines) {
            var s = SpanStyle()
            if (r.has(MdStyle.BOLD)) s = s.merge(SpanStyle(fontWeight = FontWeight.Bold))
            if (r.has(MdStyle.ITALIC)) s = s.merge(SpanStyle(fontStyle = FontStyle.Italic))
            if (r.has(MdStyle.STRIKE)) s = s.merge(SpanStyle(textDecoration = TextDecoration.LineThrough))
            if (r.has(MdStyle.CODE)) {
                s = s.merge(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg, fontSize = size * 0.9f))
            }
            if (r.has(MdStyle.SUP)) s = s.merge(SpanStyle(fontSize = size * 0.75f, baselineShift = BaselineShift.Superscript))
            val hiddenSpoiler = r.spoiler >= 0 && r.spoiler !in revealed
            // A spoiler's box is drawn behind the text, rounded ([spoilerBoxes]), not as a span background.
            if (r.spoiler >= 0) pushStringAnnotation(SPOILER_BOX, if (hiddenSpoiler) HIDDEN else SHOWN)
            when {
                // Invisible text on a solid box until tapped. Transparent rather than the box's
                // colour: colour emojis ignore a text colour, but not its alpha (#517).
                hiddenSpoiler -> {
                    s = s.merge(SpanStyle(color = Color.Transparent))
                    val idx = r.spoiler
                    withLink(LinkAnnotation.Clickable("spoiler$idx") { onReveal(idx) }) { withStyle(s) { append(r.text) } }
                }
                r.link != null -> {
                    val href = r.link
                    withLink(
                        LinkAnnotation.Clickable(href, TextLinkStyles(SpanStyle(color = link))) { onLink(href) },
                    ) { withStyle(s) { append(r.text) } }
                }
                else -> withStyle(s) { append(r.text) }
            }
            if (r.spoiler >= 0) pop()
        }
    }
}

@Composable
private fun Blocks(blocks: List<MdBlock>, ctx: MdContext, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (b in blocks) Block(b, ctx)
    }
}

@Composable
private fun Block(b: MdBlock, ctx: MdContext) {
    when (b) {
        is MdBlock.Paragraph -> {
            val s = remember(b, ctx.revealed, ctx.textColor, ctx.link, ctx.fontSize) { ctx.annotate(b.inlines) }
            MdText(s, ctx, ctx.base)
        }
        is MdBlock.Heading -> {
            val style = ctx.headings[(b.level - 1).coerceIn(0, 5)].copy(color = ctx.textColor)
            val s = remember(b, ctx.revealed, ctx.textColor, ctx.link, style.fontSize) { ctx.annotate(b.inlines, style.fontSize) }
            MdText(s, ctx, style)
        }
        is MdBlock.Quote -> {
            // Reddit-style blockquote: left accent bar + subtle background,
            // readable text (the old light-blue box was low-contrast in dark mode).
            val bar = ctx.quoteBar
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(ctx.quoteBg)
                    .drawBehind {
                        val w = 3.dp.toPx()
                        drawRect(bar, Offset(if (layoutDirection == LayoutDirection.Rtl) size.width - w else 0f, 0f), Size(w, size.height))
                    }
                    .padding(start = 12.dp, top = 6.dp, end = 12.dp, bottom = 6.dp),
            ) {
                Blocks(b.blocks, ctx.withColor(ctx.quoteText), Modifier)
            }
        }
        is MdBlock.ListBlock -> {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                b.items.forEachIndexed { i, item ->
                    Row {
                        Text(
                            if (b.ordered) "${b.start + i}." else "•",
                            Modifier.widthIn(min = 22.dp).padding(end = 6.dp),
                            style = ctx.base,
                            textAlign = TextAlign.End,
                        )
                        Blocks(item, ctx, Modifier.weight(1f))
                    }
                }
            }
        }
        is MdBlock.CodeBlock -> {
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(ctx.codeBg)
                    .horizontalScroll(rememberScrollState())
                    .padding(8.dp),
            ) {
                Text(b.code, style = ctx.base.copy(fontFamily = FontFamily.Monospace, fontSize = ctx.fontSize * 0.9f), softWrap = false)
            }
        }
        is MdBlock.Table -> Table(b, ctx)
        is MdBlock.ImageBlock -> {
            if (b.url.startsWith("http")) {
                // At its own size, one image pixel per dp like Flutter's Image (an
                // emote stays small), shrunk to fit the width.
                var size by remember(b.url) { mutableStateOf<Size?>(null) }
                val sz = size
                val pauseWhileScrolling = rememberPauseWhileScrolling()
                AsyncImage(
                    model = b.url,
                    contentDescription = b.alt,
                    contentScale = ContentScale.Fit,
                    onSuccess = { size = it.painter.intrinsicSize; pauseWhileScrolling(it) },
                    modifier = Modifier
                        .then(
                            if (sz != null && sz.width > 0f && sz.height > 0f) {
                                Modifier
                                    .widthIn(max = sz.width.dp)
                                    .fillMaxWidth()
                                    .heightIn(max = 400.dp)
                                    .aspectRatio(sz.width / sz.height)
                            } else {
                                Modifier.fillMaxWidth().heightIn(max = 400.dp)
                            },
                        )
                        // Its link opens it full screen, growing out of here (#319); not a GIF's.
                        .mediaSource(
                            MediaSources.urlKey(b.url).takeIf { !b.url.substringBefore('?').lowercase().endsWith(".gif") && "giphy" !in b.url },
                            RoundedCornerShape(12.dp),
                        )
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { ctx.onLink(b.url) },
                )
            } else if (b.alt.isNotEmpty()) {
                Text(b.alt, style = ctx.base)
            }
        }
        MdBlock.Rule -> HorizontalDivider(color = ctx.border)
    }
}

/** Column-major so each column is as wide as its widest cell; cells don't wrap (the table scrolls). */
@Composable
private fun Table(t: MdBlock.Table, ctx: MdContext) {
    val cols = maxOf(t.header.size, t.rows.maxOfOrNull { it.size } ?: 0)
    Row(
        Modifier
            .horizontalScroll(rememberScrollState())
            .clip(RoundedCornerShape(8.dp))
            .border(1.dp, ctx.border, RoundedCornerShape(8.dp)),
    ) {
        for (c in 0 until cols) {
            Column(Modifier.width(IntrinsicSize.Max)) {
                val align = when (t.align.getOrNull(c)) { 0 -> TextAlign.Center; 1 -> TextAlign.End; else -> TextAlign.Start }
                Cell(t.header.getOrNull(c).orEmpty(), ctx, header = true, align = align)
                for (row in t.rows) Cell(row.getOrNull(c).orEmpty(), ctx, header = false, align = align)
            }
        }
    }
}

@Composable
private fun Cell(inlines: List<MdInline>, ctx: MdContext, header: Boolean, align: TextAlign) {
    val s = remember(inlines, ctx.revealed, ctx.textColor, ctx.link, ctx.fontSize) { ctx.annotate(inlines) }
    MdText(
        s,
        ctx,
        ctx.base.copy(fontWeight = if (header) FontWeight.Bold else ctx.base.fontWeight, textAlign = align),
        Modifier
            .fillMaxWidth()
            .then(if (header) Modifier.background(ctx.codeBg) else Modifier)
            .border(0.5.dp, ctx.border)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        softWrap = false,
    )
}

/**
 * A block's text. On a link the press is the link's own (#451): a tap opens it as
 * before, a long press offers Copy / Share / Open in browser (the address is often
 * hidden behind its words) instead of starting a text selection.
 */
@Composable
private fun MdText(s: AnnotatedString, ctx: MdContext, style: TextStyle, modifier: Modifier = Modifier, softWrap: Boolean = true) {
    val hasLinks = remember(s) { s.getLinkAnnotations(0, s.length).any { it.hrefTag() != null } }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    if (!hasLinks) {
        Text(s, modifier.spoilerBoxes(s, ctx) { layout }, style = style, softWrap = softWrap, onTextLayout = { layout = it })
        return
    }
    val latest by rememberUpdatedState(s)
    val onLink by rememberUpdatedState(ctx.onLink)
    val haptic = LocalHapticFeedback.current
    Text(
        s,
        modifier.spoilerBoxes(s, ctx) { layout }.pointerInput(Unit) {
            awaitEachGesture {
                // Before the text's own link and selection handling see it.
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val href = layout?.let { linkAt(latest, it, down.position) } ?: return@awaitEachGesture
                down.consume()
                var tapped = false
                val held = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                    while (true) {
                        val c = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                        if (!c.pressed) {
                            c.consume()
                            tapped = true
                            break
                        }
                        // A scroll or a swipe starting on the link: let it go. The moves before that
                        // aren't taken either: the row's swipe gave up at the first taken one (#546).
                        if ((c.position - down.position).getDistance() > viewConfiguration.touchSlop) break
                    }
                } == null
                when {
                    tapped -> onLink(href)
                    held -> {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        com.bennybar.luli_for_reddit.feature.post.showLinkActionsSheet(href)
                        // The rest of this press is the sheet's opening, not a tap on the link.
                        do {
                            val e = awaitPointerEvent(PointerEventPass.Initial)
                            e.changes.forEach { it.consume() }
                        } while (e.changes.any { it.pressed })
                    }
                }
            }
        },
        style = style,
        softWrap = softWrap,
        onTextLayout = { layout = it },
    )
}

private const val SPOILER_BOX = "spoilerBox"
private const val HIDDEN = "hidden"
private const val SHOWN = "shown"

/**
 * Spoilers' boxes behind [s]'s text, one rounded box per line a spoiler covers (#517):
 * solid until tapped, a light tint once shown.
 */
private fun Modifier.spoilerBoxes(s: AnnotatedString, ctx: MdContext, layout: () -> TextLayoutResult?): Modifier {
    val spans = s.getStringAnnotations(SPOILER_BOX, 0, s.length)
    if (spans.isEmpty()) return this
    // A spoiler split into runs (a bold word, a link) is one box.
    val merged = mutableListOf<AnnotatedString.Range<String>>()
    for (r in spans) {
        val last = merged.lastOrNull()
        if (last != null && last.item == r.item && last.end == r.start) merged[merged.lastIndex] = last.copy(end = r.end)
        else merged.add(r)
    }
    return drawBehind {
        val l = layout() ?: return@drawBehind
        val radius = CornerRadius(5.dp.toPx())
        val inset = 1.dp.toPx()
        for (r in merged) {
            val color = if (r.item == HIDDEN) ctx.spoiler else ctx.revealedBg
            val first = l.getLineForOffset(r.start)
            val last = l.getLineForOffset((r.end - 1).coerceAtLeast(r.start))
            for (line in first..minOf(last, l.lineCount - 1)) {
                val from = maxOf(r.start, l.getLineStart(line))
                val to = minOf(r.end, l.getLineEnd(line, visibleEnd = true))
                if (to <= from) continue
                val box = l.getPathForRange(from, to).getBounds()
                if (box.width <= 0f) continue
                drawRoundRect(
                    color,
                    topLeft = Offset(box.left - inset, box.top + inset),
                    size = Size(box.width + 2 * inset, box.height - 2 * inset),
                    cornerRadius = radius,
                )
            }
        }
    }
}

/** A link's address (not a spoiler's tap target). */
private fun AnnotatedString.Range<LinkAnnotation>.hrefTag(): String? =
    (item as? LinkAnnotation.Clickable)?.tag?.takeUnless { it.startsWith("spoiler") }

/** The link under [pos] in [l], if any (not past a line's end). */
private fun linkAt(s: AnnotatedString, l: TextLayoutResult, pos: Offset): String? {
    if (pos.y < 0f || pos.y > l.size.height) return null
    val line = l.getLineForVerticalPosition(pos.y)
    if (pos.x < l.getLineLeft(line) || pos.x > l.getLineRight(line)) return null
    val o = l.getOffsetForPosition(pos)
    return s.getLinkAnnotations(o, o + 1).firstNotNullOfOrNull { it.hrefTag() }
}

/** All inline runs, blocks separated by newlines (for maxLines previews). */
private fun flattenInlines(blocks: List<MdBlock>): List<MdInline> {
    val out = mutableListOf<MdInline>()
    fun nl() {
        if (out.isNotEmpty()) out.add(MdInline("\n"))
    }
    fun walk(bs: List<MdBlock>) {
        for (b in bs) {
            when (b) {
                is MdBlock.Paragraph -> { nl(); out.addAll(b.inlines) }
                is MdBlock.Heading -> { nl(); out.addAll(b.inlines.map { it.copy(style = it.style or MdStyle.BOLD) }) }
                is MdBlock.Quote -> walk(b.blocks)
                is MdBlock.ListBlock -> b.items.forEachIndexed { i, item ->
                    nl()
                    out.add(MdInline(if (b.ordered) "${b.start + i}. " else "• "))
                    val before = out.size
                    walk(item)
                    // The item's first paragraph sits on the bullet's line.
                    if (out.size > before && out[before].text == "\n") out.removeAt(before)
                }
                is MdBlock.CodeBlock -> { nl(); out.add(MdInline(b.code, MdStyle.CODE)) }
                is MdBlock.Table -> (listOf(b.header) + b.rows).forEach { row ->
                    nl()
                    row.forEachIndexed { i, cell -> if (i > 0) out.add(MdInline(" | ")); out.addAll(cell) }
                }
                is MdBlock.ImageBlock -> { nl(); out.add(MdInline(b.alt.ifEmpty { b.url }, link = b.url)) }
                MdBlock.Rule -> {}
            }
        }
    }
    walk(blocks)
    return out
}
