import SwiftUI

/// Manage content filters: keywords (title), domains, subreddits and flairs
/// that hide matching posts across all feeds.
struct ContentFiltersScreen: View {
    var body: some View {
        let store = app.contentFilters
        let filters = store.value
        List {
            Section {
                FilterSection(hint: "e.g. spoiler", type: "keyword", values: filters.keywords)
            } header: {
                Text("Title keywords")
            } footer: {
                Text("Hide posts that match these. Filters are stored only on this device and apply to every feed, or to one community if you choose it.")
            }
            Section("Domains") {
                FilterSection(hint: "e.g. twitter.com", type: "domain", values: filters.domains)
            }
            Section {
                FilterSection(hint: "e.g. politics", type: "subreddit", values: filters.subreddits)
            } header: {
                Text("Subreddits")
            } footer: {
                Text("Hidden from the frontpage, For You, Popular and custom feeds. Its own page still shows it.")
            }
            Section("Flairs") {
                FilterSection(hint: "e.g. Politics", type: "flair", values: filters.flairs)
            }
            // A comment's ⋯ › Hide comments from… (#453): listed here to have them back.
            Section("Users whose comments are hidden") {
                FilterSection(hint: "e.g. spez", type: "user", values: filters.users)
            }
            Section {
                Toggle(isOn: Binding(get: { filters.hideNsfw }, set: store.setHideNsfw)) {
                    SettingLabel(title: "Hide NSFW posts", subtitle: "Remove them from feeds instead of blurring")
                }
                if filters.hideNsfw {
                    Toggle(isOn: Binding(get: { filters.hideNsfwInSearch }, set: store.setHideNsfwInSearch)) {
                        SettingLabel(title: "Also in search", subtitle: "Hide NSFW posts and communities from search results too")
                    }
                    Toggle(isOn: Binding(get: { filters.hideNsfwInCommunities }, set: store.setHideNsfwInCommunities)) {
                        SettingLabel(title: "Also in communities and custom feeds", subtitle: "Hide NSFW posts on a community's or custom feed's own page too. Off: only in Home's feeds")
                    }
                }
            }
        }
        .listStyle(.insetGrouped)
        .navigationTitle("Content filters")
    }
}

private struct FilterSection: View {
    let hint: String
    let type: String
    let values: [String]

    @State private var text = ""
    // For one community only (#552): its name, kept for the next word added.
    @State private var oneOnly = false
    @State private var community = ""
    private var ready: Bool { !text.isBlank && (!oneOnly || !community.isBlank) }

    private func add() {
        guard ready else { return }
        app.contentFilters.add(type, text, community: oneOnly ? community : "")
        text = ""
    }

    var body: some View {
        HStack {
            TextField(hint, text: $text)
                .textInputAutocapitalization(.never)
                .autocorrectionDisabled()
                .submitLabel(.done)
                .onSubmit(add)
            Button("Add", action: add)
                .buttonStyle(.borderless)
                .disabled(!ready)
        }
        .alignmentGuide(.listRowSeparatorLeading) { _ in 0 } // the whole row's line, not just under Add
        if type == "keyword" || type == "domain" || type == "flair" {
            Toggle("Only in one community", isOn: $oneOnly.animation())
            if oneOnly {
                TextField("Community, e.g. pics", text: $community)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .submitLabel(.done)
                    .onSubmit(add)
            }
        }
        ForEach(values, id: \.self) { value in
            let name = filterText(value) + (filterCommunity(value).map { " · r/\($0)" } ?? "")
            HStack {
                Text(name)
                Spacer()
                Button("Remove \(name)", systemImage: "xmark.circle.fill") {
                    app.contentFilters.remove(type, value)
                }
                .labelStyle(.iconOnly)
                .buttonStyle(.borderless)
                .foregroundStyle(.secondary)
            }
        }
    }
}
