import SwiftUI

/// The communities you've joined. One shared list: the Explore tab's, read by the
/// side bar too, so it costs no requests of its own.
@MainActor @Observable final class SubscriptionsViewModel {
    static let shared = SubscriptionsViewModel()

    private(set) var subs: Async<[Subreddit]> = .loading
    private var job: Task<Void, Never>?
    /// The account generation the list was loaded for (reload after a switch).
    private var loadedFor: Int?

    private init() {}

    /// The first load, or a fresh one after an account switch (each screen that shows the list asks).
    func loadIfNeeded() {
        if loadedFor != app.feed.version { load(force: loadedFor != nil) }
    }

    /// After a join, leave or follow on another page (a community's, a profile's): the list
    /// again, for Explore, the side bar and Home's favorites. Not before anything asked for it.
    func changed() {
        if loadedFor != nil { load() }
    }

    /// A star flipped: shown at once, before Reddit answers; the reload after puts the row in its place.
    func setFavorite(_ name: String, _ favorite: Bool) {
        guard case let .data(list) = subs else { return }
        subs = .data(list.map { s in s.name == name ? s.with { $0.userHasFavorited = favorite } : s })
    }

    @discardableResult func load(force: Bool = false) -> Task<Void, Never> {
        loadedFor = app.feed.version
        job?.cancel()
        let job = Task {
            if case .data = subs {} else { subs = .loading }
            do {
                let list = try await app.repository.getSubscribedSubreddits(force: force)
                if !Task.isCancelled { subs = .data(list) }
            } catch {
                // A loaded list stays: a reload after a join elsewhere failing blanked Explore and the side bar.
                if case .data = subs {} else if !Task.isCancelled { subs = .error(error) }
            }
        }
        self.job = job
        return job
    }
}
