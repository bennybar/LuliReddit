import SwiftUI

/// A custom feed (multireddit): its posts, with a shortcut to manage it.
struct MultiredditScreen: View {
    let username: String
    let name: String
    @State private var fab = FabScroll()

    var body: some View {
        let nav = app.navigator
        let me = app.session.username
        PostListView(feedKey: "m::\(username)::\(name)", fabScroll: fab)
            .navigationTitle(app.feed.multiName(username, name))
            .task { app.feed.loadMultireddits() }
            .navigationBarTitleDisplayMode(.large)
            .toolbar {
                ToolbarItemGroup(placement: .topBarTrailing) {
                    if username.lowercased() == me.lowercased() {
                        Button("Manage", systemImage: "slider.horizontal.3") { nav.push(.manageMultireddit(username: username, name: name)) }
                    } else if !me.isEmpty {
                        // Someone's public feed: make your own copy of it (Reddit's "Copy custom feed").
                        Button("Copy to your feeds", systemImage: "doc.on.doc") {
                            Task {
                                guard let e = await editFeedDialog(title: "Copy to your feeds", confirm: "Copy", name: name.replacingOccurrences(of: "_", with: " "), description: "", visibility: "private") else { return }
                                do {
                                    try await app.repository.copyMultireddit(fromPath: "/user/\(username)/m/\(name)", username: me, displayName: e.displayName)
                                    app.feed.loadMultireddits(force: true)
                                    nav.showSnackbar("Copied to your custom feeds")
                                } catch {
                                    nav.showActionError("copy the feed", error)
                                }
                            }
                        }
                    }
                    // The rest in ⋯, as a community's: the switches are menu rows, not bar buttons.
                    Menu("More", systemImage: "ellipsis") {
                        Button("Browse media", systemImage: "play.rectangle.on.rectangle") { app.feed.controller("m::\(username)::\(name)").browseMedia?() }
                        Button("Share link", systemImage: "square.and.arrow.up") { nav.share("https://www.reddit.com/user/\(username)/m/\(name)/") }
                        // Settings and the quick switches without leaving the feed (#380).
                        Section {
                            Button("Settings", systemImage: "gearshape") { app.navigator.push(.settings) }
                            QuickSwitches()
                        }
                    }
                }
            }
            // Home's floating button, as a feed like it (#493).
            .overlay(alignment: .bottomTrailing) {
                FeedFab(
                    kind: app.settings.value.homeFab, feedKey: "m::\(username)::\(name)", expanded: fab.expanded,
                    onNewPost: { nav.push(.submit()) }, onSearch: { nav.push(.search()) }
                )
            }
    }
}
