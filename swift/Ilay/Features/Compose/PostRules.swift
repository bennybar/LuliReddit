import Foundation

/// A new post's type. Raw values are what drafts store; before "Images" there were
/// separate Image (2) and Gallery (3) types: both read as `.images`.
enum PostKind: Int, CaseIterable, Hashable, Sendable {
    case text = 0, link = 1, images = 2, video = 4

    /// A stored kind, including the old Image / Gallery ones.
    static func stored(_ raw: Int?) -> PostKind {
        guard let raw else { return .text }
        return raw == 3 ? .images : PostKind(rawValue: raw) ?? .text
    }

    var icon: String {
        switch self {
        case .text: "text.alignleft"
        case .link: "link"
        case .images: "photo.on.rectangle.angled"
        case .video: "video"
        }
    }

    var label: String {
        switch self {
        case .text: "Text"
        case .link: "Link"
        case .images: "Images"
        case .video: "Video"
        }
    }
}

/// Something about the post that the community (or Reddit) won't take, and where.
struct PostProblem: Equatable, Sendable {
    enum Field: Sendable { case community, title, body, url, flair, media, kind }
    let field: Field
    let message: String
}

/// What a community allows and asks of a new post: its `post_requirements` and its
/// `about` (`submission_type`, `allow_images`…, `submit_text`). Unknown parts allow
/// everything: Reddit has the last word when posting.
struct PostRules: Equatable, Sendable {
    enum BodyPolicy: Equatable, Sendable { case optional, required, notAllowed }

    var allowsText = true
    var allowsLinks = true
    var allowsImages = true
    var allowsGalleries = true
    var allowsVideos = true
    var flairRequired = false
    var titleMin = 0
    var titleMax = TextLimit.title
    /// The title must hold one of these (any case).
    var titleRequired: [String] = []
    var titleBlacklist: [String] = []
    var bodyPolicy = BodyPolicy.optional
    var bodyMin = 0
    var bodyMax = TextLimit.postBody
    var bodyRequired: [String] = []
    var bodyBlacklist: [String] = []
    var domainBlacklist: [String] = []
    var domainWhitelist: [String] = []
    var galleryMin = 2
    var galleryMax = 20
    /// The community's own words shown while posting (guidelines_text, then submit_text).
    var guidelines: String?
    var ocEnabled = false

    static func parse(requirements r: JsonElement?, about a: JsonElement?) -> PostRules {
        var rules = PostRules()
        func strings(_ key: String) -> [String] { (r[key].arr() ?? []).compactMap { $0.str()?.trimmed.nilIfEmpty } }
        if let a {
            // "any", "link" (no text posts) or "self" (text posts only).
            switch a["submission_type"].str() {
            case "link": rules.allowsText = false
            case "self": rules.allowsLinks = false; rules.allowsImages = false; rules.allowsGalleries = false; rules.allowsVideos = false
            default: break
            }
            if a["allow_images"].bool() == false { rules.allowsImages = false }
            if a["allow_galleries"].bool() == false { rules.allowsGalleries = false }
            if a["allow_videos"].bool() == false { rules.allowsVideos = false }
            rules.ocEnabled = a["original_content_tag_enabled"].isTrue()
            rules.guidelines = a["submit_text"].str()?.trimmed.nilIfEmpty
        }
        if let r {
            rules.flairRequired = r["is_flair_required"].isTrue()
            if let n = r["title_text_min_length"].int(), n > 0 { rules.titleMin = n }
            if let n = r["title_text_max_length"].int(), n > 0 { rules.titleMax = min(n, TextLimit.title) }
            rules.titleRequired = strings("title_required_strings")
            rules.titleBlacklist = strings("title_blacklisted_strings")
            switch r["body_restriction_policy"].str() {
            case "required": rules.bodyPolicy = .required
            case "notAllowed": rules.bodyPolicy = .notAllowed
            default: break
            }
            if let n = r["body_text_min_length"].int(), n > 0 { rules.bodyMin = n }
            if let n = r["body_text_max_length"].int(), n > 0 { rules.bodyMax = min(n, TextLimit.postBody) }
            rules.bodyRequired = strings("body_required_strings")
            rules.bodyBlacklist = strings("body_blacklisted_strings")
            rules.domainBlacklist = strings("domain_blacklist").map { $0.lowercased() }
            rules.domainWhitelist = strings("domain_whitelist").map { $0.lowercased() }
            if let n = r["gallery_min_items"].int(), n > 0 { rules.galleryMin = max(n, 2) }
            if let n = r["gallery_max_items"].int(), n > 0 { rules.galleryMax = n }
            if let text = r["guidelines_text"].str()?.trimmed.nilIfEmpty { rules.guidelines = text }
        }
        return rules
    }

    /// Whether the community takes this type of post. Images counts one image as an
    /// image post, more as a gallery.
    func allows(_ kind: PostKind, images: Int = 1) -> Bool {
        switch kind {
        case .text: allowsText
        case .link: allowsLinks
        case .images: images > 1 ? allowsGalleries : allowsImages
        case .video: allowsVideos
        }
    }

    /// Everything the post breaks, in the order of the form.
    func problems(kind: PostKind, title: String, body: String, url: String, hasFlair: Bool, images: Int) -> [PostProblem] {
        var out: [PostProblem] = []
        let t = title.trimmed
        let lowTitle = t.lowercased()
        if !t.isEmpty {
            let length = redditLength(t)
            if length < titleMin { out.append(PostProblem(field: .title, message: "The title needs at least \(titleMin) characters here.")) }
            if length > titleMax { out.append(PostProblem(field: .title, message: "The title can have at most \(titleMax) characters here.")) }
            if !titleRequired.isEmpty, !titleRequired.contains(where: { lowTitle.contains($0.lowercased()) }) {
                out.append(PostProblem(field: .title, message: "The title must include one of: \(titleRequired.joined(separator: ", "))."))
            }
            if let bad = titleBlacklist.first(where: { lowTitle.contains($0.lowercased()) }) {
                out.append(PostProblem(field: .title, message: "The title can't include \"\(bad)\" here."))
            }
        }
        if flairRequired, !hasFlair { out.append(PostProblem(field: .flair, message: "This community needs a flair on every post.")) }
        let b = body.trimmed
        let lowBody = b.lowercased()
        if kind == .text {
            if bodyPolicy == .required, b.isEmpty { out.append(PostProblem(field: .body, message: "This community needs text in the post.")) }
            if bodyPolicy == .notAllowed, !b.isEmpty { out.append(PostProblem(field: .body, message: "This community takes titles only: no text in the post.")) }
            if !b.isEmpty {
                let length = redditLength(b)
                if length < bodyMin { out.append(PostProblem(field: .body, message: "The text needs at least \(bodyMin) characters here.")) }
                if length > bodyMax { out.append(PostProblem(field: .body, message: "The text can have at most \(bodyMax) characters here.")) }
                if !bodyRequired.isEmpty, !bodyRequired.contains(where: { lowBody.contains($0.lowercased()) }) {
                    out.append(PostProblem(field: .body, message: "The text must include one of: \(bodyRequired.joined(separator: ", "))."))
                }
            }
        }
        if !b.isEmpty, let bad = bodyBlacklist.first(where: { lowBody.contains($0.lowercased()) }) {
            out.append(PostProblem(field: .body, message: "The text can't include \"\(bad)\" here."))
        }
        if kind == .link, let host = URL(string: url.trimmed)?.host?.lowercased() {
            let matches = { (domain: String) in host == domain || host.hasSuffix(".\(domain)") }
            if domainBlacklist.contains(where: matches) {
                out.append(PostProblem(field: .url, message: "This community doesn't take links to \(host)."))
            } else if !domainWhitelist.isEmpty, !domainWhitelist.contains(where: matches) {
                out.append(PostProblem(field: .url, message: "This community only takes links to: \(domainWhitelist.joined(separator: ", "))."))
            }
        }
        if kind == .images, images > 1 {
            if images < galleryMin { out.append(PostProblem(field: .media, message: "A gallery here needs at least \(galleryMin) images.")) }
            if images > galleryMax { out.append(PostProblem(field: .media, message: "A gallery here can have at most \(galleryMax) images.")) }
        }
        if !allows(kind, images: max(images, 1)) {
            out.append(PostProblem(field: .kind, message: "This community doesn't take \(kind == .images && images > 1 ? "gallery" : kind.label.lowercased()) posts."))
        }
        return out
    }
}

/// One error Reddit sent back for a submit: its code (`SUBMIT_VALIDATION_FLAIR_REQUIRED`,
/// `RATELIMIT`…), its own message and the form field it names; shown in plain words,
/// with the field to fix.
struct SubmitError: LocalizedError, Equatable {
    let code: String
    let message: String
    let field: String

    /// Every error in a submit's answer (`json.errors`: [code, message, field] each).
    static func all(_ body: JsonElement?) -> [SubmitError] {
        (body["json"]["errors"].arr() ?? []).compactMap { e in
            guard let list = e.arr(), !list.isEmpty else { return nil }
            return SubmitError(code: list[0].str() ?? "", message: list.count > 1 ? list[1].content() ?? "" : "", field: list.count > 2 ? list[2].str() ?? "" : "")
        }
    }

    var target: PostProblem.Field? {
        switch code {
        case "SUBMIT_VALIDATION_FLAIR_REQUIRED", "INVALID_FLAIR_TEMPLATE_ID": return .flair
        case "SUBREDDIT_NOEXIST", "SUBREDDIT_NOTALLOWED", "SUBREDDIT_REQUIRED", "BAD_SR_NAME", "USER_BANNED", "BANNED_FROM_SUBREDDIT": return .community
        case "NO_SELFS", "NO_LINKS", "NO_IMAGES", "NO_VIDEOS", "NO_GALLERIES": return .kind
        case "ALREADY_SUB", "BAD_URL", "NO_URL", "DOMAIN_BANNED": return .url
        default: break
        }
        if code.hasPrefix("SUBMIT_VALIDATION_TITLE") { return .title }
        if code.hasPrefix("SUBMIT_VALIDATION_BODY") { return .body }
        if code.hasPrefix("SUBMIT_VALIDATION_LINK") || code.hasPrefix("SUBMIT_VALIDATION_DOMAIN") { return .url }
        if code.hasPrefix("SUBMIT_VALIDATION_GALLERY") { return .media }
        switch field {
        case "title": return .title
        case "text": return .body
        case "url": return .url
        case "sr": return .community
        case "flair": return .flair
        default: return nil
        }
    }

    /// Reddit's wait from a RATELIMIT message ("…Take a break for 5 minutes…").
    static func wait(in message: String) -> String? {
        Re(#"(\d+)\s+(minutes?|seconds?|hours?)"#, ignoreCase: true).firstMatch(message).map { "\($0.groups[1]) \($0.groups[2].lowercased())" }
    }

    var errorDescription: String? {
        let own = message.trimmed.nilIfEmpty
        switch code {
        case "RATELIMIT":
            return Self.wait(in: message).map { "Reddit wants you to wait \($0) before posting again." } ?? "You're posting too often: wait a few minutes and try again."
        // "That was a tricky one. Why don't you try that again.": Reddit asks a new or
        // low-karma account for a captcha, which only its own site and app can show.
        case "BAD_CAPTCHA": return "Reddit wants a captcha before this account can post, and only its own site and app can show one. It asks new and low-karma accounts: post from reddit.com or the Reddit app for now."
        case "SUBMIT_VALIDATION_FLAIR_REQUIRED": return "This community needs a flair on every post: pick one."
        case "INVALID_FLAIR_TEMPLATE_ID": return "That flair isn't available any more: pick another."
        case "SUBREDDIT_NOEXIST", "BAD_SR_NAME": return "There's no community by that name."
        case "SUBREDDIT_NOTALLOWED": return "You can't post in this community (it may be private or restricted)."
        case "SUBREDDIT_REQUIRED": return "Choose a community to post in."
        case "USER_BANNED", "BANNED_FROM_SUBREDDIT": return "You're banned from posting in this community."
        case "NO_SELFS": return "This community doesn't take text posts."
        case "NO_LINKS": return "This community doesn't take link posts."
        case "NO_IMAGES": return "This community doesn't take image posts."
        case "NO_VIDEOS": return "This community doesn't take video posts."
        case "NO_GALLERIES": return "This community doesn't take galleries."
        case "ALREADY_SUB": return "That link was already posted in this community recently."
        case "BAD_URL", "NO_URL": return "That isn't a link Reddit accepts."
        case "DOMAIN_BANNED": return "Reddit doesn't take links to that site."
        case "NO_TEXT": return field == "title" ? "Add a title." : own ?? "Something is missing."
        case "TOO_LONG": return field == "title" ? "The title is too long." : field == "text" ? "The text is too long." : own ?? "Something is too long."
        default: return own ?? code.replacingOccurrences(of: "_", with: " ").capitalized
        }
    }
}

/// Moves `from` to where `to` was (gallery order); out-of-range indices change nothing.
func movedItem<T>(_ items: [T], from: Int, to: Int) -> [T] {
    guard items.indices.contains(from), items.indices.contains(to), from != to else { return items }
    var out = items
    out.insert(out.remove(at: from), at: to)
    return out
}

/// The new post's id from a gallery submit's answer: `json.data.id` ("t3_…" or bare)
/// or its `url`'s /comments/<id>/.
func newPostId(_ body: JsonElement?) -> String? {
    let data = body["json"]["data"]
    if let id = data["id"].str()?.nilIfEmpty { return id.removePrefix("t3_") }
    if let url = data["url"].str(), let m = Re(#"/comments/([a-z0-9]+)"#).firstMatch(url) { return m.groups[1] }
    return nil
}

/// A file picked for the post (an image of Images, or the video), copied into the app
/// so it survives in the draft; with the image's gallery caption and link.
struct ComposeFile: Equatable, Identifiable, Sendable {
    var id: String
    var mimeType: String
    var caption = ""
    var link = ""

    var isVideo: Bool { mimeType.hasPrefix("video/") }
    var url: URL { ComposeFile.directory.appendingPathComponent(id) }
    var filename: String { "\(isVideo ? "video" : "image").\(mimeType.substringAfter("/", missing: "jpg").replacingOccurrences(of: "jpeg", with: "jpg"))" }

    static let directory: URL = {
        let dir = URL.applicationSupportDirectory.appendingPathComponent("compose_media", isDirectory: true)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        return dir
    }()

    /// Keeps a picked file; throws if it can't be written.
    static func keep(_ media: MediaAttachment) throws -> ComposeFile {
        let file = ComposeFile(id: UUID().uuidString, mimeType: media.mimeType)
        try media.bytes.write(to: file.url, options: .atomic)
        return file
    }

    func read() throws -> MediaAttachment {
        guard let bytes = try? Data(contentsOf: url) else { throw AppException("A picked file is gone: pick it again.") }
        return MediaAttachment(bytes: bytes, filename: filename, mimeType: mimeType, isVideo: isVideo)
    }

    func delete() { try? FileManager.default.removeItem(at: url) }

    /// Deletes the copies none of `drafts` (saved post drafts' JSON) names, as Kotlin's
    /// `ComposeMedia.purge`: a file's name is its id, which a draft that keeps it holds.
    static func purge(keeping drafts: [String]) {
        let named = drafts.joined(separator: "\n")
        for name in (try? FileManager.default.contentsOfDirectory(atPath: directory.path)) ?? [] where !named.contains(name) {
            try? FileManager.default.removeItem(at: directory.appendingPathComponent(name))
        }
    }

    var json: JsonElement { ["id": .string(id), "mime": .string(mimeType), "caption": .string(caption), "link": .string(link)] }

    static func from(_ j: JsonElement?) -> ComposeFile? {
        guard let id = j["id"].str()?.nilIfEmpty, let mime = j["mime"].str() else { return nil }
        let file = ComposeFile(id: id, mimeType: mime, caption: j["caption"].str() ?? "", link: j["link"].str() ?? "")
        return FileManager.default.fileExists(atPath: file.url.path) ? file : nil
    }
}

/// Post drafts, one per community ("compose_post_<name>"), and one with no community
/// yet ("compose_post", also where drafts were kept before).
enum PostDraftKey {
    static let none = "compose_post"

    static func of(_ subreddit: String) -> String {
        let name = subreddit.trimmed.removePrefix("r/").lowercased()
        return name.isEmpty ? none : "\(none)_\(name)"
    }

    static func isPost(_ key: String) -> Bool { key == none || key.hasPrefix("\(none)_") }
}

/// Everything a post draft keeps.
struct PostDraft: Equatable {
    var subreddit = ""
    var title = ""
    var body = ""
    var url = ""
    var kind = PostKind.text
    var flairId: String?
    var flairText: String?
    var nsfw = false
    var spoiler = false
    var oc = false
    var sendReplies = true
    var images: [ComposeFile] = []
    var video: ComposeFile?
    /// Inline photos and videos by asset id, for the preview: a local copy as
    /// `localPrefix` + its `ComposeFile` id (an upload can't be read until the post
    /// exists: S3 answers 403), else the upload's address. Not the copy's path: the
    /// app's folder moves between installs and updates.
    var inlineUrls: [String: String] = [:]

    static let localPrefix = "compose-media:"

    /// `inlineUrls` with the local copies as their file URLs now, for the preview.
    var previewMedia: [String: String] {
        inlineUrls.mapValues { value in
            value.hasPrefix(Self.localPrefix)
                ? ComposeFile.directory.appendingPathComponent(String(value.dropFirst(Self.localPrefix.count))).absoluteString
                : value
        }
    }

    /// Deletes the local copies `inlineUrls` names (posted, or the draft thrown away).
    func deleteInlineCopies() {
        for value in inlineUrls.values where value.hasPrefix(Self.localPrefix) {
            let id = String(value.dropFirst(Self.localPrefix.count))
            guard !id.isEmpty, !id.contains("/"), !id.contains("..") else { continue }
            try? FileManager.default.removeItem(at: ComposeFile.directory.appendingPathComponent(id))
        }
    }

    /// Deletes every file the draft keeps (the draft deleted, or given up for another).
    func deleteFiles() {
        images.forEach { $0.delete() }
        video?.delete()
        deleteInlineCopies()
    }

    /// Something worth keeping (the community alone isn't).
    var hasContent: Bool { !title.isBlank || !body.isBlank || !url.isBlank || !images.isEmpty || video != nil }

    var encoded: String {
        var o: JsonObject = [
            "sr": .string(subreddit), "title": .string(title), "body": .string(body), "url": .string(url),
            "kind": .int(kind.rawValue), "nsfw": .bool(nsfw), "spoiler": .bool(spoiler), "oc": .bool(oc), "sendReplies": .bool(sendReplies),
            "images": .array(images.map(\.json)),
        ]
        if let flairId { o["flairId"] = .string(flairId) }
        if let flairText { o["flairText"] = .string(flairText) }
        if let video { o["video"] = video.json }
        if !inlineUrls.isEmpty {
            var inline = JsonObject()
            for (id, url) in inlineUrls.sorted(by: { $0.key < $1.key }) { inline[id] = .string(url) }
            o["inline"] = .object(inline)
        }
        return o.encoded()
    }

    static func decode(_ text: String?) -> PostDraft? {
        guard let m = text.flatMap(parseJsonOrNull) else { return nil }
        var d = PostDraft()
        d.subreddit = m["sr"].str() ?? ""
        d.title = m["title"].str() ?? ""
        d.body = m["body"].str() ?? ""
        d.url = m["url"].str() ?? ""
        d.kind = .stored(m["kind"].int())
        d.flairId = m["flairId"].str()
        d.flairText = m["flairText"].str()
        d.nsfw = m["nsfw"].isTrue()
        d.spoiler = m["spoiler"].isTrue()
        d.oc = m["oc"].isTrue()
        d.sendReplies = m["sendReplies"].bool() ?? true
        d.images = (m["images"].arr() ?? []).compactMap(ComposeFile.from)
        d.video = ComposeFile.from(m["video"])
        if case .object(let inline)? = m["inline"] {
            for (id, url) in inline { if let url = url.str() { d.inlineUrls[id] = url } }
        }
        return d
    }
}
