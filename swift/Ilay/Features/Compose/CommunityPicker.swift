import SwiftUI

/// New post's community picker: recently visited and your subscriptions, and a search
/// of all of Reddit as you type. `done` gets the chosen name (nil: cancelled).
struct CommunityPicker: View {
    let done: (String?) -> Void
    @State private var subs: [Subreddit]?
    @State private var failed = false
    @State private var query = ""
    @State private var found: [Subreddit] = []
    @State private var searching = false

    var body: some View {
        NavigationStack {
            Group {
                if !query.isBlank {
                    results
                } else if failed && recent.isEmpty {
                    ContentUnavailableView("Couldn't load your communities.", systemImage: "icloud.slash", description: Text("Search for one above."))
                } else if subs == nil && recent.isEmpty {
                    Loading().frame(maxWidth: .infinity, maxHeight: .infinity)
                } else {
                    List {
                        if !recent.isEmpty {
                            Section("Recently visited") { ForEach(recent, id: \.name) { row($0) } }
                        }
                        if let subs, !subs.isEmpty {
                            Section("Your communities") { ForEach(subs, id: \.name) { row($0) } }
                        }
                    }
                    .listStyle(.plain)
                }
            }
            .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always), prompt: "Search communities")
            .textInputAutocapitalization(.never)
            .autocorrectionDisabled()
            .navigationTitle("Post to")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel", systemImage: "xmark", role: .cancel) { done(nil) }
                }
            }
        }
        .task {
            do {
                subs = try await app.repository.getSubscribedSubreddits()
            } catch {
                failed = true
            }
        }
        // Reddit is asked once typing pauses.
        .task(id: query) {
            let q = query.trimmed.removePrefix("r/")
            found = []
            guard !q.isEmpty else { return }
            try? await Task.sleep(for: .milliseconds(350))
            if Task.isCancelled { return }
            searching = true
            let result = (try? await app.repository.searchSubreddits(q)) ?? []
            if !Task.isCancelled {
                found = result
                searching = false
            }
        }
    }

    private var recent: [Subreddit] {
        app.recentSubreddits.state.filter { !$0.name.lowercased().hasPrefix("u_") }.map { $0.asSubreddit() }
    }

    /// Yours that match first, then Reddit's, without repeats.
    private var matches: [Subreddit] {
        let q = query.trimmed.removePrefix("r/").lowercased()
        let mine = ((subs ?? []) + recent).filter { $0.name.lowercased().contains(q) }
        var seen = Set<String>()
        return (mine + found).filter { seen.insert($0.name.lowercased()).inserted }
    }

    @ViewBuilder private var results: some View {
        let list = matches
        if list.isEmpty {
            if searching {
                Loading().frame(maxWidth: .infinity, maxHeight: .infinity)
            } else {
                // The name as typed, for a community search doesn't find.
                List { typed }.listStyle(.plain)
            }
        } else {
            List {
                ForEach(list, id: \.name) { row($0) }
                typed
            }
            .listStyle(.plain)
        }
    }

    @ViewBuilder private var typed: some View {
        let name = query.trimmed.removePrefix("r/")
        if !name.isEmpty, !matches.contains(where: { $0.name.caseInsensitiveCompare(name) == .orderedSame }) {
            Button { done(name) } label: {
                Label("Use r/\(name)", systemImage: "arrow.right.circle").foregroundStyle(.tint)
            }
        }
    }

    private func row(_ s: Subreddit) -> some View {
        Button { done(s.name) } label: {
            HStack(spacing: 12) {
                LetterAvatar(name: s.name, size: 36, imageUrl: s.iconUrl)
                VStack(alignment: .leading, spacing: 2) {
                    Text(subredditName(s.namePrefixed)).foregroundStyle(.primary)
                    if s.subscribers > 0 {
                        Text("\(compactNumber(s.subscribers)) members").font(.caption).foregroundStyle(.secondary)
                    }
                }
                Spacer()
                if s.over18 {
                    Text("NSFW").font(.caption2.bold()).foregroundStyle(.red)
                }
            }
            .contentShape(.rect)
        }
        .buttonStyle(.plain)
    }
}
