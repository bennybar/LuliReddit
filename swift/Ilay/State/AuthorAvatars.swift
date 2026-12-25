import Foundation

/// Commenters' profile pictures (#133), by lowercased name. Reddit's comments .json has
/// none. They come by account id, 100 a request, for every new commenter (#519: at most
/// 200 at a time used to leave a long thread's later commenters without one): the first
/// page, the full page and loaded "more replies" (#217). With the
/// website sign-in too, on the API host as the session (#501): it used to read pictures
/// from extra GraphQL comment pages, a few at most, so later replies went without.
/// Kept here for this thread and the next ones. In memory only.
@MainActor @Observable final class AuthorAvatars {
    private(set) var icons: [String: String] = [:]
    @ObservationIgnored private var order: [String] = []
    @ObservationIgnored private var asked: Set<String> = []
    /// Account ids already asked for (found or not).
    @ObservationIgnored private var askedIds: Set<String> = []
    private static let max = 3000

    /// Once per thread and sort ([comments]: its first page); nothing with the setting off.
    func loadFor(postId: String, sort: String, comments: [Comment]) async {
        guard app.settings.value.showsCommentPictures, asked.insert("\(postId)|\(sort)").inserted else { return }
        await loadAuthors(comments)
    }

    /// A long thread's full page is in ([comments]): the commenters past the first page.
    func loadRest(_ comments: [Comment]) async { await loadAuthors(comments) }

    /// [comments]' authors not known yet, by account id (each asked for once).
    func loadAuthors(_ comments: [Comment]) async {
        guard app.settings.value.showsCommentPictures else { return }
        var ids: [String] = []
        for c in CommentTree.flatten(comments, []) where c.authorFullname.hasPrefix("t2_") && icons[c.author.lowercased()] == nil {
            if askedIds.insert(c.authorFullname).inserted { ids.append(c.authorFullname) }
        }
        // Each batch shows as it comes; a failed one and those after it are asked again next time.
        var start = 0
        while start < ids.count {
            let batch = Array(ids[start..<min(start + 100, ids.count)])
            guard let icons = try? await app.repository.getUserIcons(batch) else {
                askedIds.subtract(ids[start...])
                return
            }
            add(icons)
            start += 100
        }
    }

    /// Posters waiting to be asked for, by account id.
    @ObservationIgnored private var pending: [String] = []
    @ObservationIgnored private var flushing = false

    /// A card shows [post] (#270): its poster's picture is asked for together with the
    /// other cards shown about now, so a page of posts costs one request (100 a request).
    /// Nothing with the setting off.
    func wantPoster(_ post: Post) {
        // Settings › Poster's picture, or a layout that always shows it (Compact cards, #284).
        let s = app.settings.value
        guard s.postAvatars || s.postDisplay.showsPosters else { return }
        // The post brought its poster's picture (GraphQL, the website sign-in): no request.
        if let icon = post.authorIcon {
            if icons[post.author.lowercased()] != icon { add([post.author.lowercased(): icon]) }
            return
        }
        want(post.author, id: post.authorFullname)
    }

    /// `author`'s picture (account id `id`), asked for with the others wanted about now: a
    /// post card's poster, an Inbox row's sender (#315).
    func want(_ author: String, id: String?) {
        guard let id, id.hasPrefix("t2_"), icons[author.lowercased()] == nil, askedIds.insert(id).inserted else { return }
        pending.append(id)
        guard !flushing else { return }
        flushing = true
        Task {
            try? await Task.sleep(for: .milliseconds(300))
            defer { flushing = false }
            while !pending.isEmpty {
                let batch = Array(pending.prefix(100))
                pending.removeFirst(batch.count)
                guard let found = try? await app.repository.getUserIcons(batch) else {
                    askedIds.subtract(batch)
                    return
                }
                add(found)
            }
        }
    }

    private func add(_ found: [String: String]) {
        if found.isEmpty { return }
        var all = icons
        for (name, url) in found {
            if all.updateValue(url, forKey: name) == nil { order.append(name) }
        }
        // Bounded: the oldest go first.
        if order.count > Self.max {
            for name in order.prefix(order.count - Self.max) { all.removeValue(forKey: name) }
            order.removeFirst(order.count - Self.max)
        }
        icons = all
    }
}
