import Foundation

/// An entry under the side bar's tabs (#109). Persisted by `rawValue` (never change one) in
/// `prefsKey`: their order, a hidden one as "-id". Settings can't be hidden: the
/// side bar may be the only way back in to it.
enum SideBarItem: String, CaseIterable, Sendable {
    case saved, customFeeds, history, offline, drafts, settings, recentlyVisited, favorites

    static let prefsKey = "sideBarItems"

    var label: String {
        switch self {
        case .saved: "Saved"
        case .customFeeds: "Custom feeds"
        case .history: "History"
        case .offline: "Read later"
        case .drafts: "Drafts"
        case .settings: "Settings"
        case .recentlyVisited: "Recently visited"
        case .favorites: "Favorites"
        }
    }

    /// The stored order: ids it doesn't know are dropped, and items missing from it are
    /// added, shown, in their default order (the enum's: the side bar before #109), so
    /// entries added later still appear. Settings is always shown.
    static func parse(_ stored: [String]?) -> [SideBarEntry] {
        var out: [SideBarEntry] = []
        for raw in stored ?? [] {
            let id = raw.hasPrefix("-") ? String(raw.dropFirst()) : raw
            guard let item = SideBarItem(rawValue: id), !out.contains(where: { $0.item == item }) else { continue }
            out.append(SideBarEntry(item: item, shown: !raw.hasPrefix("-") || item == .settings))
        }
        for item in allCases where !out.contains(where: { $0.item == item }) { out.append(SideBarEntry(item: item, shown: true)) }
        return out
    }

    static func toPrefs(_ entries: [SideBarEntry]) -> [String] { entries.map { $0.shown ? $0.item.rawValue : "-\($0.item.rawValue)" } }
}

struct SideBarEntry: Equatable, Sendable {
    var item: SideBarItem
    var shown: Bool
}
