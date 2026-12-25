import Foundation

/// Summary styles for AI thread summaries. Persisted by index (`aiSummaryStyle`).
enum SummaryStyle: Int, CaseIterable, Sendable {
    case tldr, points, debate, eli5

    var label: String {
        switch self {
        case .tldr: return "TL;DR"
        case .points: return "Key points"
        case .debate: return "Consensus & disagreements"
        case .eli5: return "Explain like I'm 5"
        }
    }

    var instruction: String {
        switch self {
        case .tldr: return "Give a tight 2-4 sentence TL;DR of the discussion."
        case .points:
            return "Summarize as concise markdown bullet points: the post in one line, "
                + "then the main takeaways, notable opinions, and any useful facts "
                + "or links raised in the comments."
        case .debate:
            return "Summarize what the commenters broadly agree on, then the main points "
                + "of disagreement or debate, as short markdown sections."
        case .eli5:
            return "Explain the post and what people are saying in simple, plain language "
                + "anyone could understand."
        }
    }
}

/// One chat turn in "Ask about this thread".
struct AiMessage: Equatable, Sendable {
    let fromUser: Bool
    let text: String
}

/// Minimal client for an OpenAI-compatible /v1/chat/completions endpoint.
/// Works with OpenAI or any compatible gateway (e.g. LiteLLM) via baseUrl.
enum AiService {
    private static let client: URLSession = {
        let c = Http.configuration(timeout: 90)
        // The whole request, however it trickles (the default is 7 days): a busy provider
        // can keep a request open without ever answering, which spun forever (#267).
        c.timeoutIntervalForResource = 150
        return URLSession(configuration: c)
    }()

    /// Returns the assistant's summary text, or throws with a readable message.
    static func summarize(baseUrl: String, apiKey: String, model: String, style: SummaryPrompt, threadText: String, language: String = "") async throws -> String {
        // Settings → AI → Summary language ("" = the thread's own).
        let lang = language.isEmpty ? "Write the summary in the same language as the thread."
            : "Write the summary in \(language), whatever language the thread is in."
        let system = "You summarize Reddit threads accurately and neutrally. Do not invent details. \(style.instruction) \(lang)"
        return try await chat(baseUrl: baseUrl, apiKey: apiKey, model: model, messages: [("system", system), ("user", threadText)], feature: "summary")
    }

    /// Answers [question] about the thread in [threadText], continuing the
    /// conversation in [history] (alternating user / assistant turns, oldest
    /// first). Answers only from the thread, and says so when it can't tell.
    static func ask(baseUrl: String, apiKey: String, model: String, threadText: String, history: [AiMessage], question: String) async throws -> String {
        let system = "You answer questions about one Reddit thread: the post and its "
            + "comments, given in the first user message. Use only what the thread "
            + "says. If it doesn't answer the question, say so plainly instead of "
            + "guessing. When a point comes from a specific comment, cite it with "
            + "that comment's tag right after the point, like [c3] (several: [c3] [c7]); "
            + "don't write the tags any other way. Be concise and use markdown."
        var messages: [(String, String)] = [
            ("system", system),
            ("user", "THE THREAD:\n\(threadText)"),
            ("assistant", "Got it. Ask me anything about this thread."),
        ]
        for m in history { messages.append((m.fromUser ? "user" : "assistant", m.text)) }
        messages.append(("user", question))
        return try await chat(baseUrl: baseUrl, apiKey: apiKey, model: model, messages: messages, feature: "ask")
    }

    /// [texts] translated into [language] (its English name), in order: the
    /// fallback for languages the phone can't translate (Translate.swift). Sent
    /// as JSON arrays, in batches so a long thread fits a reply.
    static func translate(
        baseUrl: String, apiKey: String, model: String, texts: [String], language: String,
        onBatch: (_ batch: [String], _ translated: [String]) -> Void = { _, _ in }
    ) async throws -> [String] {
        let system = "Translate each string in the JSON array the user sends into \(language). Keep Markdown, "
            + "links, line breaks, u/ and r/ names as they are. Reply with only a JSON array of the "
            + "translations: the same number of strings, in the same order."
        return try await translateBatches(texts, onBatch: onBatch) { batch in
            try await chat(baseUrl: baseUrl, apiKey: apiKey, model: model, messages: [("system", system), ("user", JsonElement.strings(batch).encoded())], feature: "translate")
        }
    }

    /// `texts` in batches, one at a time, through `ask` (one request each). A batch whose
    /// reply doesn't hold its translations (a small model loses count on a long thread,
    /// #308) goes again in halves; a single text that still doesn't keeps its original,
    /// so one odd comment doesn't fail the whole thread. `onBatch`: each batch as it's
    /// done (the caller keeps it, so a later one failing doesn't lose it).
    static func translateBatches(
        _ texts: [String], onBatch: (_ batch: [String], _ translated: [String]) -> Void = { _, _ in },
        ask: ([String]) async throws -> String
    ) async throws -> [String] {
        func one(_ batch: [String]) async throws -> [String] {
            if let list = parseTranslations(try await ask(batch), count: batch.count) { return list }
            if batch.count == 1 { return batch }
            let half = batch.count / 2
            return try await one(Array(batch[..<half])) + one(Array(batch[half...]))
        }
        var out: [String] = []
        out.reserveCapacity(texts.count)
        for batch in Translate.batches(texts, maxChars: 6_000, maxCount: 60) {
            let done = try await one(batch)
            onBatch(batch, done)
            out += done
        }
        return out
    }

    /// The `count` translations in a reply: its JSON array of strings, even inside a
    /// ```json fence or after a model's own words; a lone translation may come as plain
    /// text. Nil when the reply doesn't hold `count` of them.
    static func parseTranslations(_ reply: String, count n: Int) -> [String]? {
        let text = Array(reply.trimmed)
        let ends = text.indices.filter { text[$0] == "]" }.reversed().prefix(8)
        for start in text.indices where text[start] == "[" {
            for end in ends {
                if end <= start { break }
                guard let arr = parseJsonOrNull(String(text[start...end])).arr(), arr.count == n else { continue }
                let strings = arr.compactMap { $0.str() }
                if strings.count == n { return strings }
            }
        }
        if n == 1, !text.contains("[") {
            var one = String(text)
            if one.hasPrefix("```") { one.removeFirst(3) }
            if one.hasSuffix("```") { one.removeLast(3) }
            return one.trimmed.nilIfEmpty.map { [$0] }
        }
        return nil
    }

    /// How long to wait before trying a rate-limited (429) request again, from its
    /// Retry-After (seconds); 5 s without one, and nil (give up) past 20 s.
    static func retryWait(_ retryAfter: String?) -> Double? {
        var v = retryAfter?.trimmed ?? ""
        if v.hasSuffix("s") { v.removeLast() }
        let secs = Double(v) ?? 5
        return secs > 20 ? nil : max(secs, 0.5)
    }

    /// One /v1/chat/completions call; returns the reply text or throws with a readable message.
    /// The Digest's one request (DigestAiPrompt.swift builds it and parses the reply).
    static func digest(baseUrl: String, apiKey: String, model: String, system: String, user: String) async throws -> String {
        try await chat(baseUrl: baseUrl, apiKey: apiKey, model: model, messages: [("system", system), ("user", user)], feature: "digest")
    }

    /// A failure is counted (anonymously: the provider's host, the status, [feature]).
    private static func chat(baseUrl: String, apiKey: String, model: String, messages: [(String, String)], feature: String) async throws -> String {
        guard let url = URL(string: chatUrl(baseUrl)), url.host != nil else {
            throw AppException("Could not reach the AI endpoint: bad address \(baseUrl)")
        }
        let body: JsonElement = [
            "model": .string(model),
            "messages": .array(messages.map { ["role": .string($0.0), "content": .string($0.1)] }),
        ]
        var req = URLRequest(url: url)
        req.httpMethod = "POST"
        req.setValue("Bearer \(apiKey)", forHTTPHeaderField: "Authorization")
        req.setValue("application/json", forHTTPHeaderField: "Content-Type")
        req.httpBody = Data(body.encoded().utf8)
        var res: (status: Int, body: Data, response: HTTPURLResponse)
        var retries = 0
        while true {
            do {
                res = try await client.send(req)
            } catch let e as URLError {
                if e.code == .cancelled { throw e }
                Analytics.aiError(baseUrl: baseUrl, status: 0, feature: feature)
                if e.code == .timedOut { throw AppException("The AI didn't answer in time. It may be busy: try again in a moment.") }
                throw AppException("Could not reach the AI endpoint: \(e.localizedDescription)")
            }
            // Rate-limited (a free plan's requests a minute, #308): wait as asked and go again, twice at most.
            guard res.status == 429, retries < 2, let wait = retryWait(res.response.value(forHTTPHeaderField: "Retry-After")) else { break }
            retries += 1
            try await Task.sleep(for: .seconds(wait))
        }
        let data = try? AppJson.parse(res.body)
        if res.status != 200 {
            Analytics.aiError(baseUrl: baseUrl, status: res.status, feature: feature)
            throw AppException(failureMessage(res.status, res.body))
        }
        guard let out = replyText(data) else { throw AppException("The AI returned an empty answer.") }
        return out
    }

    /// A reply's text: `choices[0].message.content` when it's a string. A provider's
    /// `"content": null` read as the text "null": that's no answer.
    static func replyText(_ data: JsonElement?) -> String? {
        data["choices"][0]["message"]["content"].str()?.trimmed.nilIfEmpty
    }

    /// A failed request's message: the provider's own (an `{"error": …}` object, or the
    /// `[{"error": …}]` array Gemini sends), and for 429 / 503 that it's busy, not broken (#267).
    static func failureMessage(_ status: Int, _ body: Data) -> String {
        let data = try? AppJson.parse(body)
        let obj = data?.arr()?.first ?? data
        let msg: String
        if let obj, obj.obj() != nil {
            let err = obj["error"]
            msg = err["message"].str() ?? err?.content() ?? err?.encoded() ?? obj.encoded()
        } else {
            msg = String(String(decoding: body, as: UTF8.self).trimmed.prefix(300))
        }
        let busy = switch status {
        case 429: "The AI service is rate-limiting requests: try again in a moment. "
        case 503: "The AI service is busy: try again in a moment. "
        default: ""
        }
        return "\(busy)AI request failed (\(status)): \(msg)"
    }

    /// The thread for Ask: like [buildThreadText], but each comment is tagged
    /// [c1], [c2]… so answers can cite them, plus [refs] (tag → comment) to turn
    /// those citations into links, and how many comments went in.
    struct CitedThread: Sendable {
        let text: String
        let refs: OrderedMap<Comment>
        let included: Int
        let loaded: Int
    }

    private static func header(_ post: Post) -> String {
        var s = "POST in r/\(post.subreddit) by u/\(post.author) — score \(post.score), \(post.numComments) comments\n"
        s += "TITLE: \(post.title)\n"
        if post.isSelf, !post.selftext.isBlank { s += "BODY: \(post.selftext.trimmed)\n" }
        return s
    }

    private static func ranked(_ comments: [Comment]) -> [Comment] {
        comments.filter { !$0.isMore && !$0.body.isBlank }.sorted { $0.score > $1.score }
    }

    private static func oneLine(_ body: String) -> String { body.replacingOccurrences(of: "\n", with: " ").trimmed }

    static func buildCitedThread(_ post: Post, _ comments: [Comment], maxChars: Int) -> CitedThread {
        var sb = header(post) + "\nTOP COMMENTS (most upvoted first), each with its tag:\n"
        var length = sb.length
        let rank = ranked(comments)
        var refs = OrderedMap<Comment>()
        for c in rank {
            let tag = "c\(refs.count + 1)"
            let line = "\n[\(tag)] [\(c.score)] u/\(c.author): \(oneLine(c.body))"
            length += line.length
            if length > maxChars { break }
            sb += line
            refs[tag] = c
        }
        sb += "\n\n(Included \(refs.count) of \(rank.count) comments, highest-scored first.)"
        return CitedThread(text: sb, refs: refs, included: refs.count, loaded: rank.count)
    }

    private static let citation = Re(#"\[(c\d+)]"#)

    /// Turns the answer's [c12] citations into links to those comments (`ilay-comment:<fullname>`).
    static func linkCitations(_ answer: String, _ refs: OrderedMap<Comment>) -> String {
        citation.replace(answer) { m in
            guard let c = refs[m.groups[1]] else { return "" }
            return "[u/\(c.author)](\(commentLink)\(c.fullname))"
        }
    }

    static let commentLink = "ilay-comment:"

    /// Builds the thread text to summarize: the post, then comments ordered by
    /// score (most upvoted first) until [maxChars] is reached.
    static func buildThreadText(_ post: Post, _ comments: [Comment], maxChars: Int) -> String {
        var sb = header(post) + "\nTOP COMMENTS (most upvoted first):\n"
        var length = sb.length
        let rank = ranked(comments)
        var included = 0
        for c in rank {
            let line = "\n[\(c.score)] u/\(c.author): \(oneLine(c.body))"
            length += line.length
            if length > maxChars { break }
            sb += line
            included += 1
        }
        sb += "\n\n(Included \(included) of \(rank.count) comments, highest-scored first.)"
        return sb
    }
}

private let trailingSlashes = Re("/+$")
private let versionEnd = Re(#"/v\d+[a-z]*(/openai)?$"#)

/// The chat endpoint under [baseUrl]. Providers document their base either
/// without the version (api.openai.com, a LiteLLM host) or with it
/// (api.groq.com/openai/v1, or Gemini's generativelanguage.googleapis.com/v1beta/openai,
/// #254): don't add a second /v1.
func chatUrl(_ baseUrl: String) -> String {
    let base = trailingSlashes.replace(baseUrl.trimmed, with: "")
    return versionEnd.contains(base) ? "\(base)/chat/completions" : "\(base)/v1/chat/completions"
}
