import Foundation

/// One of a subreddit's own rules (`/r/{sub}/about/rules`), offered as a report
/// reason (#325). A report under a sub rule goes to that sub's mods, the way the
/// official app does it; Reddit's site-wide reasons go to Reddit.
/// `kind` is "link" (posts), "comment" or "all". Port of Kotlin's SubredditRule.
struct SubredditRule: Equatable, Sendable {
    let shortName: String
    let kind: String

    func appliesTo(isComment: Bool) -> Bool {
        kind == "all" || kind.isEmpty || kind == (isComment ? "comment" : "link")
    }

    static func list(from json: JsonElement?) -> [SubredditRule] {
        (json["rules"].arr() ?? []).compactMap { r in
            guard r.obj() != nil else { return nil }
            let name = (r["short_name"].str() ?? "").trimmed
            return name.isEmpty ? nil : SubredditRule(shortName: name, kind: r["kind"].str() ?? "all")
        }
    }

    /// The rules that fit `fullname`: comments are `t1_`, everything else counts as a post.
    static func forThing(_ rules: [SubredditRule], _ fullname: String) -> [SubredditRule] {
        rules.filter { $0.appliesTo(isComment: fullname.hasPrefix("t1_")) }
    }
}

/// The form for `POST /api/report`. A sub rule is sent as `rule_reason` (plus
/// `reason`, and the sub as `sr_name`), so it lands in that sub's mod queue
/// under the rule; site reasons and free text keep sending `reason` alone.
func reportParams(_ fullname: String, reason: String, subreddit: String? = nil, subRule: Bool = false) -> Fields {
    if subRule, let subreddit, !subreddit.isEmpty {
        return [("thing_id", fullname), ("reason", reason), ("rule_reason", reason), ("sr_name", subreddit), ("api_type", "json")]
    }
    return [("thing_id", fullname), ("reason", reason)]
}
