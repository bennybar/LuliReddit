import Foundation
import Observation

/// Users you've given a colour (#406, as Sync did): their name shows on a pill of it in
/// comments and on posts. Only on this device (in Backup, as every pref); not per account.
/// Stored as "name=RRGGBB" entries, names in lowercase.
@MainActor @Observable
final class UserColors {
    @ObservationIgnored private let prefs: Prefs
    private static let key = "userColors"

    /// Lowercase username to 0xRRGGBB.
    private(set) var colors: [String: Int]

    init(prefs: Prefs) {
        self.prefs = prefs
        var out: [String: Int] = [:]
        for e in prefs.getStringList(Self.key) ?? [] {
            let parts = e.split(separator: "=", maxSplits: 1).map(String.init)
            guard parts.count == 2, !parts[0].isEmpty, let rgb = Int(parts[1], radix: 16) else { continue }
            out[parts[0]] = rgb
        }
        colors = out
    }

    /// Gives `username` the colour `rgb` (0xRRGGBB), or takes it away (nil).
    func set(_ username: String, _ rgb: Int?) {
        colors[username.lowercased()] = rgb.map { $0 & 0xFFFFFF }
        if colors.isEmpty { prefs.remove(Self.key) }
        else { prefs.setStringList(Self.key, colors.map { "\($0.key)=\(String(format: "%06X", $0.value))" }) }
    }
}
