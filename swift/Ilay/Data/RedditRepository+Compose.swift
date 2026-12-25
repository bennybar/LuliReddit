import Foundation

/// The New post screen's requests beyond submitting: the community's rules, finding the
/// post once it's up, and the OC tag.
extension RedditRepository {
    /// What `subreddit` allows and asks of a post, from its post requirements and its
    /// about; nil when neither could be read. `missing`: Reddit says there's no such community.
    func getPostRules(_ subreddit: String) async -> (rules: PostRules?, missing: Bool) {
        async let requirements = try? client.get("/api/v1/\(subreddit)/post_requirements.json")
        let aboutResult: Result<JsonElement, Error>
        do {
            aboutResult = .success(try await client.get("/r/\(subreddit)/about"))
        } catch {
            aboutResult = .failure(error)
        }
        let about = try? aboutResult.get()
        let req = await requirements
        // A name that isn't a community: Reddit answers its search page, or 404.
        let missing: Bool = {
            if case .failure(let e) = aboutResult, let api = e as? RedditApiException { return api.statusCode == 404 }
            if let about, about["kind"].str() != "t5" { return about["data"]["children"].arr() != nil }
            return false
        }()
        if missing { return (nil, true) }
        let data = about["kind"].str() == "t5" ? about["data"] : nil
        if data == nil && req == nil { return (nil, false) }
        return (PostRules.parse(requirements: req, about: data), false)
    }

    /// Your newest post titled `title` in `subreddit`, for a post Reddit took without
    /// sending its id back (image posts, some galleries and videos). Reddit can take a
    /// moment to list it, so it looks a few times.
    func findMyNewPost(subreddit: String, title: String) async -> String? {
        let me = await app.session.username
        guard !me.isEmpty else { return nil }
        let since = nowMillis() - 10 * 60_000
        for attempt in 0..<3 {
            if attempt > 0 { try? await Task.sleep(for: .seconds(2)) }
            let mine = (try? await getUserPosts(me, limit: 5, sort: .newest).items) ?? []
            if let post = mine.first(where: {
                $0.subreddit.caseInsensitiveCompare(subreddit) == .orderedSame && $0.title.trimmed == title.trimmed && $0.createdUtc >= since
            }) { return post.id }
        }
        return nil
    }

    /// Marks your post as original content (PRAW's `set_original_content`: a post's
    /// author may set it where the community has the OC tag on). `id` is the bare id36
    /// and `fullname` the t3_ one, as Kotlin sends them; Reddit's refusal throws.
    func setOriginalContent(_ postId: String, subreddit: String) async throws {
        let id = postId.removePrefix("t3_")
        let answer = try await client.post("/api/set_original_content", [
            ("id", id), ("fullname", "t3_\(id)"), ("should_set_oc", "true"), ("executed", "false"), ("r", subreddit),
        ])
        if let refused = SubmitError.all(answer).first { throw refused }
    }

    /// As `getLinkFlairs`, but a failed request throws (the composer offers to try again).
    /// A 403 / 404 is "no flairs".
    func loadLinkFlairs(_ subreddit: String) async throws -> [Flair] {
        do {
            let json = try await client.get("/r/\(subreddit)/api/link_flair_v2.json")
            return (json.arr() ?? []).map(Flair.fromJson).filter { !$0.text.isEmpty }
        } catch let e as RedditApiException where e.statusCode == 403 || e.statusCode == 404 {
            return []
        }
    }
}
