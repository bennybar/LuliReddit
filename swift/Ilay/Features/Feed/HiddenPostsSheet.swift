import SwiftUI

/// One reason a feed leaves posts out, with how many, and its undo.
private struct HiddenGroup: Identifiable {
    let id: Int
    let title: String
    let detail: String
    let icon: String
    /// Nil: nothing to undo here (a blocked user: unblocked on Reddit, #453).
    let action: String?
    let count: Int
    let undo: @MainActor () -> Void
}

/// "941 posts hidden · Why?" (#419): which rule left out how many of the feed's loaded
/// posts, most first, each with a button that shows them again: unhide, show the
/// community, remove the filter, or turn Hide NSFW off. The feed updates as you tap.
@MainActor func showHiddenPosts(_ visibility: FeedVisibility) async {
    var byWhy: [HiddenWhy: [String]] = [:]
    var order: [HiddenWhy] = []
    var seen = Set<String>()
    for p in visibility.posts where seen.insert(p.id).inserted {
        guard let why = visibility.why(p) else { continue }
        if byWhy[why] == nil { order.append(why) }
        byWhy[why, default: []].append(p.id)
    }
    guard !order.isEmpty else { return }
    let sorted = order.sorted { byWhy[$0]!.count > byWhy[$1]!.count }
    let groups = sorted.enumerated().map { i, why -> HiddenGroup in
        let ids = byWhy[why]!
        switch why {
        case .read:
            return HiddenGroup(id: i, title: "Posts you've read", detail: "Settings › Hide opened posts in For You", icon: "checkmark.circle", action: "Turn off", count: ids.count) {
                app.settings.setAutoHideReadForYou(false)
            }
        case .hiddenByYou:
            return HiddenGroup(id: i, title: "Posts you hid", detail: "Hidden here and on Reddit, for \(app.settings.value.hiddenPostDays) days", icon: "eye.slash", action: "Unhide", count: ids.count) {
                ids.forEach(app.hiddenPosts.remove)
                Task { for id in ids { try? await app.repository.setHidden("t3_\(id)", hidden: false) } }
            }
        case .dismissed:
            return HiddenGroup(id: i, title: "Posts you dismissed", detail: "With a swipe, for a day", icon: "hand.draw", action: "Show", count: ids.count) {
                ids.forEach(app.dismissedPosts.remove)
            }
        case .hiddenSub(let sub):
            return HiddenGroup(id: i, title: "r/\(sub)", detail: "Hidden from your front page for 7 days", icon: "minus.circle", action: "Show", count: ids.count) {
                app.hiddenHomeSubs.remove(sub)
            }
        case .filter(let type, let value):
            // Unblocking is Reddit's: a sync would only block them here again (#453).
            if type == "blocked" {
                return HiddenGroup(id: i, title: userName(value, prefix: app.settings.value.subredditPrefix), detail: "You blocked them. Unblock them on their profile", icon: "hand.raised", action: nil, count: ids.count) {}
            }
            if type == "nsfw" {
                return HiddenGroup(id: i, title: "NSFW posts", detail: "Settings › Hide NSFW posts", icon: "line.3.horizontal.decrease.circle", action: "Turn off", count: ids.count) {
                    app.contentFilters.setHideNsfw(false)
                }
            }
            let title = switch type {
            case "subreddit": "r/\(value)"
            case "keyword": "The word \u{201C}\(filterText(value))\u{201D}"
            case "domain": "Links to \(filterText(value))"
            default: "Flair \u{201C}\(filterText(value))\u{201D}"
            }
            return HiddenGroup(id: i, title: title, detail: filterCommunity(value).map { "A content filter for r/\($0) only" } ?? "A content filter (Settings › Content filters)", icon: "line.3.horizontal.decrease.circle", action: "Remove filter", count: ids.count) {
                app.contentFilters.remove(type, value)
            }
        }
    }
    let _: Void? = await Overlays.show(detents: [.medium, .large]) { done in
        HiddenPostsSheet(title: "Why posts are hidden", footer: "Of the posts loaded in this feed. Tap a button to show those posts again.", noun: "post", groups: groups) { done(nil) }
    }
}

/// "3 comments hidden · Why?" under a thread (#453): whose comments it left out, blocked or
/// hidden from their ⋯, each hidden one with Show to have them back.
@MainActor func showHiddenComments(_ authors: [HiddenAuthor]) async {
    guard !authors.isEmpty else { return }
    let prefix = app.settings.value.subredditPrefix
    let groups = authors.sorted { $0.count > $1.count }.enumerated().map { i, a -> HiddenGroup in
        if a.reason == "blocked" {
            return HiddenGroup(id: i, title: userName(a.name, prefix: prefix), detail: "You blocked them. Unblock them on their profile", icon: "hand.raised", action: nil, count: a.count) {}
        }
        return HiddenGroup(id: i, title: userName(a.name, prefix: prefix), detail: "You hid their comments, in every thread", icon: "eye.slash", action: "Show", count: a.count) {
            app.contentFilters.remove("user", a.name.lowercased())
        }
    }
    let _: Void? = await Overlays.show(detents: [.medium, .large]) { done in
        HiddenPostsSheet(title: "Why comments are hidden", footer: "With the replies under them. Tap Show to see someone's comments again.", noun: "comment", groups: groups) { done(nil) }
    }
}

private struct HiddenPostsSheet: View {
    let title: String
    let footer: String
    let noun: String
    let groups: [HiddenGroup]
    let close: () -> Void
    @State private var undone = Set<Int>()

    var body: some View {
        NavigationStack {
            List {
                Section {
                    ForEach(groups) { g in
                        HStack(spacing: 12) {
                            Image(systemName: g.icon).foregroundStyle(.secondary).frame(width: 24)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(verbatim: g.title).lineLimit(1)
                                Text(verbatim: "\(g.count) \(g.count == 1 ? noun : noun + "s") · \(g.detail)")
                                    .font(.footnote)
                                    .foregroundStyle(.secondary)
                            }
                            Spacer(minLength: 8)
                            if let action = g.action {
                                if undone.contains(g.id) {
                                    Image(systemName: "checkmark").foregroundStyle(.tint).accessibilityLabel("Done")
                                } else {
                                    Button(action) {
                                        g.undo()
                                        undone.insert(g.id)
                                    }
                                    .buttonStyle(.bordered)
                                    .buttonBorderShape(.capsule)
                                }
                            }
                        }
                    }
                } footer: {
                    Text(footer)
                }
            }
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done", action: close)
                }
            }
        }
    }
}
