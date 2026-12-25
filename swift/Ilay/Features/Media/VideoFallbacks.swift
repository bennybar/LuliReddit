import Foundation

/// A video's other addresses (Reddit's plain mp4, RedGifs' SD file), by the address the
/// players start with (#371): Reddit sometimes refuses one of them (an HLS playlist
/// answering 403) while another plays, so a failed load tries the next before giving up.
/// Filled by `postVideoUrl` and `Redgifs.resolve`; the most recent few hundred videos are kept.
enum VideoFallbacks {
    private static let max = 300
    private static let lock = NSLock()
    private static var map: [String: [String]] = [:]
    private static var order: [String] = [] // Oldest first.

    static func remember(_ primary: String, _ others: [String]) {
        var rest: [String] = []
        for other in others where !other.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty && other != primary && !rest.contains(other) {
            rest.append(other)
        }
        lock.withLock {
            // Asked for on every draw of a video's card: nothing to do when it's known.
            if map[primary] ?? [] == rest { return }
            order.removeAll { $0 == primary }
            if rest.isEmpty {
                map[primary] = nil
                return
            }
            map[primary] = rest
            order.append(primary)
            if order.count > max { map[order.removeFirst()] = nil }
        }
    }

    /// The address to try after `current` failed, for the video that starts at `primary`; nil when none is left.
    static func next(_ primary: String, _ current: String) -> String? {
        let all = [primary] + lock.withLock { map[primary] ?? [] }
        guard let i = all.firstIndex(of: current), i + 1 < all.count else { return nil }
        return all[i + 1]
    }

    static func clear() {
        lock.withLock {
            map.removeAll()
            order.removeAll()
        }
    }
}
