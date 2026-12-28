import SwiftUI

/// A post's texts translated, as its card shows them.
struct PostTranslation {
    fileprivate let from: Post
    let title: String
    let snippet: AttributedString

    init(from: Post, title: String, body: String) {
        self.from = from
        self.title = title
        var p = from
        p.selftext = body
        snippet = snippetMarkdown(p.snippet)
    }

    /// Not once the post's own text is another (edited since, or a card that got its full post).
    func fits(_ p: Post) -> Bool { p.title == from.title && p.selftext == from.selftext }
}

/// Posts translated in the feeds, until the app closes: one by one (their ⋯ menu or a swipe,
/// r/IlayFR), or their titles by themselves (#547).
@MainActor @Observable final class PostTranslations {
    static let shared = PostTranslations()
    private var state: [String: PostTranslation] = [:]

    subscript(_ p: Post) -> PostTranslation? { state[p.id].flatMap { $0.fits(p) ? $0 : nil } }

    /// Posts `autoTitle` is done with: looked at, or shown in the original by hand.
    @ObservationIgnored private var settled: Set<String> = []
    @ObservationIgnored private var waiting: [Post] = []
    @ObservationIgnored private var batching = false
    @ObservationIgnored private var pausedUntil = Date.distantPast
    @ObservationIgnored private var told = false

    /// A card shows `post`, with Settings › Auto-translate titles in feeds (#547): its title is
    /// translated with those of the other cards shown about now, one request for the lot.
    func autoTitle(_ post: Post) {
        guard !settled.contains(post.id), state[post.id] == nil, Date() > pausedUntil, !waiting.contains(where: { $0.id == post.id }) else { return }
        waiting.append(post)
        guard !batching else { return }
        batching = true
        Task {
            defer { batching = false }
            while !waiting.isEmpty {
                try? await Task.sleep(for: .milliseconds(300))
                let posts = waiting
                waiting = []
                do {
                    try await translateTitles(posts)
                    settled.formUnion(posts.map(\.id))
                } catch {
                    // Out of quota, offline: not again for every card scrolled past, and said once.
                    pausedUntil = Date(timeIntervalSinceNow: 60)
                    waiting = []
                    if !told { snack("Couldn't translate titles: \(error.localizedDescription)") }
                    told = true
                }
            }
        }
    }

    private func translateTitles(_ posts: [Post]) async throws {
        // With its text, a title's language is surer.
        for (from, group) in Dictionary(grouping: posts, by: { Translate.detect("\($0.title)\n\($0.selftext)") }) {
            guard let from, let to = Translate.autoTarget(from: from, targets: await Translate.targets(from: from)),
                  let titles = try await Translate.translate(group.map(\.title), from: from, to: to) else { continue }
            for (p, title) in zip(group, titles) where state[p.id] == nil && !settled.contains(p.id) {
                state[p.id] = PostTranslation(from: p, title: title, body: p.selftext)
            }
        }
    }

    func toggle(_ post: Post) async {
        settled.insert(post.id)
        if self[post] != nil {
            state[post.id] = nil
            return
        }
        guard let from = Translate.detect("\(post.title)\n\(post.selftext)") else { return snack("Couldn't tell which language this post is in") }
        let targets = await Translate.targets(from: from)
        guard !targets.isEmpty else { return snack(Translate.noTargets(from: from)) }
        guard let to = targets.count == 1 ? targets[0] : await Translate.pick(targets) else { return }
        // Only when it takes a moment: the phone's own is done at once.
        let slow = Task {
            try await Task.sleep(for: .milliseconds(700))
            snack("Translating…")
        }
        defer { slow.cancel() }
        do {
            // The whole text, as the post's page translates it: opened later, it's already there.
            guard let out = try await Translate.translate([post.title, post.selftext].filter { !$0.isEmpty }, from: from, to: to), let title = out.first else {
                return snack("Couldn't translate this post")
            }
            state[post.id] = PostTranslation(from: post, title: title, body: out.dropFirst().first ?? "")
        } catch {
            snack("Couldn't translate: \(error.localizedDescription)")
        }
    }
}
