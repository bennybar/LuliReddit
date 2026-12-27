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

/// Posts translated in the feeds, one by one (their ⋯ menu or a swipe, r/IlayFR), until the app closes.
@MainActor @Observable final class PostTranslations {
    static let shared = PostTranslations()
    private var state: [String: PostTranslation] = [:]

    subscript(_ p: Post) -> PostTranslation? { state[p.id].flatMap { $0.fits(p) ? $0 : nil } }

    func toggle(_ post: Post) async {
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
