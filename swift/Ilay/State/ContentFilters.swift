import Foundation
import Observation

/// User content filters: hide posts whose title contains a keyword, whose
/// domain or flair matches, or from a filtered subreddit; optionally hide all
/// NSFW posts and collapse AutoModerator comments. Local, per-account,
/// applied across every feed.
struct ContentFilters: Equatable, Sendable, Copyable {
    var keywords: [String] { didSet { keywordRegexes = ContentFilters.regexes(keywords) } }
    var domains: [String]
    var flairs: [String]
    var subreddits: [String] // lowercase names, without "r/"
    var hideNsfw: Bool
    var collapseAutoMod: Bool
    /// Users whose comments are hidden (a comment's ⋯ › Hide comments from…, #453): lowercase, without "u/".
    var users: [String]
    /// Users you've blocked, as Reddit last listed them plus any blocked here since (#453): lowercase.
    var blocked: [String]
    /// [hideNsfw] in search too (#471); off: only in feeds.
    var hideNsfwInSearch: Bool
    var hidesNsfwInSearch: Bool { hideNsfw && hideNsfwInSearch }
    /// [hideNsfw] on a community's or custom feed's own page too (#535); off: only in Home's feeds.
    var hideNsfwInCommunities: Bool
    var hidesNsfwInCommunities: Bool { hideNsfw && hideNsfwInCommunities }

    /// All keywords as one whole-word, any-script pattern ("cat" doesn't hide
    /// "vacation"), compiled once per filter set — it used to be compiled per
    /// keyword per post, each time a feed list was recomputed.
    /// One for every community (""), and one for each that has its own words (#552).
    private var keywordRegexes: [String: Re] = [:]

    init(keywords: [String] = [], domains: [String] = [], flairs: [String] = [], subreddits: [String] = [], hideNsfw: Bool = false, collapseAutoMod: Bool = false, users: [String] = [], blocked: [String] = [], hideNsfwInSearch: Bool = true, hideNsfwInCommunities: Bool = true) {
        self.keywords = keywords
        self.domains = domains
        self.flairs = flairs
        self.subreddits = subreddits
        self.hideNsfw = hideNsfw
        self.collapseAutoMod = collapseAutoMod
        self.users = users
        self.blocked = blocked
        self.hideNsfwInSearch = hideNsfwInSearch
        self.hideNsfwInCommunities = hideNsfwInCommunities
        keywordRegexes = ContentFilters.regexes(keywords)
    }

    private static func regexes(_ keywords: [String]) -> [String: Re] {
        Dictionary(grouping: keywords.filter { !$0.isEmpty }) { filterCommunity($0) ?? "" }.mapValues { words in
            let alternatives = words.map { NSRegularExpression.escapedPattern(for: filterText($0)) }.joined(separator: "|")
            return Re("(?<![\\p{L}\\p{N}])(?:\(alternatives))(?![\\p{L}\\p{N}])", ignoreCase: true)
        }
    }

    /// Whether [filter] applies in [sub] and what it looks for [matches].
    private func applies(_ filter: String, in sub: String, _ matches: (String) -> Bool) -> Bool {
        let only = filterCommunity(filter), word = filterText(filter)
        return !word.isEmpty && (only == nil || only == sub) && matches(word)
    }

    static func == (a: ContentFilters, b: ContentFilters) -> Bool {
        a.keywords == b.keywords && a.domains == b.domains && a.flairs == b.flairs && a.subreddits == b.subreddits
            && a.hideNsfw == b.hideNsfw && a.collapseAutoMod == b.collapseAutoMod && a.users == b.users && a.blocked == b.blocked
            && a.hideNsfwInSearch == b.hideNsfwInSearch && a.hideNsfwInCommunities == b.hideNsfwInCommunities
    }

    var isEmpty: Bool { keywords.isEmpty && domains.isEmpty && flairs.isEmpty && subreddits.isEmpty && blocked.isEmpty && !hideNsfw }

    /// Why a comment by [author] is hidden (#453): "blocked", "user" (its comments hidden), or nil.
    func commentRule(_ author: String) -> String? {
        if users.isEmpty && blocked.isEmpty { return nil }
        let a = author.lowercased()
        if blocked.contains(a) { return "blocked" }
        if users.contains(a) { return "user" }
        return nil
    }

    /// Whether [p] is hidden. A filtered subreddit still shows on its own page
    /// ([viewingSubreddit]) — the filter keeps it out of everything else.
    func hides(_ p: Post, viewingSubreddit: String? = nil) -> Bool { rule(p, viewingSubreddit: viewingSubreddit) != nil }

    /// The filter that hides [p], as (type, value): ("nsfw", ""), ("subreddit", name),
    /// ("keyword", word), ("domain", d) or ("flair", f); nil if none does. Named for
    /// "N posts hidden" (#419), which says which filter hid what. [page]: on a community's or
    /// custom feed's own page.
    func rule(_ p: Post, viewingSubreddit: String? = nil, page: Bool = false) -> (type: String, value: String)? {
        if p.over18 && (page ? hidesNsfwInCommunities : hideNsfw) { return ("nsfw", "") }
        // A blocked user's posts, as Reddit leaves them out (#453).
        if !blocked.isEmpty, blocked.contains(p.author.lowercased()) { return ("blocked", p.author.lowercased()) }
        let sub = p.subreddit.lowercased()
        if subreddits.contains(sub), viewingSubreddit?.lowercased() != sub { return ("subreddit", sub) }
        for scope in sub.isEmpty ? [""] : ["", sub] {
            guard let m = keywordRegexes[scope]?.firstMatch(p.title) else { continue }
            let found = scopedFilter(m.value, scope)
            return ("keyword", keywords.first { $0.caseInsensitiveCompare(found) == .orderedSame } ?? m.value.lowercased())
        }
        let domain = p.domain.lowercased()
        if let d = domains.first(where: { applies($0, in: sub) { domain.contains($0) } }) { return ("domain", d) }
        let flair = (p.linkFlairText ?? "").lowercased()
        if !flair.isEmpty, let f = flairs.first(where: { applies($0, in: sub) { flair.contains($0) } }) { return ("flair", f) }
        return nil
    }
}

// A keyword, domain or flair for one community only (#552) is kept as "text<tab>community":
// a tab can't be typed into the field, and the saved lists keep their shape.

func scopedFilter(_ text: String, _ community: String) -> String { community.isEmpty ? text : "\(text)\t\(community)" }

/// What a filter looks for.
func filterText(_ filter: String) -> String { String(filter.prefix { $0 != "\t" }) }

/// The one community (lowercase) a filter is for, or nil: every one.
func filterCommunity(_ filter: String) -> String? { filter.firstIndex(of: "\t").map { String(filter[filter.index(after: $0)...]) }?.nilIfEmpty }

@MainActor @Observable
final class ContentFiltersStore: UserScoped {
    private static let base = "content_filters"
    private static let leadingR = Re(#"^/?r/"#)
    private static let leadingU = Re(#"^/?u/"#)

    @ObservationIgnored private let prefs: Prefs
    @ObservationIgnored private var key = ContentFiltersStore.base
    private(set) var value = ContentFilters()

    init(prefs: Prefs) { self.prefs = prefs }

    func onUserChanged(_ username: String) {
        key = userScopedKey(prefs, username, ContentFiltersStore.base)
        guard let raw = prefs.getString(key), let m = parseJsonOrNull(raw) else {
            value = ContentFilters()
            return
        }
        func g(_ k: String) -> [String] { m[k].arr()?.compactMap { $0.content() } ?? [] }
        value = ContentFilters(keywords: g("keywords"), domains: g("domains"), flairs: g("flairs"), subreddits: g("subreddits"), hideNsfw: m["hideNsfw"].isTrue(), collapseAutoMod: m["collapseAutoMod"].isTrue(), users: g("users"), blocked: g("blocked"), hideNsfwInSearch: m["hideNsfwInSearch"].bool() ?? true, hideNsfwInCommunities: m["hideNsfwInCommunities"].bool() ?? true)
    }

    private func set(_ next: ContentFilters) {
        value = next
        let json: JsonElement = [
            "keywords": .strings(next.keywords), "domains": .strings(next.domains),
            "flairs": .strings(next.flairs), "subreddits": .strings(next.subreddits),
            "hideNsfw": .bool(next.hideNsfw), "hideNsfwInSearch": .bool(next.hideNsfwInSearch), "hideNsfwInCommunities": .bool(next.hideNsfwInCommunities), "collapseAutoMod": .bool(next.collapseAutoMod),
            "users": .strings(next.users), "blocked": .strings(next.blocked),
        ]
        prefs.setString(key, json.encoded())
    }

    /// [type] ∈ keyword | domain | subreddit | flair | user | blocked.
    private func list(_ type: String) -> [String] {
        switch type {
        case "keyword": return value.keywords
        case "domain": return value.domains
        case "subreddit": return value.subreddits
        case "user": return value.users
        case "blocked": return value.blocked
        default: return value.flairs
        }
    }

    private func withList(_ type: String, _ v: [String]) -> ContentFilters {
        value.with {
            switch type {
            case "keyword": $0.keywords = v
            case "domain": $0.domains = v
            case "subreddit": $0.subreddits = v
            case "user": $0.users = v
            case "blocked": $0.blocked = v
            default: $0.flairs = v
            }
        }
    }

    /// [community]: only there (#552), for a keyword, domain or flair.
    func add(_ type: String, _ raw: String, community: String = "") {
        var v = raw.trimmed.lowercased()
        if type == "subreddit" { v = ContentFiltersStore.leadingR.replace(v, with: "") }
        if type == "user" || type == "blocked" { v = ContentFiltersStore.leadingU.replace(v, with: "") }
        if v.isEmpty { return }
        v = scopedFilter(v, ContentFiltersStore.leadingR.replace(community.trimmed.lowercased(), with: ""))
        if list(type).contains(v) { return }
        set(withList(type, list(type) + [v]))
    }

    func remove(_ type: String, _ v: String) { set(withList(type, list(type).filter { $0 != v })) }
    func setHideNsfw(_ v: Bool) { set(value.with { $0.hideNsfw = v }) }
    func setHideNsfwInSearch(_ v: Bool) { set(value.with { $0.hideNsfwInSearch = v }) }
    func setHideNsfwInCommunities(_ v: Bool) { set(value.with { $0.hideNsfwInCommunities = v }) }
    func setCollapseAutoMod(_ v: Bool) { set(value.with { $0.collapseAutoMod = v }) }

    /// The account [syncBlocked] last ran for: once per account a run, so threads don't each ask.
    @ObservationIgnored private var blockedSyncedFor: String?

    /// Reddit's list of the users you've blocked (#453), so their comments and posts are left
    /// out here too, blocked on the website or in another app included. Kept on the device.
    func syncBlocked() async {
        guard let session = app.session.session, !session.anonymous, blockedSyncedFor != key else { return }
        blockedSyncedFor = key
        do {
            let names = try await app.repository.getBlockedUsers()
            var seen = Set<String>()
            set(value.with { $0.blocked = names.map { $0.lowercased() }.filter { seen.insert($0).inserted } })
        } catch {
            blockedSyncedFor = nil
        }
    }
}
