package com.bennybar.luli_for_reddit.settings

import com.bennybar.luli_for_reddit.core.Analytics
import com.bennybar.luli_for_reddit.core.storage.Prefs
import com.bennybar.luli_for_reddit.data.PostSort
import com.bennybar.luli_for_reddit.data.TopTime
import com.bennybar.luli_for_reddit.feature.post.SummaryPrompt
import com.bennybar.luli_for_reddit.feature.post.SummaryPrompts
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update

/** Loads [Settings] from [Prefs] and persists every change (same keys as Flutter). */
class SettingsStore(private val p: Prefs) {
    private val _state = MutableStateFlow(load())
    val state: StateFlow<Settings> = _state
    val value: Settings get() = _state.value

    private fun load(): Settings {
        val d = Settings()
        fun b(k: String, def: Boolean) = p.getBool(k) ?: def
        fun <E : Enum<E>> idx(values: Array<E>, k: String, def: E): E =
            p.getInt(k)?.let { values.getOrNull(it) } ?: def
        return Settings(
            themeMode = idx(ThemeMode.entries.toTypedArray(), "themeMode", d.themeMode),
            amoled = b("amoled", d.amoled),
            useDynamicColor = b("useDynamicColor", d.useDynamicColor),
            paletteStyle = idx(PaletteStyle.entries.toTypedArray(), "paletteStyle", d.paletteStyle),
            jakartaFont = b("jakartaFont", d.jakartaFont),
            // Before the picker there was only the Jakarta switch (Flutter's too):
            // keep Jakarta for those who chose it; everyone else gets the v2 default.
            appFont = AppFont.parse(p.getString("appFont"), if (b("jakartaFont", false)) AppFont.JAKARTA else d.appFont),
            inAppBrowser = b("inAppBrowser", d.inAppBrowser),
            tapToCollapse = b("tapToCollapse", d.tapToCollapse),
            collapseRepliesOnly = b("collapseRepliesOnly", d.collapseRepliesOnly),
            commentButtonsOnTap = b("commentButtonsOnTap", d.commentButtonsOnTap),
            voteEdge = b("voteEdge", d.voteEdge),
            voteGlow = b("voteGlow", d.voteGlow),
            commentAvatars = b("commentAvatars", d.commentAvatars),
            commentAvatarsHidden = b("commentAvatarsHidden", d.commentAvatarsHidden),
            autoTranslate = b("autoTranslate", d.autoTranslate),
            autoTranslateTitles = b("autoTranslateTitles", d.autoTranslateTitles),
            autoTranslateSecond = b("autoTranslateSecond", d.autoTranslateSecond),
            translateSecondLanguage = p.getString("translateSecondLanguage") ?: d.translateSecondLanguage,
            translateService = p.getString("translateService") ?: d.translateService,
            azureRegion = p.getString("azureRegion") ?: d.azureRegion,
            volumeKeyNavigation = b("volumeKeyNavigation", d.volumeKeyNavigation),
            collapseBelowScore = p.getInt("collapseBelowScore"),
            collapseTopLevel = b("collapseTopLevel", d.collapseTopLevel),
            hideReadPosts = b("hideReadPosts", d.hideReadPosts),
            hideReadInSubreddits = b("hideReadInSubreddits", d.hideReadInSubreddits),
            recentSubsByVisits = b("recentSubredditsByVisits", d.recentSubsByVisits),
            recentSubsShown = (p.getInt("recentSubredditsShown") ?: d.recentSubsShown).coerceAtLeast(0),
            dimReadTextOnly = b("dimReadTextOnly", d.dimReadTextOnly),
            dimRead = b("dimRead", d.dimRead),
            subredditIcons = b("subredditIcons", d.subredditIcons),
            subredditIconsHidden = b("subredditIconsHidden", d.subredditIconsHidden),
            postFlairs = b("postFlairs", d.postFlairs),
            postAvatars = b("postAvatars", d.postAvatars),
            subredditPrefix = b("subredditPrefix", d.subredditPrefix),
            postJoinButton = b("postJoinButton", d.postJoinButton),
            miniThumbLeft = b("miniThumbLeft", d.miniThumbLeft),
            sideBarUserPrefix = b("sideBarUserPrefix", d.sideBarUserPrefix),
            markReadOnScroll = b("markReadOnScroll", d.markReadOnScroll),
            swipePostStart = SwipeAction.parse(p.getString("swipePostStart"), SwipeAction.UPVOTE),
            swipePostEnd = SwipeAction.parse(p.getString("swipePostEnd"), SwipeAction.DOWNVOTE),
            swipeCommentStart = SwipeAction.parse(p.getString("swipeCommentStart"), SwipeAction.UPVOTE),
            swipeCommentEnd = SwipeAction.parse(p.getString("swipeCommentEnd"), SwipeAction.DOWNVOTE),
            seedColor = p.getLong("seedColor")?.and(0xFFFFFFFFL) ?: d.seedColor,
            customSeedColor = p.getLong("customSeedColor")?.and(0xFFFFFFFFL),
            separateDarkColors = b("separateDarkColors", d.separateDarkColors),
            darkUseDynamicColor = b("darkUseDynamicColor", d.darkUseDynamicColor),
            darkPaletteStyle = idx(PaletteStyle.entries.toTypedArray(), "darkPaletteStyle", d.darkPaletteStyle),
            darkSeedColor = p.getLong("darkSeedColor")?.and(0xFFFFFFFFL) ?: d.darkSeedColor,
            blurNsfw = b("blurNsfw", d.blurNsfw),
            blurNsfwInCommunities = b("blurNsfwInCommunities", d.blurNsfwInCommunities),
            defaultSort = idx(PostSort.entries.toTypedArray(), "defaultSort", d.defaultSort),
            subredditSorts = p.getStringList("subredditSorts").orEmpty().mapNotNull { row ->
                val parts = row.split('|')
                val sort = PostSort.entries.find { it.path == parts.getOrNull(1) }
                val time = TopTime.entries.find { it.param == parts.getOrNull(2) }
                if (sort == null || time == null) null else parts[0] to SubredditSort(sort, time)
            }.toMap(),
            defaultCommentSort = p.getString("defaultCommentSort") ?: d.defaultCommentSort,
            postDisplay = idx(PostDisplay.entries.toTypedArray(), "postDisplay", d.postDisplay),
            postTextLines = p.getInt("postTextLines") ?: d.postTextLines,
            postTitleWeight = (p.getInt("postTitleWeight") ?: d.postTitleWeight).takeIf { it in 0..2 } ?: 0,
            commentStyle = idx(CommentStyle.entries.toTypedArray(), "commentStyle", d.commentStyle),
            swipeActions = b("swipeActions", d.swipeActions),
            floatingChips = b("floatingChips", d.floatingChips),
            floatingChipsSolid = b("floatingChipsSolid", d.floatingChipsSolid),
            fullBarNewPost = b("fullBarNewPost", d.fullBarNewPost),
            trackHistory = b("trackHistory", d.trackHistory),
            appLock = b("appLock", d.appLock),
            saveSearchHistory = b("saveSearchHistory", d.saveSearchHistory),
            showRecentlyVisited = b("showRecentlyVisited", d.showRecentlyVisited),
            newPostsPill = b("newPostsPill", d.newPostsPill),
            offlineCache = b("offlineCache", d.offlineCache),
            checkUpdates = b("checkUpdates", d.checkUpdates),
            updateCheckWeekly = b("updateCheckWeekly", d.updateCheckWeekly),
            installUpdatesInApp = b("installUpdatesInApp", d.installUpdatesInApp),
            analytics = b("analytics", d.analytics),
            forYouFeed = b("forYouFeed", d.forYouFeed),
            postsTabAll = b("postsTabAll", d.postsTabAll),
            redditHomeAllowed = b("redditHomeAllowed", d.redditHomeAllowed),
            redditHomeFeed = b("redditHomeFeed", d.redditHomeFeed),
            autoHideReadForYou = b("autoHideReadForYou", d.autoHideReadForYou),
            blendHome = b("blendHome", d.blendHome),
            blendReddit = (p.getInt("blendReddit") ?: d.blendReddit).coerceIn(0, 2),
            digestEnabled = b("digestEnabled", d.digestEnabled),
            digestSize = (p.getInt("digestSize") ?: d.digestSize).coerceIn(0, 2),
            // 0 the Posts chip, 1 a bottom tab, 2 menu only; anything else: the chip.
            digestPlace = (p.getInt("digestPlace") ?: d.digestPlace).let { if (it in 0..2) it else 0 },
            digestShowRead = b("digestShowRead", d.digestShowRead),
            digestAi = b("digestAi", d.digestAi),
            digestOverview = b("digestOverview", d.digestOverview),
            digestOrder = (p.getInt("digestOrder") ?: d.digestOrder).coerceIn(0, 3),
            digestSwipe = (p.getInt("digestSwipe") ?: d.digestSwipe).coerceIn(0, 2),
            digestAiBuilds = (p.getInt("digestAiBuilds") ?: d.digestAiBuilds).coerceIn(0, 1),
            digestAiPick = b("digestAiPick", d.digestAiPick),
            digestAiWhy = b("digestAiWhy", d.digestAiWhy),
            digestLanguage = p.getString("digestLanguage"),
            digestNotify = b("digestNotify", d.digestNotify),
            digestTime = (p.getInt("digestTime") ?: d.digestTime).coerceIn(0, 24 * 60 - 1),
            forYouDiscovery = (p.getInt("forYouDiscovery") ?: d.forYouDiscovery).coerceIn(-2, 2),
            midResThumbnails = b("midResThumbnails", d.midResThumbnails),
            subsCacheEnabled = b("subsCacheEnabled", d.subsCacheEnabled),
            subsCacheMinutes = p.getInt("subsCacheMinutes") ?: d.subsCacheMinutes,
            imageCacheMb = p.getInt("imageCacheMb") ?: d.imageCacheMb,
            videoCacheMb = p.getInt("videoCacheMb") ?: d.videoCacheMb,
            feedKeepMinutes = p.getInt("feedKeepMinutes") ?: d.feedKeepMinutes,
            refreshFeedOnOpen = b("refreshFeedOnOpen", d.refreshFeedOnOpen),
            favoritesOnHome = b("favoritesOnHome", d.favoritesOnHome),
            hiddenPostDays = p.getInt("hiddenPostDays") ?: d.hiddenPostDays,
            textScale = p.getDouble("textScale") ?: d.textScale,
            titleTextScale = (p.getDouble("titleTextScale") ?: d.titleTextScale).coerceIn(0.8, 1.6),
            postTextScale = (p.getDouble("postTextScale") ?: d.postTextScale).coerceIn(0.8, 1.6),
            commentTextScale = (p.getDouble("commentTextScale") ?: d.commentTextScale).coerceIn(0.8, 1.6),
            postPageTitleTextScale = (p.getDouble("postPageTitleTextScale") ?: d.postPageTitleTextScale).coerceIn(0.6, 1.4),
            autoplayMedia = b("autoplayMedia", d.autoplayMedia),
            autoplayWifiOnly = b("autoplayWifiOnly", d.autoplayWifiOnly),
            autoplaySound = b("autoplaySound", d.autoplaySound),
            viewerMuted = b("viewerMuted", d.viewerMuted),
            browseMediaKind = idx(BrowseMediaKind.entries.toTypedArray(), "browseMediaKind", d.browseMediaKind),
            viewerControlsHidden = b("viewerControlsHidden", d.viewerControlsHidden),
            loopVideos = b("loopVideos", d.loopVideos),
            feedGalleryCarousel = b("feedGalleryCarousel", d.feedGalleryCarousel),
            showApiUsage = b("showApiUsage", d.showApiUsage),
            notifyInbox = b("notifyInbox", d.notifyInbox),
            inboxCheckMinutes = p.getInt("inboxCheckMinutes") ?: d.inboxCheckMinutes,
            redditAppNotifications = b("redditAppNotifications", d.redditAppNotifications),
            // Old installs may have stored the removed "compact" (1) or the old
            // expandable index (2); clamping maps both safely.
            homeFab = idx(HomeFab.entries.toTypedArray(), "homeFab", d.homeFab),
            // -1 (or never set): the same as Home's.
            subredditFab = p.getInt("subredditFab")?.let { HomeFab.entries.getOrNull(it) },
            fabHideOnScroll = b("fabHideOnScroll", d.fabHideOnScroll),
            threadFab = idx(ThreadFab.entries.toTypedArray(), "threadFab", d.threadFab),
            threadFabPosition = idx(ThreadFabPosition.entries.toTypedArray(), "threadFabPosition", d.threadFabPosition),
            threadJumpOp = b("threadJumpOp", d.threadJumpOp),
            threadJumpMine = b("threadJumpMine", d.threadJumpMine),
            threadJumpNew = b("threadJumpNew", d.threadJumpNew),
            commentBadges = b("commentBadges", d.commentBadges),
            userFlairsComments = b("userFlairsComments", d.userFlairsComments),
            userFlairsPosts = b("userFlairsPosts", d.userFlairsPosts),
            threadJumpNext = b("threadJumpNext", d.threadJumpNext),
            threadAsk = b("threadAsk", d.threadAsk),
            threadButtonsHideOnScroll = b("threadButtonsHideOnScroll", d.threadButtonsHideOnScroll),
            resumeThreads = b("resumeThreads", d.resumeThreads),
            topBarMode = p.getInt("topBarMode")?.let {
                TopBarMode.entries[it.coerceIn(0, TopBarMode.entries.size - 1)]
            } ?: d.topBarMode,
            headerHeight = idx(HeaderHeight.entries.toTypedArray(), "headerHeight", d.headerHeight),
            cornerRoundness = idx(CornerRoundness.entries.toTypedArray(), "cornerRoundness", d.cornerRoundness),
            commentCornerRoundness = idx(CornerRoundness.entries.toTypedArray(), "commentCornerRoundness", d.commentCornerRoundness),
            topBarMenuExpandable = TopBarMenuItem.parse(p.getStringList(TopBarMenuItem.prefsKey(TopBarMode.EXPANDABLE)), TopBarMode.EXPANDABLE),
            topBarMenuFull = TopBarMenuItem.parse(p.getStringList(TopBarMenuItem.prefsKey(TopBarMode.FULL)), TopBarMode.FULL),
            navLabels = b("navLabels", d.navLabels),
            inboxInProfile = b("inboxInProfile", d.inboxInProfile),
            savedInProfile = b("savedInProfile", d.savedInProfile),
            navStyle = (p.getInt("navStyle") ?: d.navStyle).coerceIn(0, 2),
            sideBarItems = SideBarItem.parse(p.getStringList(SideBarItem.PREFS_KEY)),
            exploreSections = ExploreSection.parse(p.getStringList(ExploreSection.PREFS_KEY)),
            navOutline = b("navOutline", d.navOutline),
            backScrollsToTop = b("backScrollsToTop", d.backScrollsToTop),
            backLeavesApp = b("backLeavesApp", d.backLeavesApp),
            aiModel = p.getString("aiModel") ?: d.aiModel,
            aiSummaryStyle = p.getInt("aiSummaryStyle") ?: d.aiSummaryStyle,
            aiPrompts = SummaryPrompts.parse(p.getString(SummaryPrompts.PREFS_KEY)),
            aiSummaryPrompt = p.getString(SummaryPrompts.SELECTED_KEY) ?: d.aiSummaryPrompt,
            aiSummaryLanguage = p.getString("aiSummaryLanguage") ?: d.aiSummaryLanguage,
            aiMaxChars = p.getInt("aiMaxChars") ?: d.aiMaxChars,
            aiUseCustomUrl = b("aiUseCustomUrl", d.aiUseCustomUrl),
            aiBaseUrl = p.getString("aiBaseUrl") ?: d.aiBaseUrl,
            appIcon = p.getString("appIcon") ?: d.appIcon,
        )
    }

    /** Re-reads everything from prefs (after a backup restore). */
    fun reload() {
        _state.value = load()
    }

    private inline fun set(block: (Settings) -> Settings) = _state.update(block)

    fun setThemeMode(v: ThemeMode) { p.setInt("themeMode", v.ordinal); set { it.copy(themeMode = v) } }
    fun setAmoled(v: Boolean) { p.setBool("amoled", v); set { it.copy(amoled = v) } }
    fun setUseDynamicColor(v: Boolean) { p.setBool("useDynamicColor", v); set { it.copy(useDynamicColor = v) } }
    fun setPaletteStyle(v: PaletteStyle) { p.setInt("paletteStyle", v.ordinal); set { it.copy(paletteStyle = v) } }
    fun setSeedColor(argb: Long) { p.setLong("seedColor", argb); set { it.copy(seedColor = argb) } }
    /** A colour from the Custom picker (#84): the accent now, and kept on its swatch. */
    fun setCustomSeedColor(argb: Long) {
        p.setLong("customSeedColor", argb)
        set { it.copy(customSeedColor = argb) }
        setSeedColor(argb)
    }
    /**
     * "Different colours in dark mode" (#356). Turned on the first time, dark mode starts
     * from the current colours, so nothing changes until one is picked for it.
     */
    fun setSeparateDarkColors(v: Boolean) {
        if (v && p.getLong("darkSeedColor") == null) {
            val s = value
            setDarkUseDynamicColor(s.useDynamicColor)
            setDarkPaletteStyle(s.paletteStyle)
            setDarkSeedColor(s.seedColor)
        }
        p.setBool("separateDarkColors", v)
        set { it.copy(separateDarkColors = v) }
    }
    fun setDarkUseDynamicColor(v: Boolean) { p.setBool("darkUseDynamicColor", v); set { it.copy(darkUseDynamicColor = v) } }
    fun setDarkPaletteStyle(v: PaletteStyle) { p.setInt("darkPaletteStyle", v.ordinal); set { it.copy(darkPaletteStyle = v) } }
    fun setDarkSeedColor(argb: Long) { p.setLong("darkSeedColor", argb); set { it.copy(darkSeedColor = argb) } }
    /** A Custom colour for dark mode: kept on the same Custom swatch as light mode's. */
    fun setDarkCustomSeedColor(argb: Long) {
        p.setLong("customSeedColor", argb)
        set { it.copy(customSeedColor = argb) }
        setDarkSeedColor(argb)
    }
    fun setBlurNsfw(v: Boolean) { p.setBool("blurNsfw", v); set { it.copy(blurNsfw = v) } }
    fun setBlurNsfwInCommunities(v: Boolean) { p.setBool("blurNsfwInCommunities", v); set { it.copy(blurNsfwInCommunities = v) } }
    fun setDefaultSort(v: PostSort) { p.setInt("defaultSort", v.ordinal); set { it.copy(defaultSort = v) } }
    /** [v] null: [name] goes back to following the default sort. */
    fun setSubredditSort(name: String, v: SubredditSort?) {
        val key = name.lowercase()
        val next = if (v == null) value.subredditSorts - key else value.subredditSorts + (key to v)
        p.setStringList("subredditSorts", next.map { (k, s) -> "$k|${s.sort.path}|${s.time.param}" })
        set { it.copy(subredditSorts = next) }
    }
    fun setDefaultCommentSort(v: String) { p.setString("defaultCommentSort", v); set { it.copy(defaultCommentSort = v) } }
    fun setPostDisplay(v: PostDisplay) { p.setInt("postDisplay", v.ordinal); set { it.copy(postDisplay = v) } }
    fun setPostTextLines(v: Int) { p.setInt("postTextLines", v); set { it.copy(postTextLines = v) } }
    fun setPostTitleWeight(v: Int) { p.setInt("postTitleWeight", v); set { it.copy(postTitleWeight = v) } }
    fun setCommentStyle(v: CommentStyle) { p.setInt("commentStyle", v.ordinal); set { it.copy(commentStyle = v) } }
    fun setSwipeActions(v: Boolean) { p.setBool("swipeActions", v); set { it.copy(swipeActions = v) } }
    fun setFloatingChips(v: Boolean) { p.setBool("floatingChips", v); set { it.copy(floatingChips = v) } }
    fun setFloatingChipsSolid(v: Boolean) { p.setBool("floatingChipsSolid", v); set { it.copy(floatingChipsSolid = v) } }
    fun setFullBarNewPost(v: Boolean) { p.setBool("fullBarNewPost", v); set { it.copy(fullBarNewPost = v) } }
    fun setTrackHistory(v: Boolean) { p.setBool("trackHistory", v); set { it.copy(trackHistory = v) } }
    fun setAppLock(v: Boolean) { p.setBool("appLock", v); set { it.copy(appLock = v) } }
    fun setSaveSearchHistory(v: Boolean) { p.setBool("saveSearchHistory", v); set { it.copy(saveSearchHistory = v) } }
    fun setNewPostsPill(v: Boolean) { p.setBool("newPostsPill", v); set { it.copy(newPostsPill = v) } }
    fun setShowRecentlyVisited(v: Boolean) { p.setBool("showRecentlyVisited", v); set { it.copy(showRecentlyVisited = v) } }
    fun setOfflineCache(v: Boolean) { p.setBool("offlineCache", v); set { it.copy(offlineCache = v) } }
    fun setCheckUpdates(v: Boolean) { p.setBool("checkUpdates", v); set { it.copy(checkUpdates = v) } }
    fun setUpdateCheckWeekly(v: Boolean) { p.setBool("updateCheckWeekly", v); set { it.copy(updateCheckWeekly = v) } }
    fun setInstallUpdatesInApp(v: Boolean) { p.setBool("installUpdatesInApp", v); set { it.copy(installUpdatesInApp = v) } }
    fun setAnalytics(v: Boolean) { p.setBool("analytics", v); set { it.copy(analytics = v) } }
    fun setPostsTabAll(v: Boolean) { p.setBool("postsTabAll", v); set { it.copy(postsTabAll = v) } }

    /** Turning Reddit Home off in Settings also takes the frontpage off it. */
    fun setRedditHomeAllowed(v: Boolean) {
        // Anonymous: how many opt in to Home after the warning, and turn it off again.
        if (v != value.redditHomeAllowed) Analytics.track("home_toggled", mapOf("on" to v))
        p.setBool("redditHomeAllowed", v)
        set { it.copy(redditHomeAllowed = v) }
        if (!v) setRedditHomeFeed(false)
    }

    fun setRedditHomeFeed(v: Boolean) {
        p.setBool("redditHomeFeed", v)
        set { it.copy(redditHomeFeed = v) }
        if (v && value.forYouFeed) {
            p.setBool("forYouFeed", false)
            set { it.copy(forYouFeed = false) }
        }
    }

    /** One frontpage mode at a time. */
    fun setForYouFeed(v: Boolean) {
        p.setBool("forYouFeed", v)
        set { it.copy(forYouFeed = v) }
        if (v) setRedditHomeFeed(false)
    }

    fun setBlendHome(v: Boolean) { p.setBool("blendHome", v); set { it.copy(blendHome = v) } }
    fun setBlendReddit(v: Int) { p.setInt("blendReddit", v); set { it.copy(blendReddit = v) } }
    fun setDigestEnabled(v: Boolean) { p.setBool("digestEnabled", v); set { it.copy(digestEnabled = v) } }
    fun setDigestSize(v: Int) { p.setInt("digestSize", v); set { it.copy(digestSize = v) } }
    fun setDigestPlace(v: Int) { p.setInt("digestPlace", v); set { it.copy(digestPlace = v) } }
    fun setDigestShowRead(v: Boolean) { p.setBool("digestShowRead", v); set { it.copy(digestShowRead = v) } }
    fun setDigestAi(v: Boolean) { p.setBool("digestAi", v); set { it.copy(digestAi = v) } }
    fun setDigestOverview(v: Boolean) { p.setBool("digestOverview", v); set { it.copy(digestOverview = v) } }
    fun setDigestSwipe(v: Int) { p.setInt("digestSwipe", v); set { it.copy(digestSwipe = v) } }
    fun setDigestOrder(v: Int) { p.setInt("digestOrder", v); set { it.copy(digestOrder = v) } }
    fun setDigestAiBuilds(v: Int) { p.setInt("digestAiBuilds", v); set { it.copy(digestAiBuilds = v) } }
    fun setDigestAiPick(v: Boolean) { p.setBool("digestAiPick", v); set { it.copy(digestAiPick = v) } }
    fun setDigestAiWhy(v: Boolean) { p.setBool("digestAiWhy", v); set { it.copy(digestAiWhy = v) } }
    fun setDigestLanguage(v: String?) { if (v == null) p.remove("digestLanguage") else p.setString("digestLanguage", v); set { it.copy(digestLanguage = v) } }
    fun setDigestNotify(v: Boolean) { p.setBool("digestNotify", v); set { it.copy(digestNotify = v) } }
    fun setDigestTime(v: Int) { p.setInt("digestTime", v); set { it.copy(digestTime = v) } }
    fun setAutoHideReadForYou(v: Boolean) { p.setBool("autoHideReadForYou", v); set { it.copy(autoHideReadForYou = v) } }
    fun setForYouDiscovery(v: Int) { p.setInt("forYouDiscovery", v); set { it.copy(forYouDiscovery = v) } }
    fun setAppFont(v: AppFont) {
        p.setString("appFont", v.key)
        p.setBool("jakartaFont", v == AppFont.JAKARTA) // keeps backups readable by older builds
        set { it.copy(appFont = v, jakartaFont = v == AppFont.JAKARTA) }
    }
    fun setHideReadPosts(v: Boolean) { p.setBool("hideReadPosts", v); set { it.copy(hideReadPosts = v) } }
    fun setHideReadInSubreddits(v: Boolean) { p.setBool("hideReadInSubreddits", v); set { it.copy(hideReadInSubreddits = v) } }
    fun setRecentSubsByVisits(v: Boolean) { p.setBool("recentSubredditsByVisits", v); set { it.copy(recentSubsByVisits = v) } }
    fun setRecentSubsShown(v: Int) { p.setInt("recentSubredditsShown", v); set { it.copy(recentSubsShown = v) } }
    /** Off leaves `dimReadTextOnly` as it was, so turning dimming back on restores the old choice. */
    fun setReadDim(v: ReadDim) {
        p.setBool("dimRead", v != ReadDim.OFF)
        if (v != ReadDim.OFF) p.setBool("dimReadTextOnly", v == ReadDim.TEXT)
        set { it.copy(dimRead = v != ReadDim.OFF, dimReadTextOnly = if (v == ReadDim.OFF) it.dimReadTextOnly else v == ReadDim.TEXT) }
    }
    fun setSubredditIcons(v: Boolean) { p.setBool("subredditIcons", v); set { it.copy(subredditIcons = v) } }
    fun setSubredditIconsHidden(v: Boolean) { p.setBool("subredditIconsHidden", v); set { it.copy(subredditIconsHidden = v) } }
    fun setPostFlairs(v: Boolean) { p.setBool("postFlairs", v); set { it.copy(postFlairs = v) } }
    fun setPostAvatars(v: Boolean) { p.setBool("postAvatars", v); set { it.copy(postAvatars = v) } }
    fun setPostJoinButton(v: Boolean) { p.setBool("postJoinButton", v); set { it.copy(postJoinButton = v) } }
    fun setMiniThumbLeft(v: Boolean) { p.setBool("miniThumbLeft", v); set { it.copy(miniThumbLeft = v) } }
    fun setSubredditPrefix(v: Boolean) { p.setBool("subredditPrefix", v); set { it.copy(subredditPrefix = v) } }
    fun setSideBarUserPrefix(v: Boolean) { p.setBool("sideBarUserPrefix", v); set { it.copy(sideBarUserPrefix = v) } }
    fun setMarkReadOnScroll(v: Boolean) { p.setBool("markReadOnScroll", v); set { it.copy(markReadOnScroll = v) } }

    /** [key] is one of swipePostStart / swipePostEnd / swipeCommentStart / swipeCommentEnd. */
    fun setSwipeAction(key: String, a: SwipeAction) {
        p.setString(key, a.key)
        set {
            when (key) {
                "swipePostStart" -> it.copy(swipePostStart = a)
                "swipePostEnd" -> it.copy(swipePostEnd = a)
                "swipeCommentStart" -> it.copy(swipeCommentStart = a)
                else -> it.copy(swipeCommentEnd = a)
            }
        }
    }

    fun setTapToCollapse(v: Boolean) { p.setBool("tapToCollapse", v); set { it.copy(tapToCollapse = v) } }
    fun setCommentButtonsOnTap(v: Boolean) { p.setBool("commentButtonsOnTap", v); set { it.copy(commentButtonsOnTap = v) } }
    fun setCollapseRepliesOnly(v: Boolean) { p.setBool("collapseRepliesOnly", v); set { it.copy(collapseRepliesOnly = v) } }
    fun setVoteEdge(v: Boolean) { p.setBool("voteEdge", v); set { it.copy(voteEdge = v) } }
    fun setVoteGlow(v: Boolean) { p.setBool("voteGlow", v); set { it.copy(voteGlow = v) } }
    fun setCommentAvatars(v: Boolean) { p.setBool("commentAvatars", v); set { it.copy(commentAvatars = v) } }
    fun setCommentAvatarsHidden(v: Boolean) { p.setBool("commentAvatarsHidden", v); set { it.copy(commentAvatarsHidden = v) } }
    fun setAutoTranslate(v: Boolean) { p.setBool("autoTranslate", v); set { it.copy(autoTranslate = v) } }
    fun setAutoTranslateTitles(v: Boolean) { p.setBool("autoTranslateTitles", v); set { it.copy(autoTranslateTitles = v) } }
    fun setAutoTranslateSecond(v: Boolean) { p.setBool("autoTranslateSecond", v); set { it.copy(autoTranslateSecond = v) } }
    fun setTranslateSecondLanguage(v: String) { p.setString("translateSecondLanguage", v); set { it.copy(translateSecondLanguage = v) } }
    fun setTranslateService(v: String) { p.setString("translateService", v); set { it.copy(translateService = v) } }
    fun setAzureRegion(v: String) { p.setString("azureRegion", v); set { it.copy(azureRegion = v) } }
    fun setVolumeKeyNavigation(v: Boolean) { p.setBool("volumeKeyNavigation", v); set { it.copy(volumeKeyNavigation = v) } }
    fun setCollapseBelowScore(v: Int?) {
        if (v == null) p.remove("collapseBelowScore") else p.setInt("collapseBelowScore", v)
        set { it.copy(collapseBelowScore = v) }
    }
    fun setCollapseTopLevel(v: Boolean) { p.setBool("collapseTopLevel", v); set { it.copy(collapseTopLevel = v) } }
    fun setInAppBrowser(v: Boolean) { p.setBool("inAppBrowser", v); set { it.copy(inAppBrowser = v) } }
    fun setMidResThumbnails(v: Boolean) { p.setBool("midResThumbnails", v); set { it.copy(midResThumbnails = v) } }
    fun setSubsCacheEnabled(v: Boolean) { p.setBool("subsCacheEnabled", v); set { it.copy(subsCacheEnabled = v) } }
    fun setSubsCacheMinutes(v: Int) { p.setInt("subsCacheMinutes", v); set { it.copy(subsCacheMinutes = v) } }
    fun setImageCacheMb(v: Int) { p.setInt("imageCacheMb", v); set { it.copy(imageCacheMb = v) } }
    fun setVideoCacheMb(v: Int) { p.setInt("videoCacheMb", v); set { it.copy(videoCacheMb = v) } }
    fun setFeedKeepMinutes(v: Int) { p.setInt("feedKeepMinutes", v); set { it.copy(feedKeepMinutes = v) } }
    fun setRefreshFeedOnOpen(v: Boolean) { p.setBool("refreshFeedOnOpen", v); set { it.copy(refreshFeedOnOpen = v) } }
    fun setFavoritesOnHome(v: Boolean) { p.setBool("favoritesOnHome", v); set { it.copy(favoritesOnHome = v) } }
    fun setHiddenPostDays(v: Int) { p.setInt("hiddenPostDays", v); set { it.copy(hiddenPostDays = v) } }
    fun setTextScale(v: Double) { p.setDouble("textScale", v); set { it.copy(textScale = v) } }
    fun setTitleTextScale(v: Double) { p.setDouble("titleTextScale", v); set { it.copy(titleTextScale = v) } }
    fun setPostTextScale(v: Double) { p.setDouble("postTextScale", v); set { it.copy(postTextScale = v) } }
    fun setCommentTextScale(v: Double) { p.setDouble("commentTextScale", v); set { it.copy(commentTextScale = v) } }
    fun setPostPageTitleTextScale(v: Double) { p.setDouble("postPageTitleTextScale", v); set { it.copy(postPageTitleTextScale = v) } }

    /** All text sizes back to normal: the app's and the three on top of it. */
    fun resetTextScales() {
        for (k in listOf("textScale", "titleTextScale", "postTextScale", "commentTextScale", "postPageTitleTextScale")) p.remove(k)
        set { it.copy(textScale = 1.0, titleTextScale = 1.0, postTextScale = 1.0, commentTextScale = 1.0, postPageTitleTextScale = 1.0) }
    }
    fun setAutoplayMedia(v: Boolean) { p.setBool("autoplayMedia", v); set { it.copy(autoplayMedia = v) } }

    /** Off keeps the Wi-Fi choice, so the quick on/off switch turns back on to it. */
    fun setAutoplayMode(m: AutoplayMode) {
        setAutoplayMedia(m != AutoplayMode.OFF)
        if (m != AutoplayMode.OFF) {
            p.setBool("autoplayWifiOnly", m == AutoplayMode.WIFI)
            set { it.copy(autoplayWifiOnly = m == AutoplayMode.WIFI) }
        }
    }
    fun setAutoplaySound(v: Boolean) { p.setBool("autoplaySound", v); set { it.copy(autoplaySound = v) } }
    fun setViewerMuted(v: Boolean) { p.setBool("viewerMuted", v); set { it.copy(viewerMuted = v) } }
    fun setBrowseMediaKind(v: BrowseMediaKind) { p.setInt("browseMediaKind", v.ordinal); set { it.copy(browseMediaKind = v) } }
    fun setViewerControlsHidden(v: Boolean) { p.setBool("viewerControlsHidden", v); set { it.copy(viewerControlsHidden = v) } }
    fun setLoopVideos(v: Boolean) { p.setBool("loopVideos", v); set { it.copy(loopVideos = v) } }
    fun setFeedGalleryCarousel(v: Boolean) { p.setBool("feedGalleryCarousel", v); set { it.copy(feedGalleryCarousel = v) } }
    fun setShowApiUsage(v: Boolean) { p.setBool("showApiUsage", v); set { it.copy(showApiUsage = v) } }
    fun setNotifyInbox(v: Boolean) { p.setBool("notifyInbox", v); set { it.copy(notifyInbox = v) } }
    fun setInboxCheckMinutes(v: Int) { p.setInt("inboxCheckMinutes", v); set { it.copy(inboxCheckMinutes = v) } }
    fun setRedditAppNotifications(v: Boolean) { p.setBool("redditAppNotifications", v); set { it.copy(redditAppNotifications = v) } }
    fun setHomeFab(v: HomeFab) { p.setInt("homeFab", v.ordinal); set { it.copy(homeFab = v) } }
    fun setSubredditFab(v: HomeFab?) { p.setInt("subredditFab", v?.ordinal ?: -1); set { it.copy(subredditFab = v) } }
    fun setFabHideOnScroll(v: Boolean) { p.setBool("fabHideOnScroll", v); set { it.copy(fabHideOnScroll = v) } }
    fun setThreadFab(v: ThreadFab) { p.setInt("threadFab", v.ordinal); set { it.copy(threadFab = v) } }
    fun setThreadFabPosition(v: ThreadFabPosition) { p.setInt("threadFabPosition", v.ordinal); set { it.copy(threadFabPosition = v) } }
    fun setThreadJumpOp(v: Boolean) { p.setBool("threadJumpOp", v); set { it.copy(threadJumpOp = v) } }
    fun setThreadJumpMine(v: Boolean) { p.setBool("threadJumpMine", v); set { it.copy(threadJumpMine = v) } }
    fun setThreadJumpNew(v: Boolean) { p.setBool("threadJumpNew", v); set { it.copy(threadJumpNew = v) } }
    fun setCommentBadges(v: Boolean) { p.setBool("commentBadges", v); set { it.copy(commentBadges = v) } }
    fun setUserFlairsComments(v: Boolean) { p.setBool("userFlairsComments", v); set { it.copy(userFlairsComments = v) } }
    fun setUserFlairsPosts(v: Boolean) { p.setBool("userFlairsPosts", v); set { it.copy(userFlairsPosts = v) } }
    fun setThreadJumpNext(v: Boolean) { p.setBool("threadJumpNext", v); set { it.copy(threadJumpNext = v) } }
    fun setThreadAsk(v: Boolean) { p.setBool("threadAsk", v); set { it.copy(threadAsk = v) } }
    fun setThreadButtonsHideOnScroll(v: Boolean) { p.setBool("threadButtonsHideOnScroll", v); set { it.copy(threadButtonsHideOnScroll = v) } }
    fun setResumeThreads(v: Boolean) { p.setBool("resumeThreads", v); set { it.copy(resumeThreads = v) } }
    fun setHeaderHeight(v: HeaderHeight) { p.setInt("headerHeight", v.ordinal); set { it.copy(headerHeight = v) } }
    fun setCornerRoundness(v: CornerRoundness) { p.setInt("cornerRoundness", v.ordinal); set { it.copy(cornerRoundness = v) } }
    fun setCommentCornerRoundness(v: CornerRoundness) { p.setInt("commentCornerRoundness", v.ordinal); set { it.copy(commentCornerRoundness = v) } }
    fun setTopBarMode(v: TopBarMode) { p.setInt("topBarMode", v.ordinal); set { it.copy(topBarMode = v) } }
    /** [entries] null: back to the default panel (and whatever buttons later versions add to it). */
    fun setTopBarMenu(mode: TopBarMode, entries: List<TopBarMenuEntry>?) {
        val key = TopBarMenuItem.prefsKey(mode)
        if (entries == null) p.remove(key) else p.setStringList(key, TopBarMenuItem.toPrefs(entries))
        val next = TopBarMenuItem.parse(entries?.let(TopBarMenuItem::toPrefs), mode)
        set { if (mode == TopBarMode.EXPANDABLE) it.copy(topBarMenuExpandable = next) else it.copy(topBarMenuFull = next) }
    }
    fun setNavLabels(v: Boolean) { p.setBool("navLabels", v); set { it.copy(navLabels = v) } }
    fun setInboxInProfile(v: Boolean) { p.setBool("inboxInProfile", v); set { it.copy(inboxInProfile = v) } }
    fun setSavedInProfile(v: Boolean) { p.setBool("savedInProfile", v); set { it.copy(savedInProfile = v) } }
    fun setNavStyle(v: Int) { p.setInt("navStyle", v); set { it.copy(navStyle = v) } }
    /** [entries] null: back to the default side bar (and whatever entries later versions add to it). */
    fun setSideBarItems(entries: List<SideBarEntry>?) {
        if (entries == null) p.remove(SideBarItem.PREFS_KEY) else p.setStringList(SideBarItem.PREFS_KEY, SideBarItem.toPrefs(entries))
        set { it.copy(sideBarItems = SideBarItem.parse(entries?.let(SideBarItem::toPrefs))) }
    }
    /** [entries] null: back to the default Explore (and whatever sections later versions add to it). */
    fun setExploreSections(entries: List<ExploreEntry>?) {
        if (entries == null) p.remove(ExploreSection.PREFS_KEY) else p.setStringList(ExploreSection.PREFS_KEY, ExploreSection.toPrefs(entries))
        set { it.copy(exploreSections = ExploreSection.parse(entries?.let(ExploreSection::toPrefs))) }
    }
    fun setNavOutline(v: Boolean) { p.setBool("navOutline", v); set { it.copy(navOutline = v) } }
    fun setBackScrollsToTop(v: Boolean) { p.setBool("backScrollsToTop", v); set { it.copy(backScrollsToTop = v) } }
    fun setBackLeavesApp(v: Boolean) { p.setBool("backLeavesApp", v); set { it.copy(backLeavesApp = v) } }
    fun setAiModel(v: String) { p.setString("aiModel", v); set { it.copy(aiModel = v) } }
    /** A built-in style; it replaces an own prompt in use. */
    fun setAiSummaryStyle(v: Int) {
        p.setInt("aiSummaryStyle", v)
        p.setString(SummaryPrompts.SELECTED_KEY, "")
        set { it.copy(aiSummaryStyle = v, aiSummaryPrompt = "") }
    }

    /** One of the own prompts (by id) for summaries. */
    fun setAiSummaryPrompt(id: String) { p.setString(SummaryPrompts.SELECTED_KEY, id); set { it.copy(aiSummaryPrompt = id) } }

    /** The own prompts; one in use that's gone hands back to the built-in style. */
    fun setAiPrompts(v: List<SummaryPrompt>) {
        p.setString(SummaryPrompts.PREFS_KEY, SummaryPrompts.encode(v))
        val selected = value.aiSummaryPrompt
        if (selected.isNotEmpty() && v.none { it.id == selected }) p.setString(SummaryPrompts.SELECTED_KEY, "")
        set { s -> s.copy(aiPrompts = v, aiSummaryPrompt = if (v.any { it.id == s.aiSummaryPrompt }) s.aiSummaryPrompt else "") }
    }
    fun setAiSummaryLanguage(v: String) { p.setString("aiSummaryLanguage", v); set { it.copy(aiSummaryLanguage = v) } }
    fun setAiMaxChars(v: Int) { p.setInt("aiMaxChars", v); set { it.copy(aiMaxChars = v) } }
    fun setAiUseCustomUrl(v: Boolean) { p.setBool("aiUseCustomUrl", v); set { it.copy(aiUseCustomUrl = v) } }
    fun setAiBaseUrl(v: String) { p.setString("aiBaseUrl", v); set { it.copy(aiBaseUrl = v) } }
    fun setAppIcon(v: String) { p.setString("appIcon", v); set { it.copy(appIcon = v) } }
}

