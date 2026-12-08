import SwiftUI

/// One reason a feed leaves posts out, with how many, and its undo.
private struct HiddenGroup: Identifiable {
    let id: Int
    let title: String
    let detail: String
    let icon: String
    let action: String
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
            if type == "nsfw" {
                return HiddenGroup(id: i, title: "NSFW posts", detail: "Settings › Hide NSFW posts", icon: "line.3.horizontal.decrease.circle", action: "Turn off", count: ids.count) {
                    app.contentFilters.setHideNsfw(false)
                }
            }
            let title = switch type {
            case "subreddit": "r/\(value)"
            case "keyword": "The word \u{201C}\(value)\u{201D}"
            case "domain": "Links to \(value)"
            default: "Flair \u{201C}\(value)\u{201D}"
            }
            return HiddenGroup(id: i, title: title, detail: "A content filter (Settings › Content filters)", icon: "line.3.horizontal.decrease.circle", action: "Remove filter", count: ids.count) {
                app.contentFilters.remove(type, value)
            }
        }
    }
    let _: Void? = await Overlays.show(detents: [.medium, .large]) { done in
        HiddenPostsSheet(groups: groups) { done(nil) }
    }
}

private struct HiddenPostsSheet: View {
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
                                Text(verbatim: "\(g.count) \(g.count == 1 ? "post" : "posts") · \(g.detail)")
                                    .font(.footnote)
                                    .foregroundStyle(.secondary)
                            }
                            Spacer(minLength: 8)
                            if undone.contains(g.id) {
                                Image(systemName: "checkmark").foregroundStyle(.tint).accessibilityLabel("Done")
                            } else {
                                Button(g.action) {
                                    g.undo()
                                    undone.insert(g.id)
                                }
                                .buttonStyle(.bordered)
                                .buttonBorderShape(.capsule)
                            }
                        }
                    }
                } footer: {
                    Text("Of the posts loaded in this feed. Tap a button to show those posts again.")
                }
            }
            .navigationTitle("Why posts are hidden")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done", action: close)
                }
            }
        }
    }
}
