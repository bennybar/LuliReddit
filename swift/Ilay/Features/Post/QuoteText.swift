import Foundation

/// Selected text as a Markdown quote to reply under (#337): every line behind
/// "> " (an empty one as a bare ">", so it stays one quote), then a blank line
/// to type on. Blank lines around the selection are dropped. Port of Kotlin's quoteForReply.
func quoteForReply(_ selection: String) -> String {
    var lines = selection.replacingOccurrences(of: "\r\n", with: "\n")
        .components(separatedBy: "\n")
        .map { line in String(line.reversed().drop(while: { $0.isWhitespace }).reversed()) }
    while lines.first?.isEmpty == true { lines.removeFirst() }
    while lines.last?.isEmpty == true { lines.removeLast() }
    if lines.isEmpty { return "" }
    return lines.map { $0.isEmpty ? ">" : "> \($0)" }.joined(separator: "\n") + "\n\n"
}

/// `quote` added under a reply's draft, or on its own when there's none.
func withQuote(_ draft: String?, _ quote: String) -> String {
    guard let draft, !draft.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty else { return quote }
    let trimmed = String(draft.reversed().drop(while: { $0.isWhitespace }).reversed())
    return trimmed + "\n\n" + quote
}
