import Foundation

/// Version comparison and release notes, as the Android app's update check uses them.
///
/// GitHub releases are the Android app's (their assets are APKs), so iOS has no update
/// check: not at launch, and no longer in Settings either. Updates come as new builds.
enum UpdateChecker {
    /// A release's notes without the "Download `….apk`" footer, which the notice's button replaces.
    static func releaseNotes(_ body: String?) -> String? {
        guard let body else { return nil }
        let kept = body.components(separatedBy: "\n").filter { !$0.trimmingCharacters(in: .whitespaces).hasPrefix("Download `") }
        return kept.joined(separator: "\n").trimmingCharacters(in: .whitespacesAndNewlines).nilIfEmpty
    }

    /// Semver-ish: 1.0.51 < 2.0.0-beta1 < 2.0.0-beta2 < 2.0.0.
    /// A prerelease sorts before the same version without a suffix.
    static func compareVersions(_ a: String, _ b: String) -> Int {
        func parts(_ v: String) -> ([Int], String?) {
            (v.substringBefore("-").components(separatedBy: ".").map { Int($0) ?? 0 }, v.substringAfter("-", missing: "").nilIfEmpty)
        }
        func order<T: Comparable>(_ x: T, _ y: T) -> Int { x < y ? -1 : x > y ? 1 : 0 }
        let (ma, pa) = parts(a)
        let (mb, pb) = parts(b)
        for i in 0..<3 {
            let x = i < ma.count ? ma[i] : 0
            let y = i < mb.count ? mb[i] : 0
            if x != y { return order(x, y) }
        }
        switch (pa, pb) {
        case (nil, nil): return 0
        case (nil, _): return 1
        case (_, nil): return -1
        case let (pa?, pb?):
            let na = Int(pa.filter(\.isNumber)) ?? 0
            let nb = Int(pb.filter(\.isNumber)) ?? 0
            let la = pa.filter(\.isLetter)
            let lb = pb.filter(\.isLetter)
            return la != lb ? order(la, lb) : order(na, nb)
        }
    }
}
