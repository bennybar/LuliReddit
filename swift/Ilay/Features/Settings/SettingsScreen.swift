import SwiftUI
import UniformTypeIdentifiers

// Left out, as PORTING.md drops them or the system's own controls replace them:
// App font, Dynamic color, Volume keys, Open Reddit app notifications in Ilay;
// Bottom bar labels and outline (the system's tab bar has neither); Save media to
// (Android's folder: on iOS media saves to the "Ilay" album). Their prefs stay untouched.

let accentSwatches: [(argb: Int, name: String)] = [
    (0xFF6750A4, "Lavender"), // default
    (0xFFEA4335, "Red"),
    (0xFFFF7043, "Orange"),
    (0xFFFFB300, "Amber"),
    (0xFF34A853, "Green"),
    (0xFF00897B, "Teal"),
    (0xFF1E88E5, "Blue"),
    (0xFF8E24AA, "Purple"),
    (0xFFD81B60, "Pink"),
]

/// Summary languages: the English name (what the AI is told) to its label. "" = the thread's own.
private let summaryLanguages: [(String, String)] = [
    ("", "Same as the thread"),
    ("English", "English"),
    ("Hebrew", "Hebrew · עברית"),
    ("Spanish", "Spanish · Español"),
    ("French", "French · Français"),
    ("German", "German · Deutsch"),
    ("Portuguese", "Portuguese · Português"),
    ("Italian", "Italian · Italiano"),
    ("Russian", "Russian · Русский"),
    ("Arabic", "Arabic · العربية"),
    ("Simplified Chinese", "Chinese · 中文"),
    ("Japanese", "Japanese · 日本語"),
    ("Hindi", "Hindi · हिन्दी"),
]

/// AI summary styles, by persisted index (`aiSummaryStyle`).
private let newPromptChoice = "\u{0}new"

private let aiModels = ["gpt-6.1-sol", "gpt-5.5", "gpt-5.4-mini", "gpt-5.4-nano"]

let navStyles: [(String, String)] = [
    ("Bottom bar", "The tab bar at the bottom"),
    ("Side bar", "The ☰ at the top of each tab opens it, or swipe in from the left edge"),
    ("Both", "The tab bar, plus the side bar (☰, or swipe in from the left edge)"),
]

private let customModel = "\0custom"

private let otherLanguage = "\u{0}other"

/// Settings → Second language: the languages Ilay can translate into (phone or service).
private let translateLanguages = [
    "ar", "bn", "de", "en", "es", "fr", "he", "hi", "id", "it", "ja", "ko", "nl", "pl", "pt", "ru", "th", "tr", "uk", "vi", "zh",
]

/// The main page's categories (#68), in groups: a section of the list, what's in it, its icon and colour.
let settingsCategories: [[(title: String, subtitle: String, icon: String, color: Color)]] = [
    [
        ("Feed", "Home tab feed, For You, sort", "newspaper.fill", .blue),
        ("Read & hidden", "Read posts, history, filters, NSFW", "eye.slash.fill", .mint),
        ("Digest", "The day's notable posts from your communities", "list.star", .cyan),
    ],
    // What things look like and how you get around, apart from what you read (#276).
    [
        ("Appearance", "Theme, text sizes, post layout", "paintpalette.fill", .indigo),
        ("Navigation", "Tab bar or side bar, top bar", "sidebar.left", .yellow),
        ("Posts & comments", "Comments, swipes, thread buttons, links", "bubble.left.and.bubble.right.fill", .green),
        ("Media", "Autoplay, NSFW blur, thumbnails", "photo.on.rectangle.angled", .pink),
    ],
    [
        ("Notifications", "Inbox alerts", "bell.badge.fill", .red),
        ("Translation", "Languages and service", "translate", .teal),
        ("AI", "Key and model, for summaries and Digest", "sparkles", .purple),
    ],
    [
        ("Data & storage", "Recently visited, cache, backup", "internaldrive.fill", .gray),
        ("Account", "Login, app lock, API usage, sign out", "person.badge.key.fill", .orange),
    ],
    [("About", "Version, what's new, licenses", "info.circle.fill", .gray)],
]

/// 2.0.108's layout (the Kotlin app's): rows built in their old sections, each moved to
/// its category and list section here. A section's own rows keep their order.
private let settingsSectionOrder = settingsCategories.flatMap { $0 }.map(\.title)
private let settingsRenamed = ["AI summaries": "AI", "Account & keys": "Account", "Power-user features": "Account"]
/// The headers of Appearance's groups, by group (`settingsMoves` places its rows).
private let appearanceGroups = ["Layout", "Colour", "Text", "Comments", "Other"]
/// What each Appearance group's Preview shows (#288); none for Other. The floating chips
/// need a live feed, so their switch is with what a preview can't show.
private let appearancePreviews: [PreviewKind?] = [.layout, .post, .post, .comments, nil]

private let settingsMoves: [String: (section: String, group: Int)] = [
    // Feed: what the Posts tab shows, and For You.
    "Keep feed for": ("Feed", 0),
    // Read & hidden: history, then hiding what you've read, then what's kept out.
    "Track history": ("Read & hidden", 0), "Save search history": ("Read & hidden", 0), "Dim read posts": ("Read & hidden", 0),
    "Hide read posts": ("Read & hidden", 1), "Also in subreddits": ("Read & hidden", 1),
    "Mark read as you scroll": ("Read & hidden", 1), "Hide opened posts in \"For You\"": ("Read & hidden", 1),
    "Content filters": ("Read & hidden", 2), "Hide posts for": ("Read & hidden", 2),
    "Hidden subreddits": ("Read & hidden", 2), "Hide NSFW posts": ("Read & hidden", 2), "Also in search": ("Read & hidden", 2), "Also in communities and custom feeds": ("Read & hidden", 2),
    // Appearance, by how much each changes a post: layout, colour,
    // text, then what the preview doesn't show (`appearanceGroups` heads each group).
    "Post display": ("Appearance", 0), "Thumbnail on the left": ("Appearance", 0), "Corner roundness": ("Appearance", 0), "Post text in feeds": ("Appearance", 0), "Gallery carousel": ("Appearance", 0),
    "Subreddit icons": ("Appearance", 0), "Post flair": ("Appearance", 0), "Poster's picture on posts": ("Appearance", 0),
    "r/ and u/ before names": ("Appearance", 0),
    "Mode": ("Appearance", 1), "Different accent in dark mode": ("Appearance", 1), "Accent color": ("Appearance", 1),
    "Font size": ("Appearance", 2), "Post titles": ("Appearance", 2), "Post text": ("Appearance", 2), "Reset text sizes": ("Appearance", 2),
    // With Comments, so its Preview (a sample thread) shows it (#349).
    "Comment body": ("Appearance", 3), "Comment corner roundness": ("Appearance", 3),
    // A looks setting, so with Comments too (#373).
    "Profile pictures in comments": ("Appearance", 3),
    // How comments look, with their sample thread (#400): were in Posts & comments.
    "Comment style": ("Appearance", 3), "Vote indicator": ("Appearance", 3), "Comment buttons only on tap": ("Appearance", 3),
    "App icon": ("Appearance", 4), "Floating filter chips": ("Appearance", 4),
    "u/ before your name in the side bar": ("Appearance", 4),
    // Navigation: the tabs and side bar, then the top bar.
    "Navigation": ("Navigation", 0), "Inbox in Profile": ("Navigation", 0), "Saved tab in Profile": ("Navigation", 0), "Explore sections": ("Navigation", 0),
    "Side bar entries": ("Navigation", 0),
    "Top bar": ("Navigation", 1), "New post in the top bar": ("Navigation", 1), "Floating button on Home": ("Navigation", 1),
    "Floating button in subreddits": ("Navigation", 1), "Hide the floating button while scrolling": ("Navigation", 1),
    // Posts & comments: opening links, then the thread's floating buttons.
    "Open reddit links in Ilay": ("Posts & comments", 1), "Safari extension: ask which app": ("Posts & comments", 1),
    "Thread buttons position": ("Posts & comments", 2), "Next comment button": ("Posts & comments", 2),
    "Hide thread buttons while scrolling": ("Posts & comments", 2), "OP's comments button": ("Posts & comments", 2),
    "Your comments button": ("Posts & comments", 2), "New comments button": ("Posts & comments", 2), "Ask about this thread button": ("Posts & comments", 2), "Reopen threads where you left off": ("Posts & comments", 2),
    // Account: API usage, then signing out last.
    "Show API usage instead of search": ("Account", 1), "API usage": ("Account", 1), "Sign out and delete keys": ("Account", 2),
]

/// Whether each key is set, and how the account signed in: read from the keychain by the screen.
struct SecureFlags: Equatable {
    var aiKey = false
    var giphyKey = false
    var azureKey = false
    var deeplKey = false
    var web = false
    /// Signed in with an API key (not the website, not browsing without an account).
    var apiKey = false
}

/// Every setting, as rows. The same structure as Kotlin's `SettingsList`: one list of
/// sections, which the screen narrows to a category or to what a search matches.
@MainActor
struct SettingsCatalog {
    let s: Settings
    var secure = SecureFlags()
    var hiddenSubs = 0
    var prompts = SettingsPrompts()

    private var ctrl: SettingsStore { app.settings }

    var entries: [SettingEntry] {
        let b = RowBuilder()
        feed(b)
        digest(b)
        appearance(b)
        postsAndComments(b)
        media(b)
        notifications(b)
        translation(b)
        aiSummaries(b)
        dataAndStorage(b)
        account(b)
        powerUser(b)
        about(b)
        // Each row to its place, then the sections in the main page's order.
        let placed = b.rows.enumerated().map { i, e -> (Int, SettingEntry) in
            let to = settingsMoves[e.title] ?? (settingsRenamed[e.section] ?? e.section, e.group)
            return (i, SettingEntry(id: e.id, section: to.section, group: to.group, title: e.title, search: e.search, content: e.content))
        }
        func rank(_ s: String) -> Int { settingsSectionOrder.firstIndex(of: s) ?? .max }
        return placed.sorted {
            (rank($0.1.section), $0.1.group, $0.0) < (rank($1.1.section), $1.1.group, $1.0)
        }.map(\.1)
    }

    /// One section's rows.
    func rows(section: String) -> [SettingEntry] { entries.filter { $0.section == section } }

    /// What a search shows: every row, in any section, whose title or subtitle contains it.
    func matching(_ query: String) -> [SettingEntry] {
        let q = query.trimmed.lowercased()
        return entries.filter { $0.search?.lowercased().contains(q) == true }
    }

    // MARK: - Feed

    private func feed(_ b: RowBuilder) {
        b.section("Feed")
        // Picked on Appearance's page, under its preview (these three move there).
        b.choice("Post display", value: s.postDisplay, options: PostDisplay.allCases.map { PickOption(value: $0, label: $0.label, icon: $0.icon) }, set: ctrl.setPostDisplay)
        // Mini cards only (#389): the thumbnail leads, and the buttons slim down, as in Sync.
        if s.postDisplay == .mini {
            b.toggle("Thumbnail on the left", "Mini cards: the picture before the title, and smaller buttons", s.miniThumbLeft, set: ctrl.setMiniThumbLeft)
        }
        // How round posts' cards and media are (#283).
        b.choice("Corner roundness", value: s.cornerRoundness,
                 options: CornerRoundness.allCases.map { PickOption(value: $0, label: $0.label) },
                 set: ctrl.setCornerRoundness)
        // How round comments' cards and Calm thread containers are, in every comment style (#331).
        b.choice("Comment corner roundness", value: s.commentCornerRoundness,
                 options: CornerRoundness.allCases.map { PickOption(value: $0, label: $0.label) },
                 set: ctrl.setCommentCornerRoundness)
        // How much of a post's text feeds show (#186).
        b.choice("Post text in feeds", "Default: the layout's 2 or 3 lines", value: s.postTextLines,
                 options: [PickOption(value: 0, label: "Default"), PickOption(value: 5, label: "5 lines"), PickOption(value: 10, label: "10 lines")],
                 set: ctrl.setPostTextLines)
        // On posts and the post page alike, and in the Layout preview (#427). Was under Media, for feeds only.
        b.toggle("Gallery carousel", "Galleries show a big image with the next ones beside it, on posts and the post page. Off: one image at a time", s.feedGalleryCarousel, set: ctrl.setFeedGalleryCarousel)
        // Icon, its first letter, or nothing (#343): Hidden drops the circle and the name moves left.
        let iconMode = s.subredditIconsHidden ? 2 : s.subredditIcons ? 0 : 1
        b.choice("Subreddit icons", iconMode == 2 ? "No icon on posts or the post page; the name moves left" : iconMode == 1 ? "The community's first letter instead of its icon" : "Each community's icon on posts",
                 value: iconMode,
                 options: [PickOption(value: 0, label: "Icon"), PickOption(value: 1, label: "Letter"), PickOption(value: 2, label: "Hidden")]) { v in
            ctrl.setSubredditIconsHidden(v == 2)
            if v != 2 { ctrl.setSubredditIcons(v == 0) }
        }
        // Post flair (#359): off drops the flair chips; the NSFW and Spoiler labels aren't flair and stay.
        b.toggle("Post flair", "The community's flair chip on posts and the post page. Off: hidden (NSFW and Spoiler labels stay)", s.postFlairs, set: ctrl.setPostFlairs)
        if !s.subredditIconsHidden {
            b.toggle("Poster's picture on posts", "A small profile picture on the community's icon. One more Reddit request per page of posts", s.postAvatars, set: ctrl.setPostAvatars)
        }
        b.toggle("r/ and u/ before names", "Show \"r/pics\" and \"u/name\" on posts, comments and lists. Off: just \"pics\" and \"name\"", s.subredditPrefix, set: ctrl.setSubredditPrefix)
        b.picker("Default sort", value: s.defaultSort, options: PostSort.allCases.map { PickOption(value: $0, label: $0.label) }, set: ctrl.setDefaultSort)
        b.toggle(
            "Home tab shows r/all", "Instead of your frontpage, which Explore's All button opens then. For You, Blend and Reddit Home don't apply.",
            s.postsTabAll, set: ctrl.setPostsTabAll
        )
        // Which feed the Posts tab shows: the same choice as the chips at its top, and
        // picking here does what tapping one does (saves it and reloads the feed). It was
        // two switches, "Home shows For You / Blend", which read like settings of the Home
        // chip and didn't reload anything.
        let homeOn = s.redditHomeAllowed
        let feedNow = homeOn && s.redditHomeFeed ? "home" : homeOn && s.forYouFeed && s.blendHome ? "blend" : s.forYouFeed ? "foryou" : "subs"
        var feedOptions = [PickOption(value: "foryou", label: "For You", subtitle: "Ranked on your phone from your subscriptions, what you engage with and more")]
        if homeOn {
            feedOptions.append(PickOption(value: "blend", label: "Blend (Beta)", subtitle: "For You, with your Reddit Home's recommendations ranked in"))
            feedOptions.append(PickOption(value: "home", label: "Reddit Home", subtitle: "Your reddit.com Home, as Reddit ranks it"))
        }
        feedOptions.append(PickOption(value: "subs", label: "Subscriptions", subtitle: "Your subscriptions, sorted \(s.defaultSort.label)"))
        b.picker(
            "Home tab feed", s.postsTabAll ? "r/all, while Home tab shows r/all is on" : nil,
            value: feedNow, options: feedOptions
        ) { pick in
            if pick == feedNow { return }
            let front = app.feed.controller("")
            switch pick {
            case "foryou": front.selectForYou()
            case "blend": front.selectBlend()
            case "home": front.selectRedditHome()
            default: front.changeSort(s.defaultSort)
            }
        }
        b.custom("forYouDiscovery", title: "For You mix", search: "For You mix familiar discover new communities") {
            ForYouMixSlider(value: s.forYouDiscovery)
        }
        b.link("Manage \"For You\" subreddits", "Review and undo muted / show-less subreddits", .manageForYou)
        let homeSubtitle = secure.web ? "Unofficial, against Reddit's terms. Shows your real reddit.com Home" : "Needs website sign-in"
        let prompts = prompts
        b.toggle(
            "Reddit Home (experimental)", homeSubtitle, s.redditHomeAllowed,
            enabled: secure.web || s.redditHomeAllowed,
            accent: homeAmber
        ) { v in
            if !v {
                app.settings.setRedditHomeAllowed(false)
                return
            }
            Task {
                if await confirmRedditHome() { app.settings.setRedditHomeAllowed(true) }
                prompts.refresh += 1
            }
        }
        if s.redditHomeAllowed {
            if s.forYouFeed && s.blendHome {
                let labels = ["Mostly Ilay", "Balanced", "Mostly Reddit"]
                let hints = [
                    "Reddit's picks get a small nudge, no reserved spots",
                    "About 1 post in 5 is from your Reddit Home",
                    "About 1 in 3 from your Reddit Home, and they count more",
                ]
                b.picker(
                    "Reddit ↔ Ilay", hints[s.blendReddit], value: s.blendReddit,
                    options: (0...2).map { PickOption(value: $0, label: labels[$0], subtitle: hints[$0]) },
                    set: ctrl.setBlendReddit
                )
            }
        }
        b.toggle("Floating filter chips", "On Home, subreddits and custom feeds, show the chips under the top bar when you scroll back up", s.floatingChips, set: ctrl.setFloatingChips)
        b.divider()
        b.picker(
            "Keep feed for", "Home / For You, then a new feed (pull down to refresh anytime)", value: s.feedKeepMinutes,
            options: [10, 30, 60, 180].map { PickOption(value: $0, label: keepLabel($0)) }, set: ctrl.setFeedKeepMinutes
        )
        b.toggle(
            "Refresh feed on open", "Home / For You: coming back to Ilay after a minute or more loads new posts, however long the feed is kept",
            s.refreshFeedOnOpen, set: ctrl.setRefreshFeedOnOpen
        )
        b.toggle("\"New posts\" button", "Back on a feed that has newer posts, offer them with a button at the top. Off: pull down to refresh instead", s.newPostsPill, set: ctrl.setNewPostsPill)
        b.toggle("Favorites on Home", "Pick your favorite communities and custom feeds from Home's title (▾) to show them right there", s.favoritesOnHome, set: ctrl.setFavoritesOnHome)
        let me = app.session.username
        if s.favoritesOnHome, !me.isEmpty {
            // What Home starts on (#559): any of your custom feeds, or a favorite community.
            let favorites = HomeFavorites.current { _ in true }
            let saved = HomeOpensWith.get(me)
            let now = shownFavorite(saved?.key, favorites, opensWith: saved)
            let choices = favorites.all.isEmpty ? [now].compactMap(\.self) : favorites.all
            b.picker(
                "Open Ilay with", favorites.all.isEmpty ? "Star a community or make a custom feed to choose it here" : nil, value: now?.key ?? "",
                options: [PickOption(value: "", label: "Home tab feed")] + choices.map { PickOption(value: $0.key, label: favoriteLabel($0)) },
                enabled: !favorites.all.isEmpty
            ) { pick in HomeOpensWith.set(me, favorites.all.first { $0.key == pick }) }
        }
        // Nothing is marked read without history, so these would hide nothing new: one that's
        // on can still be turned off.
        let needsHistory = "Needs history tracking turned on"
        b.toggle(
            "Hide read posts", s.trackHistory ? "Skip posts you've already read when your front page, For You and custom feeds load or refresh" : needsHistory,
            s.hideReadPosts, enabled: s.trackHistory || s.hideReadPosts, set: ctrl.setHideReadPosts
        )
        if s.hideReadPosts {
            b.toggle(
                "Also in subreddits", s.trackHistory ? "Hide read posts when browsing a single subreddit too" : needsHistory,
                s.hideReadInSubreddits, enabled: s.trackHistory || s.hideReadInSubreddits, set: ctrl.setHideReadInSubreddits
            )
        }
        b.toggle(
            "Mark read as you scroll", s.trackHistory ? "A post you scroll past counts as read" : needsHistory,
            s.markReadOnScroll, enabled: s.trackHistory, set: ctrl.setMarkReadOnScroll
        )
        b.toggle(
            "Hide opened posts in \"For You\"", s.trackHistory ? "Posts you've opened or marked read leave For You when it next loads. Off: they stay" : needsHistory,
            s.autoHideReadForYou, enabled: s.trackHistory || s.autoHideReadForYou, set: ctrl.setAutoHideReadForYou
        )
        b.link("Content filters", "Hide posts by keyword, domain, flair or subreddit", .contentFilters)
        b.picker(
            "Hide posts for", "Posts you hide stay out of every feed for this long", value: s.hiddenPostDays,
            options: [1, 3, 7, 30, 90].map { PickOption(value: $0, label: dayLabel($0)) }, set: ctrl.setHiddenPostDays
        )
        b.tile(
            "Hidden subreddits",
            "Hidden from your front page for 7 days" + (hiddenSubs == 0 ? " · none now" : " · \(hiddenSubs) now"),
            action: showHiddenSubsSheet
        )
    }

    // MARK: - Digest

    private func digest(_ b: RowBuilder) {
        b.section("Digest")
        b.tile("How Digest works", "What it shows, how it picks, where you'll find it") {
            Task { await showDigestExplainer(ask: false) }
        }
        let prompts = prompts
        b.toggle("Digest", "The posts that stood out today in the communities you choose", s.digestEnabled) { v in
            Task {
                await setDigestEnabled(v)
                prompts.refresh += 1
            }
        }
        if s.digestEnabled {
            b.tile("Communities", digestCommunitiesLabel(app.digest.chosen)) {
                Task { await editDigestCommunities() }
            }
            b.picker(
                "Size", value: s.digestSize,
                options: DigestSize.allCases.map { PickOption(value: $0.rawValue, label: $0.label, subtitle: $0.description) },
                set: ctrl.setDigestSize
            )
            b.picker(
                "Show Digest in", value: s.digestPlace,
                options: [
                    PickOption(value: 0, label: "Posts chip", subtitle: "A Digest chip at the top of Posts, after your feeds"),
                    PickOption(value: 1, label: "Bottom tab", subtitle: "A Digest tab after Explore; Inbox moves into Profile"),
                    PickOption(value: 2, label: "Menu only", subtitle: "In the side bar and the Profile menu"),
                ],
                set: { [s] place in
                    // No Digest tab any more: room for Inbox again, if they want it back.
                    if s.digestPlace == 1 && place != 1 && s.inboxInProfile {
                        app.settings.setDigestPlace(place)
                        Task {
                            if await confirmDialog(
                                "Bring Inbox back as a tab?",
                                "Digest no longer has a tab, so there's room for Inbox in the bottom bar again.",
                                "Bring it back", cancel: "Keep in Profile"
                            ) {
                                app.settings.setInboxInProfile(false)
                            }
                        }
                        return
                    }
                    // A fifth tab crowds the bar: Inbox moves into Profile, and they're told where it went.
                    guard place == 1 && !s.inboxInProfile else {
                        app.settings.setDigestPlace(place)
                        return
                    }
                    Task {
                        await infoDialog(
                            "Inbox moves to Profile",
                            "To keep the bottom bar uncluttered, Digest takes Inbox's place there, and Inbox moves into Profile: "
                                + "the envelope at the top of Profile opens it.\n\n"
                                + "You can bring it back as a tab in Settings › Navigation › Inbox in Profile.",
                            close: "Got it"
                        )
                        app.settings.setInboxInProfile(true)
                        app.settings.setDigestPlace(place)
                    }
                }
            )
            b.picker(
                "Swipe to mark read", value: s.digestSwipe,
                options: [
                    PickOption(value: 0, label: "Left", subtitle: "Swipe left to mark read; right keeps your own swipe"),
                    PickOption(value: 1, label: "Right", subtitle: "Swipe right to mark read; left keeps your own swipe"),
                    PickOption(value: 2, label: "Both sides", subtitle: "Either way marks read"),
                ],
                set: ctrl.setDigestSwipe
            )
            b.toggle("Show read posts", "Keep posts you've read in the digest, dimmed", s.digestShowRead, set: ctrl.setDigestShowRead)
            // Never on by itself, even with a key set for summaries (owner's rule).
            b.toggle(
                "Use AI",
                secure.aiKey ? "Your AI key picks and explains the posts. Sends titles, the start of text posts, their numbers and your top interests to your AI provider"
                    : "Needs an AI key: Settings › AI",
                s.digestAi && secure.aiKey, enabled: secure.aiKey || s.digestAi, set: ctrl.setDigestAi
            )
            if s.digestAi && secure.aiKey {
                b.picker(
                    "Use AI for", value: s.digestAiBuilds,
                    options: [
                        PickOption(value: 1, label: "The day's first build", subtitle: "And Rebuild. Refreshes go by the numbers, so they're quick"),
                        PickOption(value: 0, label: "Every build", subtitle: "Refreshes ask the AI about the new posts too (slower)"),
                    ],
                    set: ctrl.setDigestAiBuilds
                )
                b.toggle("AI picks the posts", "Off: the numbers pick, and the AI only writes", s.digestAiPick, set: ctrl.setDigestAiPick)
                b.toggle("AI explains each post", "Off: the line under a post is the numbers (\"3× a typical post\")", s.digestAiWhy, set: ctrl.setDigestAiWhy)
                b.toggle("Overview: Today in your communities", "A few sentences on what stood out today, on top of the digest", s.digestOverview, set: ctrl.setDigestOverview)
                // Its own, or as AI summaries'.
                let same = "\u{0}"
                b.picker(
                    "Digest language", value: s.digestLanguage ?? same,
                    options: [PickOption(value: same, label: "Same as AI summaries")] + summaryLanguages.map { PickOption(value: $0.0, label: $0.1) }
                ) { ctrl.setDigestLanguage($0 == same ? nil : $0) }
            }
            b.toggle(
                "Daily notification", "A reminder at the time below. iPhone builds the digest when you open it, or earlier when iOS gives Ilay background time",
                s.digestNotify
            ) { v in
                Task {
                    await setDigestNotify(v)
                    prompts.refresh += 1
                }
            }
            if s.digestNotify {
                b.custom("digestTime", title: "Time", search: "Digest time notification") {
                    DatePicker(
                        "Time",
                        selection: Binding(
                            get: { Calendar.current.date(bySettingHour: s.digestTime / 60, minute: s.digestTime % 60, second: 0, of: Date()) ?? Date() },
                            set: { d in
                                let c = Calendar.current.dateComponents([.hour, .minute], from: d)
                                app.settings.setDigestTime((c.hour ?? 8) * 60 + (c.minute ?? 0))
                                DigestNotifications.reschedule()
                            }
                        ),
                        displayedComponents: .hourAndMinute
                    )
                }
            }
            let orders = DigestOrder.allCases.filter { $0 != .ai || s.digestAi }
            let order = orders.contains(DigestOrder.of(s.digestOrder)) ? DigestOrder.of(s.digestOrder) : .notable
            b.picker(
                "Order by", value: order.rawValue,
                options: orders.map { PickOption(value: $0.rawValue, label: $0.label, subtitle: $0.description) },
                set: ctrl.setDigestOrder
            )
        }
    }

    // MARK: - Appearance

    private func appearance(_ b: RowBuilder) {
        b.section("Appearance")
        b.custom("c:Mode", title: "Mode", search: "Mode theme dark light system") {
            InlineChoice(title: "Mode", value: s.themeMode, options: ThemeMode.allCases.map { PickOption(value: $0, label: themeLabel($0)) }, set: ctrl.setThemeMode)
        }
        // #356: dark mode can have an accent of its own.
        b.toggle(
            "Different accent in dark mode",
            "Pick dark mode's accent on its own",
            s.separateDarkColors, set: ctrl.setSeparateDarkColors
        )
        // The accents in a group of their own (#375), so with the switch above on, the
        // light and dark ones read as a pair rather than more theme rows.
        b.divider()
        b.custom("accent", title: "Accent color", search: "Accent color custom colour hex") {
            AccentPicker(title: s.separateDarkColors ? "Light mode accent" : "Accent color", selected: s.seedColor, custom: s.customSeedColor, set: ctrl.setSeedColor, setCustom: ctrl.setCustomSeedColor)
        }
        if s.separateDarkColors {
            b.custom("darkAccent", title: "Dark mode accent", search: "Dark mode accent color separate different colours") {
                AccentPicker(title: "Dark mode accent", selected: s.darkSeedColor, custom: s.customSeedColor, set: ctrl.setDarkSeedColor, setCustom: ctrl.setDarkCustomSeedColor)
            }
        }
        b.divider()
        b.custom("appIcon", title: "App icon", search: "App icon home screen colour") { AppIconRow(current: AppIcon.parse(s.appIcon)) }
        b.custom("fontSize", title: "Font size", search: "Font size text \(Int((s.textScale * 100).rounded()))% of normal") {
            FontSizeRow(scale: s.textScale)
        }
        // #378: one weight for post titles on cards and the post page, or each style's own.
        b.choice("Post title weight", s.postTitleWeight == 0 ? "Bold on cards, regular on the post page" : "The same on cards and the post page",
                 value: s.postTitleWeight,
                 options: [PickOption(value: 0, label: "Style's own"), PickOption(value: 1, label: "Bold"), PickOption(value: 2, label: "Regular")],
                 set: ctrl.setPostTitleWeight)
        // #234: titles, post text and comments each on top of the app's size.
        b.custom("titleTextScale", title: "Post titles", search: "Post titles text size font bigger smaller") {
            TextScaleRow(label: "Post titles", scale: s.titleTextScale, set: ctrl.setTitleTextScale)
        }
        // #342: the post page draws its title much bigger than a card does; this sizes it on its own.
        b.custom("postPageTitleTextScale", title: "Post page title", search: "Post page title header comments view text size font bigger smaller") {
            TextScaleRow(label: "Post page title", scale: s.postPageTitleTextScale, range: 0.6...1.4, set: ctrl.setPostPageTitleTextScale)
        }
        b.custom("postTextScale", title: "Post text", search: "Post text body description text size font bigger smaller") {
            TextScaleRow(label: "Post text", scale: s.postTextScale, set: ctrl.setPostTextScale)
        }
        b.custom("commentTextScale", title: "Comment body", search: "Comment body comments text size font bigger smaller") {
            TextScaleRow(label: "Comment body", scale: s.commentTextScale, set: ctrl.setCommentTextScale)
        }
        let defaultSizes = s.textScale == 1 && s.titleTextScale == 1 && s.postTextScale == 1 && s.commentTextScale == 1 && s.postPageTitleTextScale == 1
        b.tile("Reset text sizes", defaultSizes ? "All at their normal size" : "The app's, titles', post text's and comments' back to normal") {
            ctrl.resetTextScales()
        }
        b.divider()
        b.picker(
            "Top bar", value: s.topBarMode,
            options: TopBarMode.allCases.map { PickOption(value: $0, label: $0.label, subtitle: $0.description) }, set: ctrl.setTopBarMode
        )
        if s.topBarMode == .full {
            b.toggle("New post in the top bar", "A New post button beside your profile picture", s.fullBarNewPost, set: ctrl.setFullBarNewPost)
        }
        b.picker("Floating button on Home", value: s.homeFab, options: HomeFab.allCases.map { PickOption(value: $0, label: $0.label) }, set: ctrl.setHomeFab)
        b.picker("Floating button in subreddits", value: s.subredditFab, options: HomeFab.allCases.map { PickOption(value: $0, label: $0.label) }, set: ctrl.setSubredditFab)
        b.toggle(
            "Hide the floating button while scrolling", "It slips away as you scroll down and comes back on the way up, instead of just folding",
            s.fabHideOnScroll, set: ctrl.setFabHideOnScroll
        )
        b.picker(
            "Navigation", value: min(max(s.navStyle, 0), 2),
            options: navStyles.indices.map { PickOption(value: $0, label: navStyles[$0].0, subtitle: navStyles[$0].1) }, set: ctrl.setNavStyle
        )
        if s.navStyle != 0 {
            b.link("Side bar entries", s.sideBarItems.filter(\.shown).map(\.item.label).joined(separator: ", "), .sideBarItems)
        }
        b.toggle("Inbox in Profile", "An envelope at the top of Profile opens Inbox, instead of Inbox being a tab", s.inboxInProfile, set: ctrl.setInboxInProfile)
        b.toggle("Saved tab in Profile", "Off: your saved posts and comments open only from their own page", s.savedInProfile, set: ctrl.setSavedInProfile)
        b.toggle("u/ before your name in the side bar", "Show \"u/you\" at the top of the side bar. Off: just \"you\"", s.sideBarUserPrefix, set: ctrl.setSideBarUserPrefix)
        b.link("Explore sections", s.exploreSections.filter(\.shown).map(\.section.label).joined(separator: ", "), .exploreSections)
    }

    // MARK: - Posts & comments

    private func postsAndComments(_ b: RowBuilder) {
        b.section("Posts & comments")
        b.choice("Comment style", value: s.commentStyle, options: CommentStyle.allCases.map { PickOption(value: $0, label: $0.label) }, set: ctrl.setCommentStyle)
        b.picker(
            "Default comment sort", value: s.defaultCommentSort,
            options: COMMENT_SORTS.map { PickOption(value: $0.id, label: $0.label) }, set: ctrl.setDefaultCommentSort
        )
        b.toggle("Join button on posts", "The + / ✓ at the top of a post: + joins its community, ✓ leaves it", s.postJoinButton, set: ctrl.setPostJoinButton)
        b.picker("Thread buttons position", value: s.threadFabPosition, options: ThreadFabPosition.allCases.map { PickOption(value: $0, label: $0.label) }, set: ctrl.setThreadFabPosition)
        b.toggle("Next comment button", "Jump to the next top-level comment in threads (long-press: the previous one)", s.threadJumpNext, set: ctrl.setThreadJumpNext)
        b.toggle("Hide thread buttons while scrolling", "They step aside while your finger scrolls a thread and come back when it stops", s.threadButtonsHideOnScroll, set: ctrl.setThreadButtonsHideOnScroll)
        b.toggle("Reopen threads where you left off", "A thread you read before opens at the comment you were on, with Top to go back up", s.resumeThreads, set: ctrl.setResumeThreads)
        b.toggle("OP's comments button", "Jump between comments by the original poster in threads", s.threadJumpOp, set: ctrl.setThreadJumpOp)
        b.toggle("Your comments button", "Jump between your own comments in threads", s.threadJumpMine, set: ctrl.setThreadJumpMine)
        b.toggle("New comments button", "In a thread you've read before, the \"X new\" button that steps through the comments added since", s.threadJumpNew, set: ctrl.setThreadJumpNew)
        b.toggle("Ask about this thread button", "Put questions about a thread to the AI. Shown once you've added an AI key", s.threadAsk, set: ctrl.setThreadAsk)
        b.toggle("OP and NEW badges", "Beside commenters' names: the post's author, and a dot on comments added since your last visit", s.commentBadges, set: ctrl.setCommentBadges)
        b.toggle("User flairs in comments", "A commenter's flair in that community, beside their name", s.userFlairsComments, set: ctrl.setUserFlairsComments)
        b.toggle("User flairs on posts", "The poster's flair beside their name, on post cards and the post page", s.userFlairsPosts, set: ctrl.setUserFlairsPosts)
        b.toggle("Tap a comment to collapse it", "Otherwise long-press. Comment text can't be selected while this is on", s.tapToCollapse, set: ctrl.setTapToCollapse)
        b.toggle("Collapse only the replies", "Collapsing a comment keeps its own text and hides its replies", s.collapseRepliesOnly, set: ctrl.setCollapseRepliesOnly)
        b.toggle(
            "Comment buttons only on tap",
            s.tapToCollapse ? "Vote, Reply and the rest show when you long-press a comment's name; the score stays by its time"
                : "Vote, Reply and the rest show when you tap a comment; the score stays by its time",
            s.commentButtonsOnTap, set: ctrl.setCommentButtonsOnTap
        )
        // Pictures, the initial, or nothing beside commenters' names (#364, #369).
        let pictureMode = s.commentAvatarsHidden ? 2 : s.commentAvatars ? 0 : 1
        b.choice("Profile pictures in comments",
                 pictureMode == 2 ? "Nothing beside commenters' names; the name moves left"
                     : pictureMode == 1 ? "The commenter's initial in a coloured circle instead of their picture"
                     : "Commenters' profile pictures beside their names. A few more Reddit requests per thread",
                 value: pictureMode,
                 options: [PickOption(value: 0, label: "Pictures"), PickOption(value: 1, label: "Initials"), PickOption(value: 2, label: "None")]) { v in
            ctrl.setCommentAvatarsHidden(v == 2)
            if v != 2 { ctrl.setCommentAvatars(v == 0) }
        }
        // Glow (and on the thread's post too), the edge line it replaced, or nothing (#141);
        // was "Mark what you voted on" (#400).
        let voteMark = !s.voteEdge ? 0 : s.voteGlow ? 1 : 2
        b.choice(
            "Vote indicator",
            voteMark == 1 ? "A soft glow in the vote's color on what you voted on, the post too"
                : voteMark == 2 ? "A line in the vote's color down the comment's side" : "Nothing marks what you voted on",
            value: voteMark,
            options: [PickOption(value: 1, label: "Glow"), PickOption(value: 2, label: "Edge line"), PickOption(value: 0, label: "Off")]
        ) { v in
            ctrl.setVoteEdge(v != 0)
            if v != 0 { ctrl.setVoteGlow(v == 1) }
        }
        let off = Int.min
        let collapseChoices = [off, 1, 0, -5, -10]
        b.picker(
            "Collapse low-scoring comments", value: s.collapseBelowScore ?? off,
            options: collapseChoices.map { PickOption(value: $0, label: $0 == off ? "Off" : "Below \($0) points") }
        ) { v in
            app.settings.setCollapseBelowScore(v == off ? nil : v)
        }
        // Collapsing AutoModerator and pinned bots (#202): here only, with the other collapse
        // options (it was also in Content filters, which read as a second, different switch).
        b.toggle("Collapse AutoModerator and pinned comments", "Start AutoModerator's comments, and every pinned comment (bots', mods' notes), collapsed",
                 app.contentFilters.value.collapseAutoMod, set: app.contentFilters.setCollapseAutoMod)
        b.toggle("Open threads collapsed", "Top-level comments show without their replies, each with a \"Show replies\" button", s.collapseTopLevel, set: ctrl.setCollapseTopLevel)
        b.toggle("Swipe actions", "Swipe posts and comments sideways", s.swipeActions, set: ctrl.setSwipeActions)
        if s.swipeActions {
            let subtitle = "Posts: \(s.swipePostStart.label) / \(s.swipePostEnd.label) · Comments: \(s.swipeCommentStart.label) / \(s.swipeCommentEnd.label)"
            b.custom("customizeSwipes", title: "Customize swipes", search: "Customize swipes \(subtitle)") {
                NavigationLink {
                    SwipeSettingsPage()
                } label: {
                    SettingLabel(title: "Customize swipes", subtitle: subtitle)
                }
            }
        }
        b.toggle("Open links inside the app", "Web links open in an in-app browser tab instead of your browser app", s.inAppBrowser, set: ctrl.setInAppBrowser)
    }

    // MARK: - Media

    private func media(_ b: RowBuilder) {
        b.section("Media")
        // Off, on Wi-Fi only, or always: the old switch plus the network (Reddit feedback).
        let autoplay = AutoplayMode(media: s.autoplayMedia, wifiOnly: s.autoplayWifiOnly)
        // What it does now, as Android's: nothing to say when it's off.
        let muted = s.autoplaySound ? "" : " muted"
        let autoplayNote: String? = autoplay == .off ? nil : autoplay == .wifi ? "On Wi-Fi only: play videos\(muted) as you scroll the feed" : "Play videos\(muted) as you scroll the feed"
        b.picker("Autoplay videos", autoplayNote,
                 value: autoplay,
                 options: AutoplayMode.allCases.map { PickOption(value: $0, label: $0.label) }, set: ctrl.setAutoplayMode)
        if s.autoplayMedia {
            b.toggle("Autoplay with sound", "Feed videos start with sound; tap the speaker to mute one", s.autoplaySound, set: ctrl.setAutoplaySound)
        }
        b.toggle("Open videos muted", "Full-screen videos start muted; tap the speaker for sound", s.viewerMuted, set: ctrl.setViewerMuted)
        b.toggle("Open videos without controls", "Full-screen videos open showing just the video; tap it for the controls", s.viewerControlsHidden, set: ctrl.setViewerControlsHidden)
        b.toggle("Loop videos", "Full-screen videos start over at the end. Off: they stop, with a replay button. GIFs always loop", s.loopVideos, set: ctrl.setLoopVideos)
        b.toggle("Blur NSFW media", "Tap to reveal blurred images", s.blurNsfw, set: ctrl.setBlurNsfw)
        if s.blurNsfw {
            b.toggle("Also in NSFW communities", "Off: media isn't blurred while you're in a community marked NSFW", s.blurNsfwInCommunities, set: ctrl.setBlurNsfwInCommunities)
        }
        // Content filters' switch, here too: beside the blur is where people look for it (#94).
        b.toggle("Hide NSFW posts", "Remove them from feeds instead of blurring", app.contentFilters.value.hideNsfw, set: app.contentFilters.setHideNsfw)
        if app.contentFilters.value.hideNsfw {
            b.toggle("Also in search", "Hide NSFW posts and communities from search results too", app.contentFilters.value.hideNsfwInSearch, set: app.contentFilters.setHideNsfwInSearch)
            b.toggle("Also in communities and custom feeds", "Hide NSFW posts on a community's or custom feed's own page too. Off: only in Home's feeds", app.contentFilters.value.hideNsfwInCommunities, set: app.contentFilters.setHideNsfwInCommunities)
        }
        b.toggle("Data-saver thumbnails", "Load smaller preview images in feeds (faster, less data)", s.midResThumbnails, set: ctrl.setMidResThumbnails)
    }

    // MARK: - Notifications

    private func notifications(_ b: RowBuilder) {
        b.section("Notifications")
        let prompts = prompts
        b.toggle(
            "Inbox notifications",
            "Check for replies & messages in the background and notify you. Ilay checks Reddit itself, as often as iOS allows.",
            s.notifyInbox
        ) { v in
            Task {
                await toggleInboxNotifications(v)
                prompts.refresh += 1
            }
        }
        // How often (#188): less often saves battery and Reddit requests.
        if s.notifyInbox {
            // iOS picks the moment: the interval is only the soonest it may be.
            b.picker("Check at most every", "When iOS allows", value: s.inboxCheckMinutes,
                     options: [15, 30, 60, 180, 360].map { PickOption(value: $0, label: InboxNotifications.intervalLabel($0)) }) { v in
                app.settings.setInboxCheckMinutes(v)
                InboxNotifications.registerPolling()
            }
        }
        // Through the owner's own Cloudflare Worker (`InstantPush`), set up by its link.
        let push = InstantPush.shared
        if push.connected {
            // The Worker follows the switch above (`InstantPush.sync`).
            b.tile("Instant notifications", s.notifyInbox ? "On: your Cloudflare Worker checks Reddit every minute · Tap to turn off" : "Paused: Inbox notifications are off") {
                Task {
                    let off = await Overlays.alert("Turn off instant notifications?", message: "Ilay's background checks notify you again, as often as iOS allows.",
                                                   buttons: [(title: "Cancel", role: .cancel, value: false), (title: "Turn off", role: .destructive, value: true)])
                    if off == true { await push.disconnect() }
                }
            }
            // Reddit's own notifications (the bell's list), website sign-in only.
            for kind in InstantPush.RedditKind.allCases {
                b.toggle("Reddit: \(kind.label)", kind == .upvotes ? "Reddit's own notifications too, checked every 5 minutes (website sign-in)" : nil,
                         push.redditKinds.contains(kind.rawValue)) { push.setRedditKind(kind, $0) }
            }
        } else if let error = push.lastError {
            b.info("Instant notifications", "Couldn't connect: \(error)")
        }
        b.link("Notification activity", "What Ilay notified you about, what it couldn't, and why · Check now", .notificationActivity)
    }

    // MARK: - Translation

    private func translation(_ b: RowBuilder) {
        b.section("Translation")
        // A code typed before (pt-BR, yue…) stays in the list.
        let codes = (translateLanguages + [s.translateSecondLanguage].filter { !$0.isEmpty }).uniqued().filter { $0 != Translate.primary }
        let languages = codes
            .map { PickOption(value: $0, label: Translate.languageName($0), subtitle: translateLanguages.contains($0) ? nil : $0) }
            .sorted { $0.label < $1.label }
        let prompts = prompts
        b.picker(
            "Second language",
            s.translateSecondLanguage.isEmpty ? "Off: Translate offers your phone's language only" : "Translate also offers \(Translate.languageName(s.translateSecondLanguage))",
            value: s.translateSecondLanguage,
            options: [PickOption(value: "", label: "Off")] + languages
                + [PickOption(value: otherLanguage, label: "Other…", subtitle: "Type a language code, e.g. pt-BR, yue, zh-Hant")]
        ) { picked in
            guard picked == otherLanguage else { return ctrl.setTranslateSecondLanguage(picked) }
            prompts.ask(TextPrompt(
                title: "Language code",
                hint: "e.g. pt-BR",
                note: "A language code (ISO 639), with a region or script if you want one: pt-BR, es-MX, zh-Hant, yue."
            ) { r in
                guard case let .save(text) = r else { return }
                guard let code = Translate.normalizeLanguageCode(text) else {
                    return app.navigator.showSnackbar("\"\(text.trimmed)\" isn't a language code. Try one like pt-BR or yue.")
                }
                if code == Translate.primary { return app.navigator.showSnackbar("That's your phone's language: Translate always offers it.") }
                app.settings.setTranslateSecondLanguage(code)
                // The phone translates only its own list of languages: the rest go to the translation service.
                Task {
                    if await Translate.phoneCanTranslateInto(code) { return }
                    let name = Translate.languageName(code)
                    app.navigator.showSnackbar(await Translate.serviceReady()
                        ? "Your phone can't translate into \(name): your translation service will."
                        : "Your phone can't translate into \(name). Set up a translation service below for it.")
                }
            }, initial: translateLanguages.contains(s.translateSecondLanguage) ? "" : s.translateSecondLanguage)
        }
        b.toggle("Auto-translate posts", "Posts in another language open translated", s.autoTranslate, set: ctrl.setAutoTranslate)
        b.toggle("Auto-translate titles in feeds", "Titles in another language, as they come on screen. What your phone can't translate goes to your translation service, which may charge for it",
                 s.autoTranslateTitles, set: ctrl.setAutoTranslateTitles)
        if s.autoTranslate || s.autoTranslateTitles, !s.translateSecondLanguage.isEmpty, !Translate.sameLanguage(s.translateSecondLanguage, Translate.primary) {
            b.picker("Auto-translate into", value: s.autoTranslateSecond, options: [
                PickOption(value: false, label: Translate.languageName(Translate.primary), subtitle: "Your phone's language"),
                PickOption(value: true, label: Translate.languageName(s.translateSecondLanguage), subtitle: "Your second language"),
            ], set: ctrl.setAutoTranslateSecond)
        }
        b.picker(
            "Translation service", "For languages your phone can't translate", value: s.translateService,
            options: [
                // Whatever AI summaries use: OpenAI, or any OpenAI-compatible base URL (#299).
                PickOption(
                    value: "openai", label: "Your AI service",
                    subtitle: "Your AI summaries key and base URL: OpenAI, or an OpenAI-compatible one like Grok, Groq or Gemini; each translation costs a little"
                ),
                PickOption(value: "azure", label: "Azure Translator", subtitle: "Your Azure key; 2 million characters a month free"),
                PickOption(value: "deepl", label: "DeepL", subtitle: "Your DeepL API key"),
            ],
            set: ctrl.setTranslateService
        )
        // Its key is the AI summaries' one, on the AI page: a way there, as Azure and DeepL have
        // their key here (r/IlayFR: "the 1st one is ticked but there is no set up option").
        if s.translateService == "openai" {
            b.tile("AI key", secure.aiKey ? "Set · change it in Settings › AI" : "Add your AI key in Settings › AI to translate with it") {
                app.navigator.push(.settingsSection(title: "AI"))
            }
        }
        if s.translateService == "azure" {
            b.tile("Azure Translator key", secure.azureKey ? "Key set — tap to change or remove" : "Add your Translator resource's key") {
                prompts.ask(TextPrompt(
                    title: "Azure Translator key",
                    note: "Stored securely on this device (never in backups). Translations send the text to Microsoft.",
                    secret: true,
                    removable: secure.azureKey
                ) { r in
                    Task {
                        switch r {
                        case .remove: await app.secureStore.saveAzureTranslatorKey(nil)
                        case let .save(text): if !text.isBlank, await !app.secureStore.saveAzureTranslatorKey(text.trimmed) { app.navigator.showSnackbar("Couldn't save the key on this device. Try again.") }
                        }
                        prompts.refresh += 1
                    }
                })
            }
            b.tile("Azure region", s.azureRegion.nilIfEmpty ?? "Global") {
                prompts.ask(TextPrompt(
                    title: "Azure region",
                    hint: "e.g. westeurope",
                    note: "Your Translator resource's location. Leave empty for a global resource."
                ) { r in
                    if case let .save(text) = r { app.settings.setAzureRegion(text.trimmed) }
                }, initial: s.azureRegion)
            }
        }
        if s.translateService == "deepl" {
            b.tile("DeepL key", secure.deeplKey ? "Key set — tap to change or remove" : "Add your DeepL API key (deepl.com › API)") {
                prompts.ask(TextPrompt(
                    title: "DeepL key",
                    note: "Stored securely on this device (never in backups). Translations send the text to DeepL.",
                    secret: true,
                    removable: secure.deeplKey
                ) { r in
                    Task {
                        switch r {
                        case .remove: await app.secureStore.saveDeeplKey(nil)
                        case let .save(text): if !text.isBlank, await !app.secureStore.saveDeeplKey(text.trimmed) { app.navigator.showSnackbar("Couldn't save the key on this device. Try again.") }
                        }
                        prompts.refresh += 1
                    }
                })
            }
        }
        // Translations already made: reopened threads show them at once, without asking the service again.
        b.custom("clearTranslations", title: "Clear translation cache", search: "Clear translation cache saved translations") { ClearTranslationCacheRow() }
    }

    // MARK: - AI summaries

    private func aiSummaries(_ b: RowBuilder) {
        b.section("AI summaries")
        let prompts = prompts
        // With a custom endpoint the key is that provider's (Groq, OpenRouter, a LiteLLM key…).
        let keyLabel = s.aiUseCustomUrl ? "API key" : "OpenAI API key"
        b.tile(keyLabel, secure.aiKey ? "Key set — tap to change or remove" : "Add a key to enable thread summaries") {
            prompts.ask(TextPrompt(
                title: keyLabel,
                hint: s.aiUseCustomUrl ? "Your provider's API key" : "sk-…",
                note: "Stored securely on this device (never in backups). Summaries send the thread text to your AI endpoint.",
                secret: true,
                removable: secure.aiKey
            ) { r in
                Task {
                    switch r {
                    case .remove: await app.secureStore.saveOpenaiKey(nil)
                    case let .save(text): if !text.isBlank, await !app.secureStore.saveOpenaiKey(text.trimmed) { app.navigator.showSnackbar("Couldn't save the key on this device. Try again.") }
                    }
                    prompts.refresh += 1
                }
            })
        }
        // The presets are OpenAI's; any other provider's model is typed in.
        let current = s.aiModel
        let presets = (aiModels + (aiModels.contains(current) ? [] : [current])).map { PickOption(value: $0, label: $0) }
        b.picker(
            "Model", value: current,
            options: presets + [PickOption(value: customModel, label: "Custom model…", subtitle: "Type your provider's model ID")],
            enabled: secure.aiKey
        ) { picked in
            if picked != customModel {
                app.settings.setAiModel(picked)
                return
            }
            prompts.ask(TextPrompt(
                title: "Model ID",
                hint: "e.g. llama-3.3-70b-versatile",
                note: "Exactly as your provider names it."
            ) { r in
                if case let .save(text) = r, !text.isBlank { app.settings.setAiModel(text.trimmed) }
            }, initial: current)
        }
        // The built-in styles, your own prompts, and "New prompt…" (a custom style written there).
        let style = SummaryPrompts.resolve(styleIndex: s.aiSummaryStyle, selectedId: s.aiSummaryPrompt, prompts: s.aiPrompts)
        b.picker(
            "Summary style", value: style.id,
            options: SummaryPrompts.builtIns.map { PickOption(value: $0.id, label: $0.name) }
                + s.aiPrompts.map { PickOption(value: $0.id, label: $0.name, subtitle: "Your prompt") }
                + [PickOption(value: newPromptChoice, label: "New prompt…", subtitle: "Write your own instructions")],
            enabled: secure.aiKey
        ) { picked in
            if picked == newPromptChoice {
                showNewPrompt()
            } else if picked.hasPrefix(SummaryPrompt.builtInPrefix) {
                ctrl.setAiSummaryStyle(Int(picked.dropFirst(SummaryPrompt.builtInPrefix.count)) ?? 1)
            } else {
                ctrl.setAiSummaryPrompt(picked)
            }
        }
        // Your own summary prompts (and copies of the built-in ones), kept in backups.
        b.tile(
            "My prompts",
            s.aiPrompts.isEmpty ? "Write your own summary styles, or copy and change a built-in one"
                : "\(s.aiPrompts.count) prompt\(s.aiPrompts.count == 1 ? "" : "s") · add, edit or delete",
            enabled: secure.aiKey
        ) { showMyPrompts() }
        // A language chosen on another build stays selectable.
        let languages = summaryLanguages.contains { $0.0 == s.aiSummaryLanguage } ? summaryLanguages : summaryLanguages + [(s.aiSummaryLanguage, s.aiSummaryLanguage)]
        b.picker(
            "Summary language", value: s.aiSummaryLanguage,
            options: languages.map { PickOption(value: $0.0, label: $0.1) },
            enabled: secure.aiKey, set: ctrl.setAiSummaryLanguage
        )
        func tokens(_ chars: Int) -> Int { Int((Double(chars) / 4000).rounded()) }
        b.picker(
            "Max thread size", "~\(tokens(s.aiMaxChars))k tokens", value: s.aiMaxChars,
            options: [50_000, 100_000, 200_000, 400_000].map { PickOption(value: $0, label: "\($0 / 1000)k characters", subtitle: "~\(tokens($0))k tokens") },
            enabled: secure.aiKey, set: ctrl.setAiMaxChars
        )
        b.toggle("Custom API base URL", "Advanced — use an OpenAI-compatible endpoint (e.g. Groq, OpenRouter, LiteLLM)", s.aiUseCustomUrl, set: ctrl.setAiUseCustomUrl)
        if s.aiUseCustomUrl {
            b.tile("API base URL", s.aiBaseUrl) {
                prompts.ask(TextPrompt(
                    title: "API base URL",
                    hint: "https://api.groq.com/openai/v1",
                    note: "With or without /v1, as your provider shows it. Then set the Model to one of theirs.",
                    keyboard: .URL
                ) { r in
                    if case let .save(text) = r, !text.isBlank { app.settings.setAiBaseUrl(text.trimmed) }
                }, initial: s.aiBaseUrl)
            }
        }
    }

    // MARK: - Data & storage

    private func dataAndStorage(_ b: RowBuilder) {
        b.section("Data & storage")
        b.toggle("Track history", s.dimRead ? "Remember and dim viewed posts (local only)" : "Remember viewed posts (local only)", s.trackHistory, set: ctrl.setTrackHistory)
        if s.trackHistory {
            b.toggle("Save search history", "Keep your recent searches in Search (local only)", s.saveSearchHistory, set: ctrl.setSaveSearchHistory)
            b.picker(
                "Dim read posts", s.readDim == .text ? "Titles and text fade, images stay bright" : s.readDim == .off ? "Read posts look like new ones" : nil, value: s.readDim,
                options: [
                    PickOption(value: ReadDim.card, label: "Whole card"), PickOption(value: ReadDim.text, label: "Text only", subtitle: "Images and videos stay bright"),
                    PickOption(value: ReadDim.off, label: "Off", subtitle: "History is still kept"),
                ],
                set: ctrl.setReadDim
            )
        }
        b.toggle(
            "Recently visited", "List the subreddits you opened last on Explore and in the side bar",
            s.showRecentlyVisited, set: ctrl.setShowRecentlyVisited
        )
        if s.showRecentlyVisited && s.trackHistory {
            // Like Sync for Reddit's: the subreddits you open most stay on top (#92).
            b.picker(
                "Recently visited order", value: s.recentSubsByVisits,
                options: [PickOption(value: false, label: "Most recent first"), PickOption(value: true, label: "Most visited first", subtitle: "The subreddits you open most stay on top")],
                set: ctrl.setRecentSubsByVisits
            )
            // How many it lists (#334): it remembers up to 100.
            b.picker(
                "Recently visited shown", value: s.recentSubsShown,
                options: [3, 5, 10, 15, 20, 0].map { PickOption(value: $0, label: $0 == 0 ? "All" : "\($0)") },
                set: ctrl.setRecentSubsShown
            )
        }
        b.toggle("Offline cache", "Show the last loaded content when offline", s.offlineCache, set: ctrl.setOfflineCache)
        b.toggle("Cache subscriptions", "Keep your subreddit list in memory to speed up \"For You\"", s.subsCacheEnabled, set: ctrl.setSubsCacheEnabled)
        b.picker(
            "Subscriptions cache time", value: s.subsCacheMinutes,
            options: [5, 10, 30, 60].map { PickOption(value: $0, label: "\($0) minutes") }, enabled: s.subsCacheEnabled, set: ctrl.setSubsCacheMinutes
        )
        b.picker(
            "Image cache size", "After restarting Ilay", value: s.imageCacheMb,
            options: [256, 512, 1024, 2048].map { PickOption(value: $0, label: "\($0) MB") }, set: ctrl.setImageCacheMb
        )
        b.custom("clearCache", title: "Clear cache", search: "Clear cache saved pages, images and videos") { ClearCacheRow() }
        let prompts = prompts
        b.tile("Back up data", "Export settings, For You model & history (no login/keys)") {
            prompts.exporting = BackupDocument(text: Backup.export(app.prefs))
        }
        b.tile("Restore data", "Import a backup file") { prompts.importing = true }
    }

    // MARK: - Account & keys

    private func account(_ b: RowBuilder) {
        b.section("Account & keys")
        let web = secure.web
        b.tile("Login method", web ? "Website session (no API key) — unofficial" : "Reddit API key: Reddit is ending these in 2027") {
            Task { await showLoginMethodInfo(web) }
        }
        if secure.apiKey {
            b.tile("Switch to website sign-in", "Reddit is ending API keys: from January 12, 2027, fully in March 2027. Your settings and history stay.") {
                ApiKeyNotice.switchToWebsite()
            }
        }
        if web {
            b.link(
                "Reddit account settings", "Reddit's own settings: Home recommendations, notifications, muted communities",
                .redditWeb(url: RedditWeb.settings, title: "Reddit settings")
            )
        }
        let canLock = AppLock.shared.available
        b.toggle(
            "App lock",
            canLock ? "Face ID, Touch ID or your passcode to open Ilay, and again after a minute away" : "Set a passcode on your iPhone first",
            s.appLock, enabled: canLock || s.appLock,
            // Turning it on asks once: it shows that unlocking works here.
            set: { on in
                Task {
                    if on, await !AppLock.shared.authenticate("Turn on App lock") { return }
                    app.settings.setAppLock(on)
                }
            }
        )
        let prompts = prompts
        let giphySet = secure.giphyKey
        b.tile("Giphy API key", giphySet ? "Key set — tap to change or remove" : "Optional — enables the GIF picker") {
            prompts.ask(TextPrompt(
                title: "Giphy API key",
                note: "Stored securely on this device (never in backups).",
                secret: true,
                removable: giphySet
            ) { r in
                Task {
                    switch r {
                    case .remove: await app.secureStore.saveGiphyKey(nil)
                    case let .save(text): if !text.isBlank, await !app.secureStore.saveGiphyKey(text.trimmed) { app.navigator.showSnackbar("Couldn't save the key on this device. Try again.") }
                    }
                    prompts.refresh += 1
                }
            })
        }
        b.tile("Sign out and delete keys", "Signs you out of every account and deletes your saved keys and the instant notifications connection. History and settings stay", titleColor: .red) {
            Task {
                if await confirmDialog(
                    "Sign out and delete keys?",
                    "This signs you out of every account on this device and deletes your saved keys (AI, Giphy, Azure, DeepL, a Reddit client ID) and the instant notifications connection. Your history and settings stay. You'll need to sign in and add the keys again.",
                    "Sign out",
                    destructive: true
                ) {
                    // Before its address and key are wiped: the Worker stops checking with this sign-in.
                    await InstantPush.shared.disconnect()
                    await app.secureStore.clearAll()
                    await app.client.clearCache()
                    await app.session.logout()
                }
            }
        }
    }

    // MARK: - Power-user

    private func powerUser(_ b: RowBuilder) {
        b.section("Power-user features")
        // Only the Full bar has a search bar to replace.
        if s.topBarMode == .full {
            b.toggle("Show API usage instead of search", "Replace the search bar on the Posts screen with your live Reddit API rate-limit usage", s.showApiUsage, set: ctrl.setShowApiUsage)
        }
        b.custom("rateLimit", title: "API usage", search: "API usage") { RateLimitTile() }
    }

    // MARK: - About

    private func about(_ b: RowBuilder) {
        b.section("About")
        b.link("What's new", "Ilay \(RedditConstants.appVersion) · what changed in each release", .whatsNew)
        b.toggle("Send anonymous usage stats and crash reports", "Screens used, load times, errors and crashes, to Ilay's own server. Never your account or what you read", s.analytics, set: ctrl.setAnalytics)
        b.info("Open reddit links in Ilay", "Use Share on a reddit link in another app and pick Ilay: it opens the link, or summarizes a post. In Safari, turn on the Ilay extension (Settings → Apps → Safari → Extensions) and allow it on all websites: Reddit links then open here.")
        b.toggle("Safari extension: ask which app", "On a Reddit link, choose Ilay or the Reddit app each time", s.safariAsk, set: ctrl.setSafariAsk)
        let inSub = app.repository.loadedSubscriptions?.contains { $0.name.caseInsensitiveCompare(ilaySubreddit) == .orderedSame } == true
        b.tile("r/\(ilaySubreddit)", inSub ? "Ilay's subreddit: news, help and ideas. You're in" : "Ilay's subreddit: news, help and ideas. Tap to join") {
            Task { await joinIlaySubreddit() }
        }
        b.link("Content & conduct policy", nil, .policy)
        b.tile("Open-source licenses", "swift-markdown, swift-cmark") {
            Task {
                await infoDialog(
                    "Licenses",
                    "swift-markdown\nCopyright Apple Inc. and the Swift project authors. Apache License 2.0.\n\n"
                        + "swift-cmark (cmark-gfm)\nCopyright John MacFarlane, GitHub. BSD 2-Clause License."
                )
            }
        }
        b.custom("version", title: "Version", search: "Version \(RedditConstants.appVersion)") {
            LabeledContent("Version", value: RedditConstants.appVersion)
        }
    }
}

// MARK: - Rows

/// Adds rows to the list, each from what it shows and what it does.
@MainActor
private final class RowBuilder {
    private(set) var rows: [SettingEntry] = []
    private var section = ""
    private var group = 0

    func section(_ title: String) {
        section = title
        group = 0
    }

    func divider() { group += 1 }

    func custom<V: View>(_ id: String, title: String, search: String?, @ViewBuilder content: () -> V) {
        rows.append(SettingEntry(id: id, section: section, group: group, title: title, search: search, content: AnyView(content())))
    }

    /// A row that does something when tapped.
    func tile(_ title: String, _ subtitle: String? = nil, titleColor: Color? = nil, enabled: Bool = true, action: @escaping () -> Void) {
        custom("t:\(title)", title: title, search: "\(title) \(subtitle ?? "")") {
            Button(action: action) {
                SettingLabel(title: title, subtitle: subtitle, titleColor: titleColor)
            }
            .disabled(!enabled)
        }
    }

    /// A row that only informs.
    func info(_ title: String, _ subtitle: String) {
        custom("i:\(title)", title: title, search: "\(title) \(subtitle)") {
            SettingLabel(title: title, subtitle: subtitle)
        }
    }

    /// A row that opens a screen.
    func link(_ title: String, _ subtitle: String?, _ route: Route) {
        custom("l:\(title)", title: title, search: "\(title) \(subtitle ?? "")") {
            NavigationLink(value: route) {
                SettingLabel(title: title, subtitle: subtitle)
            }
        }
    }

    func toggle(_ title: String, _ subtitle: String?, _ isOn: Bool, enabled: Bool = true, accent: Color? = nil, set: @escaping (Bool) -> Void) {
        custom("s:\(title)", title: title, search: "\(title) \(subtitle ?? "")") {
            Toggle(isOn: Binding(get: { isOn }, set: set)) {
                SettingLabel(title: title, subtitle: subtitle, titleColor: accent)
            }
            .tint(accent ?? IlayTheme.accent)
            .disabled(!enabled)
        }
    }

    /// A choice made on the page itself (Appearance, under its preview): segmented for up
    /// to four short options, else a scrolling row of chips. Picking doesn't leave the page.
    func choice<T: Hashable>(_ title: String, _ subtitle: String? = nil, value: T, options: [PickOption<T>], set: @escaping (T) -> Void) {
        let current = options.first { $0.value == value }?.label ?? ""
        custom("c:\(title)", title: title, search: "\(title) \(subtitle ?? "") \(current) \(options.map(\.label).joined(separator: " "))") {
            InlineChoice(title: title, subtitle: subtitle, value: value, options: options, set: set)
        }
    }

    /// A choice on its own page; the current one shows at the row's end.
    func picker<T: Hashable>(_ title: String, _ subtitle: String? = nil, value: T, options: [PickOption<T>], enabled: Bool = true, set: @escaping (T) -> Void) {
        let current = options.first { $0.value == value }?.label ?? ""
        custom("p:\(title)", title: title, search: "\(title) \(subtitle ?? "") \(current)") {
            Picker(selection: Binding(get: { value }, set: set)) {
                ForEach(options, id: \.value) { option in
                    OptionLabel(option: option).tag(option.value)
                }
            } label: {
                SettingLabel(title: title, subtitle: subtitle)
            } currentValueLabel: {
                // Just its name: the row has no room for an option's explanation.
                Text(current)
            }
            .pickerStyle(.navigationLink)
            .disabled(!enabled)
        }
    }
}

private struct OptionLabel<T: Hashable>: View {
    let option: PickOption<T>

    var body: some View {
        if let icon = option.icon {
            Label(option.label, systemImage: icon)
        } else if let subtitle = option.subtitle {
            VStack(alignment: .leading, spacing: 2) {
                Text(option.label)
                Text(subtitle).font(.footnote).foregroundStyle(.secondary)
            }
        } else {
            Text(option.label)
        }
    }
}

/// Amber for Reddit Home's caution (readable on light and dark surfaces).
let homeAmber = Color(uiColor: UIColor { traits in
    traits.userInterfaceStyle == .dark
        ? UIColor(red: 1, green: 0xC9 / 255, blue: 0x4D / 255, alpha: 1)
        : UIColor(red: 0x9A / 255, green: 0x67 / 255, blue: 0, alpha: 1)
})

private struct AccentPicker: View {
    var title = "Accent color"
    let selected: Int
    /// The last colour picked with the system's picker (#84), kept as a swatch after the presets.
    let custom: Int?
    /// Light mode's (or both modes') accent, or dark mode's own (#356).
    let set: (Int) -> Void
    let setCustom: (Int) -> Void

    var body: some View {
        // Any colour (#84): the last one picked, or the accent when it's none of the presets.
        let presets = accentSwatches.map(\.argb)
        let custom = [self.custom, selected].compactMap { $0 }.first { !presets.contains($0) }
        VStack(alignment: .leading, spacing: 10) {
            Text(title)
            LazyVGrid(columns: [GridItem(.adaptive(minimum: 40), spacing: 10)], spacing: 10) {
                ForEach(accentSwatches + (custom.map { [(argb: $0, name: "Custom colour")] } ?? []), id: \.argb) { swatch in
                    Button {
                        set(swatch.argb)
                    } label: {
                        Circle()
                            .fill(Color(argb: swatch.argb))
                            .frame(width: 40, height: 40)
                            .overlay {
                                if selected == swatch.argb {
                                    // Black on a bright swatch (Amber, Orange), where white can't be read.
                                    Image(systemName: "checkmark").fontWeight(.bold)
                                        .foregroundStyle(Color(uiColor: IlayTheme.on(UIColor(Color(argb: swatch.argb)))))
                                }
                            }
                    }
                    .buttonStyle(.plain)
                    .accessibilityLabel(swatch.name)
                    .accessibilityAddTraits(selected == swatch.argb ? .isSelected : [])
                }
                // The system's picker, with its own hex field: Android's Custom colour dialog and "Hex colour".
                ColorPicker("Custom colour", selection: Binding(
                    get: { Color(argb: custom ?? selected) },
                    set: { setCustom($0.argb) }
                ), supportsOpacity: false)
                .labelsHidden()
            }
        }
        .padding(.vertical, 4)
    }
}

private struct AppIconRow: View {
    let current: AppIcon

    var body: some View {
        Picker(selection: Binding(get: { current }, set: { picked in
            if picked == current { return }
            app.settings.setAppIcon(picked.key)
            // iOS confirms the change with its own alert.
            AppIcon.apply(picked)
        })) {
            ForEach(AppIcon.allCases) { icon in
                Label {
                    Text(icon.label)
                } icon: {
                    AppIconPreview(icon: icon, size: 40)
                }
                .tag(icon)
            }
        } label: {
            Label {
                Text("App icon")
            } icon: {
                AppIconPreview(icon: current, size: 24)
            }
        } currentValueLabel: {
            Text(current.label)
        }
        .pickerStyle(.navigationLink)
    }
}

private struct FontSizeRow: View {
    let scale: Double
    /// While dragging: only the preview follows, so the list doesn't move under the finger.
    @State private var dragging: Double?

    var body: some View {
        let shown = dragging ?? scale
        VStack(alignment: .leading, spacing: 6) {
            LabeledContent("Font size", value: "\(Int((shown * 100).rounded()))% of normal")
            // One stop per size there is: text snaps to Dynamic Type steps (`typeRange`), so
            // 5% stops up to 140% gave 13 positions for 6 sizes. 85% reads as 90%, 125% and up as 130%.
            Slider(
                value: Binding(get: { shown }, set: { dragging = ($0 * 10).rounded() / 10 }),
                in: 0.8...1.3,
                step: 0.1,
                onEditingChanged: { editing in
                    if !editing, let dragging {
                        app.settings.setTextScale(dragging)
                        self.dragging = nil
                    }
                },
                minimumValueLabel: Text("A").font(.system(size: 13)),
                maximumValueLabel: Text("A").font(.system(size: 22)),
                label: { Text("Font size") }
            )
            Text("The quick brown fox jumps over the lazy dog.")
                .font(.subheadline)
                .dynamicTypeSize(IlayTheme.typeRange(shown))
        }
        .padding(.vertical, 4)
    }
}

/// For You's Familiar ↔ Discover mix: how often posts from communities you don't follow come up.
private struct ForYouMixSlider: View {
    let value: Int
    @State private var dragging: Double?

    var body: some View {
        let shown = dragging ?? Double(value)
        VStack(alignment: .leading, spacing: 6) {
            SettingLabel(title: "For You mix", subtitle: {
                switch Int(shown.rounded()) {
                case -2: return "Almost only your communities"
                case -1: return "Mostly your communities"
                case 1: return "More from communities you don't follow"
                case 2: return "Lots of new communities"
                default: return "Balanced: adapts to what you open (next refresh)"
                }
            }())
            // Filled from the centre: 0 is Balanced, so the fill shows which way and how far the mix leans.
            Slider(
                value: Binding(get: { shown }, set: { dragging = $0 }),
                in: -2...2,
                step: 1,
                neutralValue: 0,
                label: { Text("For You mix") },
                onEditingChanged: { editing in
                    if !editing, let dragging {
                        app.settings.setForYouDiscovery(Int(dragging.rounded()))
                        self.dragging = nil
                    }
                }
            )
            HStack {
                Text("Familiar")
                Spacer()
                Text("Discover")
            }
            .font(.caption)
            .foregroundStyle(.secondary)
        }
        .padding(.vertical, 4)
    }
}

private struct ClearCacheRow: View {
    // What Ilay keeps in its cache folder: saved pages, images, videos.
    @State private var bytes: Int?

    private static func cacheSize() async -> Int {
        await Task.detached(priority: .utility) {
            let walker = FileManager.default.enumerator(at: FileLocations.caches, includingPropertiesForKeys: [.fileSizeKey, .isRegularFileKey])
            var total = 0
            while let file = walker?.nextObject() as? URL {
                let values = try? file.resourceValues(forKeys: [.fileSizeKey, .isRegularFileKey])
                if values?.isRegularFile == true { total += values?.fileSize ?? 0 }
            }
            return total
        }.value
    }

    var body: some View {
        Button {
            Task {
                await app.client.clearCache()
                ImageLoader.shared.clearAll()
                URLCache.shared.removeAllCachedResponses()
                bytes = await Self.cacheSize()
                app.navigator.showSnackbar("Cache cleared")
            }
        } label: {
            SettingLabel(title: "Clear cache", subtitle: bytes.map { "\($0 >> 20) MB of saved pages, images and videos" })
        }
        .task { bytes = await Self.cacheSize() }
    }
}

/// Settings › Translation › Clear translation cache, with its size.
private struct ClearTranslationCacheRow: View {
    @State private var bytes: Int64?

    var body: some View {
        Button {
            Task.detached { TranslationCache.shared.clear() }
            bytes = 0
            app.navigator.showSnackbar("Translation cache cleared")
        } label: {
            SettingLabel(
                title: "Clear translation cache",
                subtitle: bytes.map { "\(ByteCountFormatter.string(fromByteCount: $0, countStyle: .file)) of saved translations · threads you reopen show them at once" }
            )
        }
        .task { bytes = await Task.detached { TranslationCache.shared.bytes() }.value }
    }
}

private struct RateLimitTile: View {
    var body: some View {
        SettingLabel(
            title: "API usage",
            subtitle: app.rateLimit.map { "\($0.used)/\($0.total) used this window · resets in \($0.secondsLeft())s" }
                ?? "Reddit allows roughly 100 requests/minute. No data yet."
        )
    }
}

/// Picks what each swipe direction does, for posts and for comments.
private struct SwipeSettingsPage: View {
    @Environment(\.layoutDirection) private var layoutDirection

    var body: some View {
        let s = app.settings.value
        // "Right"/"left" as the user sees them; mirrored in RTL languages.
        let rtl = layoutDirection == .rightToLeft
        let startLabel = rtl ? "Swipe left" : "Swipe right"
        let endLabel = rtl ? "Swipe right" : "Swipe left"
        List {
            Section("Posts") {
                row(startLabel, "swipePostStart", s.swipePostStart, forPosts: true)
                row(endLabel, "swipePostEnd", s.swipePostEnd, forPosts: true)
            }
            Section("Comments") {
                row(startLabel, "swipeCommentStart", s.swipeCommentStart, forPosts: false)
                row(endLabel, "swipeCommentEnd", s.swipeCommentEnd, forPosts: false)
            }
        }
        .listStyle(.insetGrouped)
        .navigationTitle("Customize swipes")
        .navigationBarTitleDisplayMode(.inline)
    }

    private func row(_ label: String, _ key: String, _ value: SwipeAction, forPosts: Bool) -> some View {
        let options = SwipeAction.allCases.filter {
            forPosts ? $0 != .collapse : $0 != .hide && $0 != .dismiss && $0 != .hideSub
        }
        return Picker(label, selection: Binding(get: { value }, set: { app.settings.setSwipeAction(key, $0) })) {
            ForEach(options, id: \.self) { action in
                Label(action.label, systemImage: action.icon).tag(action)
            }
        }
        .pickerStyle(.navigationLink)
    }
}

// MARK: - The screen

/// Settings: the categories, or the one `section` (a page of its own).
struct SettingsScreen: View {
    var section: String? = nil

    @State private var query = ""
    @State private var prompts = SettingsPrompts()
    @State private var secure = SecureFlags()
    /// Appearance: the group whose Preview sheet is open.
    @State private var previewGroup: Int?

    var body: some View {
        if section == nil {
            // Settings itself gets the big title with Expandable, as Saved and History (#268):
            // its search sets it, small while the field is open (#285).
            list.barSearch(text: $query, prompt: "Search settings")
        } else {
            list
        }
    }

    private var list: some View {
        let catalog = SettingsCatalog(s: app.settings.value, secure: secure, hiddenSubs: app.hiddenHomeSubs.ids.count, prompts: prompts)
        return List {
            if !query.trimmed.isEmpty {
                let found = catalog.matching(query)
                if found.isEmpty {
                    ContentUnavailableView.search(text: query)
                        .listRowBackground(Color.clear)
                }
                ForEach(found.map(\.section).uniqued(), id: \.self) { title in
                    Section(title) {
                        ForEach(found.filter { $0.section == title }) { $0.content }
                    }
                }
            } else if let section {
                let rows = catalog.rows(section: section)
                ForEach(rows.map(\.group).uniqued(), id: \.self) { group in
                    Section {
                        ForEach(rows.filter { $0.group == group }) { $0.content }
                    } header: {
                        // Appearance's groups are headed (Layout, Text…), each with a Preview
                        // that opens the sample with the group's options under it (#288).
                        if section == "Appearance", appearanceGroups.indices.contains(group) {
                            HStack {
                                Text(appearanceGroups[group])
                                Spacer()
                                if appearancePreviews[group] != nil {
                                    Button { previewGroup = group } label: {
                                        Label("Preview", systemImage: "eye")
                                            .font(.footnote.weight(.semibold))
                                    }
                                    .buttonStyle(.borderless)
                                    .textCase(nil)
                                }
                            }
                        }
                    }
                }
            } else {
                ForEach(settingsCategories.indices, id: \.self) { i in
                    Section {
                        ForEach(settingsCategories[i], id: \.title) { category in
                            NavigationLink(value: Route.settingsSection(title: category.title)) {
                                Label {
                                    SettingLabel(title: category.title, subtitle: category.subtitle)
                                } icon: {
                                    Image(systemName: category.icon)
                                        .font(.footnote)
                                        .foregroundStyle(.white)
                                        .frame(width: 29, height: 29)
                                        .background(category.color, in: .rect(cornerRadius: 7, style: .continuous))
                                }
                            }
                        }
                    }
                }
            }
        }
        .listStyle(.insetGrouped)
        .sheet(isPresented: Binding(get: { previewGroup != nil }, set: { if !$0 { previewGroup = nil } })) {
            if let group = previewGroup, let kind = appearancePreviews[group] {
                AppearancePreviewSheet(group: group, kind: kind, prompts: prompts)
            }
        }
        .navigationTitle(section ?? "Settings")
        // Secure-storage state, re-read after edits and account changes.
        .task(id: "\(prompts.refresh)|\(app.session.session?.identity ?? "")|\(app.session.accountsVersion)") {
            let store = app.secureStore
            let mode = await store.authMode()
            secure = SecureFlags(
                aiKey: !(await store.openaiKey() ?? "").isEmpty,
                giphyKey: !(await store.giphyKey() ?? "").isEmpty,
                azureKey: !(await store.azureTranslatorKey() ?? "").isEmpty,
                deeplKey: !(await store.deeplKey() ?? "").isEmpty,
                web: mode == "web",
                apiKey: mode == "oauth" && !app.session.username.isEmpty
            )
        }
        .alert(prompts.text?.title ?? "", isPresented: Binding(get: { prompts.text != nil }, set: { if !$0 { prompts.text = nil } }), presenting: prompts.text) { prompt in
            if prompt.secret {
                SecureField(prompt.hint, text: $prompts.input)
            } else {
                TextField(prompt.hint, text: $prompts.input)
                    .keyboardType(prompt.keyboard)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
            }
            if prompt.removable {
                Button("Remove", role: .destructive) { prompt.onDone(.remove) }
            }
            Button("Cancel", role: .cancel) {}
            Button("Save") { prompt.onDone(.save(prompts.input)) }
        } message: { prompt in
            if let note = prompt.note { Text(note) }
        }
        .fileExporter(
            isPresented: Binding(get: { prompts.exporting != nil }, set: { if !$0 { prompts.exporting = nil } }),
            document: prompts.exporting,
            contentType: .json,
            defaultFilename: "ilay-backup"
        ) { result in
            if case let .failure(error) = result, (error as? CocoaError)?.code != .userCancelled {
                app.navigator.showSnackbar("Backup failed: \(error.localizedDescription)")
            }
        }
        .fileImporter(isPresented: $prompts.importing, allowedContentTypes: [.json, .plainText, .data]) { result in
            Task { await restoreData(result) }
        }
    }
}

// MARK: - Actions

private func themeLabel(_ m: ThemeMode) -> String {
    switch m {
    case .system: return "System"
    case .light: return "Light"
    case .dark: return "Dark"
    }
}

/// "Keep feed for" choices: how long Home / For You keep their posts before returning to them loads new ones.
private func keepLabel(_ minutes: Int) -> String {
    minutes < 60 ? "\(minutes) minutes" : minutes == 60 ? "1 hour" : "\(minutes / 60) hours"
}

private func dayLabel(_ days: Int) -> String { days == 1 ? "1 day" : "\(days) days" }

/// What Reddit Home is (unofficial, can break) before turning it on. True to turn it on.
@MainActor func confirmRedditHome() async -> Bool {
    await confirmDialog(
        "About Reddit Home",
        "Reddit Home shows your real reddit.com Home feed. Ilay loads reddit.com in a hidden browser with your website sign-in and reads which posts it shows.\n\n"
            + "• Unofficial: Reddit's terms don't allow automated use of its site, so use it at your own discretion.\n\n"
            + "• It can stop working when Reddit changes its site. Ilay then shows For You.\n\n"
            + "• Website sign-in only; it talks only to reddit.com.",
        "Turn on"
    )
}

@MainActor private func showLoginMethodInfo(_ isWeb: Bool) async {
    await infoDialog(
        "Login method",
        isWeb
            ? "You're signed in with a website session (no API key).\n\n"
                + "This isn't Reddit's official API. It can stop working if Reddit changes their site, and Reddit may consider it against their usage policy and restrict or ban accounts that use it. Use at your own risk.\n\n"
                + "Reddit stopped issuing API keys and is ending them in 2027, so this is the way to sign in to Ilay."
            : "You're signed in with your own Reddit API key.\n\n"
                + "Reddit is ending API keys: from January 12, 2027 it starts turning them off, and in March 2027 they stop completely. Switch to the website sign-in (Settings → Account) to keep using Ilay; your settings, history and drafts stay."
    )
}

@MainActor private func toggleInboxNotifications(_ enable: Bool) async {
    let nav = app.navigator
    if !enable {
        app.settings.setNotifyInbox(false)
        app.inbox.cancelPolling()
        // The Worker's pushes stop too (and come back with the setting).
        Task { await InstantPush.shared.sync() }
        return
    }
    if await !app.inbox.requestPermission() {
        nav.showSnackbar("Notification permission denied. Enable it in system settings to get inbox alerts.")
        return
    }
    app.settings.setNotifyInbox(true)
    Task { await InstantPush.shared.sync() }
    // Prime the "seen" set with current unread so turning this on doesn't fire a
    // notification for every pre-existing item, then start the periodic poll.
    _ = await app.inbox.pollInbox(notify: false)
    app.inbox.registerPolling()
    nav.showSnackbar("Inbox notifications on. Reddit is checked at most every \(InboxNotifications.intervalLabel(app.settings.value.inboxCheckMinutes)), when iOS allows.")
}

@MainActor func restoreData(_ result: Result<URL, Error>) async {
    do {
        let file = try result.get()
        let scoped = file.startAccessingSecurityScopedResource()
        defer { if scoped { file.stopAccessingSecurityScopedResource() } }
        let n = try Backup.import(app.prefs, String(decoding: try Data(contentsOf: file), as: UTF8.self))
        reloadLocalData()
        await infoDialog("Restore complete", "Imported \(n) settings. Restart Ilay to apply everything.", close: "OK")
    } catch {
        if (error as? CocoaError)?.code != .userCancelled {
            app.navigator.showSnackbar("Restore failed: \(error.localizedDescription)")
        }
    }
}

/// Re-reads everything a restore may have changed: settings, every per-account
/// store, and the session. (`AppContainer.start` must not run twice, so this
/// reloads the stores directly.)
@MainActor func reloadLocalData() {
    app.settings.reload()
    // A restored icon choice only takes effect once it's switched. Only when it
    // differs: iOS shows an alert for every switch.
    let icon = AppIcon.parse(app.settings.value.appIcon)
    if UIApplication.shared.alternateIconName != (icon == .violet ? nil : "AppIcon-\(icon.key)") { AppIcon.apply(icon) }
    let user = app.session.username
    let stores: [UserScoped] = [
        app.postOverrides, app.commentVotes, app.hiddenPosts, app.dismissedPosts, app.followedPosts, app.hiddenHomeSubs,
        app.summaries, app.history, app.recentSubreddits, app.threadVisits, app.contentFilters, app.offline, app.feed, app.forYou, app.inbox, app.redditNotifications,
    ]
    stores.forEach { $0.onUserChanged(user) }
    app.session.reload()
}

/// One of #234's text sizes: its name and percentage over a slider, 80% to 160%, in 5% steps.
private struct TextScaleRow: View {
    let label: String
    let scale: Double
    var range: ClosedRange<Double> = 0.8...1.6
    let set: (Double) -> Void
    /// While dragging: only the label follows, so the list doesn't move under the finger.
    @State private var dragging: Double?

    var body: some View {
        let shown = dragging ?? scale
        VStack(alignment: .leading, spacing: 6) {
            LabeledContent(label, value: "\(Int((shown * 100).rounded()))%")
            Slider(
                value: Binding(get: { shown }, set: { dragging = ($0 * 20).rounded() / 20 }),
                in: range,
                step: 0.05,
                onEditingChanged: { editing in
                    if !editing, let dragging {
                        set(dragging)
                        self.dragging = nil
                    }
                },
                label: { Text(label) }
            )
        }
        .padding(.vertical, 4)
    }
}

/// An Appearance group's Preview (#288): the sample at true size on top, the group's own
/// options under it, so each change shows at once. Its own view, reading the settings in its
/// body, so the rows and the sample follow every change.
private struct AppearancePreviewSheet: View {
    let group: Int
    let kind: PreviewKind
    let prompts: SettingsPrompts

    var body: some View {
        let rows = SettingsCatalog(s: app.settings.value, prompts: prompts).rows(section: "Appearance").filter { $0.group == group }
        VStack(spacing: 0) {
            AppearancePreview(kind: kind)
                .padding(.top, 12)
            Divider()
            List {
                Section(appearanceGroups[group]) {
                    ForEach(rows) { $0.content }
                }
            }
            .listStyle(.insetGrouped)
        }
        // Opaque: the sheet's glass let the page and the tab bar blur through under the options.
        .presentationBackground(Color(.systemGroupedBackground))
        // Room for the sample and a few of the options at once; drag up for the rest.
        .presentationDetents([.fraction(0.7), .large])
        .presentationDragIndicator(.visible)
    }
}
