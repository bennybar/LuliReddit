import SwiftUI

/// Row actions for the comment list, in one object every cell shares.
@MainActor final class ThreadActions {
    /// nil: Settings › Appearance's sample thread, which draws real rows but never acts.
    let vm: CommentsViewModel?
    var post: Post?
    var flat: [Comment] = []
    /// Comments translated one by one (set by the screen).
    var translatedComments: Set<String> = []
    /// Set by the screen: scroll to and briefly highlight a comment (a reply just posted).
    var reveal: (String) -> Void = { _ in }

    private var nav: AppNavigator { app.navigator }

    init(vm: CommentsViewModel?) { self.vm = vm }

    func toggle(_ c: Comment) { vm?.toggleCollapse(c.id) }
    func unfold(_ c: Comment) { vm?.unfold(c.id) }
    func toggleButtons(_ c: Comment) { vm?.toggleButtons(c.id) }

    func loadMore(_ c: Comment) {
        guard let p = post else { return }
        // A "more" stub with no children ids is Reddit's "continue this
        // thread": the replies are too deep to fetch here, so open that
        // branch in single-comment focus mode.
        if c.moreChildren.isEmpty, c.parentId.hasPrefix("t1_") {
            nav.openPost(p, focusCommentId: c.parentId.removePrefix("t1_"))
        } else {
            vm?.loadMore(c)
        }
    }

    private func onReplied(_ parent: String, _ reply: Comment) {
        guard let p = post else { return }
        vm?.insertReply(parent, reply)
        // The new comment lands at the top of the thread or under its parent:
        // often off-screen, so it looked like nothing happened. Bring it in.
        reveal(reply.fullname)
        app.postOverrides.bumpComments(p, delta: 1)
        // Commenting is the strongest engagement signal we have.
        app.forYou.forYouLearner.comment(p)
    }

    /// `quote`: selected text, already a Markdown quote (#337).
    func replyToPost(quote: String? = nil) {
        guard let p = post else { return }
        Task {
            if let reply = await showReplySheet(p.fullname, parentDepth: -1, post: p, quote: quote) { onReplied(p.fullname, reply) }
        }
    }

    /// `quote`: selected text, already a Markdown quote (#337).
    func reply(_ c: Comment, quote: String? = nil) {
        Task {
            if let reply = await showReplySheet(c.fullname, parentDepth: c.depth, replyingTo: c.author, post: post, quote: quote) { onReplied(c.fullname, reply) }
        }
    }

    func edit(_ c: Comment) {
        Task {
            // The comment's own text: `c` may be showing a translation, which Save would post over it.
            if let text = await showEditSheet(c.fullname, initialText: vm?.originalText(c.fullname) ?? c.body) { vm?.applyEdit(c.fullname, text) }
        }
    }

    func delete(_ c: Comment) {
        Task {
            guard await confirmDelete("comment") else { return }
            do {
                try await app.repository.deleteThing(c.fullname)
                vm?.removeComment(c.fullname)
                if let p = post { app.postOverrides.bumpComments(p, delta: -1) }
            } catch {
                nav.showActionError("delete", error)
            }
        }
    }

    func vote(_ c: Comment, _ dir: Int) {
        let current = PostOverrides.dirOf(c.likes)
        let target = current == dir ? 0 : dir
        // Upvoting comments says you're into this thread's subreddit.
        if target == 1, let post { app.forYou.forYouLearner.commentUpvote(post) }
        vm?.updateComment(c.fullname) { x in
            x.with {
                $0.score = x.score + target - current
                $0.likes = LocalVotes.likesOf(target)
            }
        }
        app.commentVotes.setVote(c, target: target)
        Task {
            do {
                try await app.repository.vote(c.fullname, dir: target)
            } catch {
                vm?.updateComment(c.fullname) { x in
                    x.with {
                        $0.score = c.score
                        $0.likes = c.likes
                    }
                }
                app.commentVotes.setVote(c, target: current)
                nav.showActionError("vote", error)
            }
        }
    }

    func toggleSave(_ c: Comment) {
        let next = !c.saved
        vm?.updateComment(c.fullname) { $0.with { $0.saved = next } }
        Task {
            do {
                try await app.repository.setSaved(c.fullname, saved: next)
            } catch {
                vm?.updateComment(c.fullname) { $0.with { $0.saved = !next } }
                nav.showActionError(next ? "save" : "unsave", error)
            }
        }
    }

    func shareImage(_ c: Comment) {
        guard let p = post else { return }
        showShareCommentImage(p, CommentTree.chainTo(flat, c))
    }

    /// ⋯ → Show parent (#558): over the thread; one that isn't in it (a link to a deep comment) opens as its own.
    func showParent(_ c: Comment) {
        if let parent = flat.first(where: { $0.fullname == c.parentId }) {
            showParentComment(parent) { [self] in reveal(parent.fullname) }
        } else if let post {
            nav.openPost(post, focusCommentId: c.parentId.removePrefix("t1_"))
        }
    }

    func share(_ c: Comment) { nav.share("https://reddit.com\(c.permalink)") }

    /// ⋯ → Translate / Show original on one comment.
    func translate(_ c: Comment) {
        vm?.translateComment(c.fullname, pick: Translate.pick)
    }

    func block(_ c: Comment) {
        Task { await confirmBlockUser(c.author) }
    }

    /// Their comments left out of every thread (#453); undone from "N comments hidden · Why?".
    func hideUser(_ c: Comment) {
        app.contentFilters.add("user", c.author)
        nav.showSnackbar("Comments from \(userName(c.author, prefix: app.settings.value.subredditPrefix)) hidden", actionLabel: "Undo") {
            app.contentFilters.remove("user", c.author.trimmed.lowercased())
        }
    }

    func report(_ c: Comment) {
        // The post's community: a comment read through GraphQL doesn't carry its own.
        Task { await showReportDialog(c.fullname, subreddit: post?.subreddit ?? c.subreddit) }
    }

    func mod(_ c: Comment, _ doneMsg: String, _ action: @escaping (RedditRepository) async throws -> Void) {
        Task {
            guard await modAction(doneMsg, action) else { return }
            if doneMsg.hasPrefix("Distinguished") {
                vm?.updateComment(c.fullname) { $0.with { $0.distinguished = "moderator" } }
            } else if doneMsg.hasPrefix("Undistinguished") {
                vm?.updateComment(c.fullname) { $0.with { $0.distinguished = nil } }
            }
        }
    }

    /// What a swipe on this comment does, per Settings → Swipe actions. Nil: nothing.
    func swipe(_ a: SwipeAction, _ c: Comment, _ colors: VoteColors) -> (color: UIColor, run: () -> Void)? {
        switch a {
        case .upvote: return (UIColor(colors.up), { [self] in vote(c, 1) })
        case .downvote: return (UIColor(colors.down), { [self] in vote(c, -1) })
        case .save: return (.systemBlue, { [self] in toggleSave(c) })
        case .reply: return (.systemTeal, { [self] in reply(c) })
        case .collapse: return (.systemGray, { [self] in toggle(c) })
        case .translate: return (.systemGray, { [self] in translate(c) })
        case .hide, .dismiss, .hideSub, .none: return nil
        }
    }

    /// The comment's menu (long press and ⋯): share-ish actions, then yours (or
    /// block), then moderator actions.
    func menu(_ c: Comment, isOwn: Bool) -> [UIMenuElement] {
        func item(_ title: String, _ image: String, destructive: Bool = false, _ run: @escaping () -> Void) -> UIAction {
            UIAction(title: title, image: UIImage(systemName: image), attributes: destructive ? .destructive : []) { _ in run() }
        }
        func group(_ children: [UIMenuElement], title: String = "") -> UIMenu { UIMenu(title: title, options: .displayInline, children: children) }

        var share: [UIMenuElement] = [
            item("Reply", "arrowshape.turn.up.left") { [self] in reply(c) },
            item(c.saved ? "Unsave" : "Save", c.saved ? "bookmark.fill" : "bookmark") { [self] in toggleSave(c) },
            item("Collapse", "chevron.up.chevron.down") { [self] in toggle(c) },
        ]
        if c.parentId.hasPrefix("t1_") { share.append(item("Show parent", "arrow.up") { [self] in showParent(c) }) } // #558
        share.append(item(translatedComments.contains(c.fullname) ? "Show original" : "Translate", "translate") { [self] in translate(c) })
        var text: [UIMenuElement] = [
            item("Copy text", "doc.on.doc") { copyToClipboard(c.body) },
            // Rows aren't selectable while scrolling (a selectable paragraph is far
            // heavier to build, and swallows taps): like Mail, it opens on its own.
            item("Select text", "selection.pin.in.out") { [self] in
                // Quote (#337): reply to this comment with the selection quoted.
                let signedIn = !app.session.username.isEmpty
                showSelectText(c.body, onQuote: signedIn ? { [self] text in
                    let q = quoteForReply(text)
                    if !q.isEmpty { reply(c, quote: q) }
                } : nil)
            },
        ]
        if !c.permalink.isEmpty { text.append(item("Share", "square.and.arrow.up") { [self] in self.share(c) }) }
        text.append(item("Share as image", "photo") { [self] in shareImage(c) })

        var groups: [UIMenuElement] = [group(share, title: fullDate(c.createdUtc)), group(text)] // the date in full: the row only has room for "3h" (#557)
        if isOwn {
            // Your own comment's first (#203): editing is what you're most likely after.
            groups.insert(group([
                item("Edit", "pencil") { [self] in edit(c) },
                item("Delete", "trash", destructive: true) { [self] in delete(c) },
            ]), at: 0)
        } else if c.author != "[deleted]" {
            groups.append(group([
                item("Report", "flag") { [self] in report(c) },
                item("Colour \(userName(c.author, prefix: app.settings.value.subredditPrefix))", "paintpalette") { Task { await pickUserColor(c.author) } }, // #407
                item("Hide comments from \(userName(c.author, prefix: app.settings.value.subredditPrefix))", "eye.slash") { [self] in hideUser(c) },
                item("Block \(userName(c.author, prefix: app.settings.value.subredditPrefix))", "hand.raised", destructive: true) { [self] in block(c) },
            ]))
        }
        // Moderators of this community (the post says so) can act on comments too.
        if post?.canModPost == true {
            var mods: [UIMenuElement] = [
                item("Approve", "checkmark.circle") { [self] in mod(c, "Approved") { try await $0.modApprove(c.fullname) } },
                item("Remove", "nosign") { [self] in mod(c, "Removed") { try await $0.modRemove(c.fullname) } },
                item("Remove as spam", "exclamationmark.octagon") { [self] in mod(c, "Removed as spam") { try await $0.modRemove(c.fullname, spam: true) } },
            ]
            if isOwn {
                let distinguished = c.distinguished == "moderator"
                mods.append(item(distinguished ? "Undistinguish" : "Distinguish as mod", "shield") { [self] in
                    mod(c, distinguished ? "Undistinguished" : "Distinguished") { try await $0.modDistinguish(c.fullname, how: distinguished ? "no" : "yes") }
                })
            }
            groups.append(UIMenu(title: "Moderate", image: UIImage(systemName: "shield"), children: mods))
        }
        return groups
    }
}
