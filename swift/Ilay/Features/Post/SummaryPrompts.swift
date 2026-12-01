import Foundation

/// One way to summarize a thread: a built-in `SummaryStyle` or one of the user's own
/// (Settings › AI › My prompts). `instruction` goes into the summary's system prompt.
struct SummaryPrompt: Equatable, Identifiable, Sendable {
    static let builtInPrefix = "builtin:"

    let id: String
    var name: String
    var instruction: String

    var builtIn: Bool { id.hasPrefix(Self.builtInPrefix) }
}

/// The user's own summary prompts, kept in prefs as one JSON string (`prefsKey`) so
/// backups carry them; `selectedKey` names the one in use ("" = the built-in style at
/// `aiSummaryStyle`). Same keys and format as Android.
enum SummaryPrompts {
    static let prefsKey = "aiPrompts"
    static let selectedKey = "aiSummaryPrompt"

    static let builtIns: [SummaryPrompt] = SummaryStyle.allCases.map {
        SummaryPrompt(id: "\(SummaryPrompt.builtInPrefix)\($0.rawValue)", name: $0.label, instruction: $0.instruction)
    }

    /// The saved prompts; entries without a name or instruction, and repeats, are dropped.
    static func parse(_ raw: String?) -> [SummaryPrompt] {
        guard let data = raw?.data(using: .utf8),
              let list = (try? JSONSerialization.jsonObject(with: data)) as? [Any] else { return [] }
        var seen = Set<String>()
        return list.compactMap { e in
            guard let o = e as? [String: Any],
                  let id = (o["id"] as? String)?.trimmed, !id.isEmpty, !id.hasPrefix(SummaryPrompt.builtInPrefix),
                  let name = (o["name"] as? String)?.trimmed, !name.isEmpty,
                  let instruction = (o["instruction"] as? String)?.trimmed, !instruction.isEmpty,
                  seen.insert(id).inserted else { return nil }
            return SummaryPrompt(id: id, name: name, instruction: instruction)
        }
    }

    static func encode(_ prompts: [SummaryPrompt]) -> String {
        let list = prompts.map { ["id": $0.id, "name": $0.name, "instruction": $0.instruction] }
        guard let data = try? JSONSerialization.data(withJSONObject: list, options: [.sortedKeys]) else { return "[]" }
        return String(decoding: data, as: UTF8.self)
    }

    /// The prompt summaries use: the selected own prompt, else the built-in style at `styleIndex`.
    static func resolve(styleIndex: Int, selectedId: String, prompts: [SummaryPrompt]) -> SummaryPrompt {
        prompts.first { $0.id == selectedId } ?? builtIns[min(max(styleIndex, 0), builtIns.count - 1)]
    }

    static func newId() -> String { UUID().uuidString.lowercased() }

    /// `prompts` with `prompt` added, or replacing the one with its id.
    static func upsert(_ prompts: [SummaryPrompt], _ prompt: SummaryPrompt) -> [SummaryPrompt] {
        prompts.contains { $0.id == prompt.id } ? prompts.map { $0.id == prompt.id ? prompt : $0 } : prompts + [prompt]
    }
}
