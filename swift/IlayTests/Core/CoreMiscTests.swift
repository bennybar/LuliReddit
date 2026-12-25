import XCTest
@testable import Ilay

/// `postDisplay` is stored by raw value: the Compact layouts (#284) come after the old ones,
/// as the Kotlin app's PostDisplayTest.
final class PostDisplayTests: XCTestCase {
    func testStoredLayoutsKeepTheirMeaning() {
        XCTAssertEqual([0, 1, 2, 3, 4].compactMap(PostDisplay.init(rawValue:)), [.large, .card, .mini, .calm, .calmCards])
        XCTAssertEqual(PostDisplay(rawValue: 5), .compact)
        XCTAssertEqual(PostDisplay(rawValue: 6), .compactCards)
    }

    func testCompactLayoutsKeepMarkReadInTheSheetAndOnlyCompactCardsAsksForPosters() {
        XCTAssertFalse(PostDisplay.compact.readToggleOnCard)
        XCTAssertFalse(PostDisplay.compactCards.readToggleOnCard)
        XCTAssertTrue(PostDisplay.large.readToggleOnCard)
        XCTAssertFalse(PostDisplay.calm.readToggleOnCard)
        XCTAssertTrue(PostDisplay.compactCards.showsPosters)
        XCTAssertFalse(PostDisplay.compact.showsPosters)
    }

    @MainActor func testCompactRowsRunEdgeToEdgeAndCompactCardsInsetTen() {
        var c = FeedRowConfig.current(width: 400)
        c.display = .compact
        XCTAssertEqual(c.cardInset, 0)
        XCTAssertEqual(c.contentInset, 16)
        XCTAssertTrue(c.isCarded)
        c.display = .compactCards
        XCTAssertEqual(c.cardInset, 10)
        XCTAssertEqual(c.contentInset, 14)
    }
}

/// Names on screen with and without "r/" and "u/" (#97, #289), as the Kotlin app's SubredditNameTest.
final class NamePrefixTests: XCTestCase {
    func testSubredditsFollowTheSetting() {
        XCTAssertEqual(subredditName("pics", prefix: true), "r/pics")
        XCTAssertEqual(subredditName("r/pics", prefix: true), "r/pics")
        XCTAssertEqual(subredditName("r/pics", prefix: false), "pics")
    }

    func testUsersAndProfilesFollowTheSetting() {
        XCTAssertEqual(userName("someone", prefix: true), "u/someone")
        XCTAssertEqual(userName("u/someone", prefix: false), "someone")
        XCTAssertEqual(subredditName("u_someone", prefix: true), "u/someone")
        XCTAssertEqual(subredditName("u/someone", prefix: false), "someone")
    }
}

/// Settings › Appearance › Corner roundness (#283), as the Kotlin app's CornerRoundnessTest.
final class CornerRoundnessTests: XCTestCase {
    func testRoundIsTheDefaultAndKeepsTodaysCorners() {
        XCTAssertEqual(Settings().cornerRoundness, .round)
        XCTAssertEqual(scaleCorner(28, CornerRoundness.round.factor), 28)
    }

    func testMediumAndSmallScaleDownButNeverUnder4() {
        XCTAssertEqual(scaleCorner(20, CornerRoundness.medium.factor), 12, accuracy: 0.001)
        XCTAssertEqual(scaleCorner(20, CornerRoundness.small.factor), 6, accuracy: 0.001)
        XCTAssertEqual(scaleCorner(6, CornerRoundness.small.factor), 4)
        XCTAssertEqual(scaleCorner(3, CornerRoundness.small.factor), 3, "a corner under 4 isn't rounded more")
    }

    func testSquareHasNoRounding() {
        XCTAssertEqual(scaleCorner(28, CornerRoundness.square.factor), 0)
    }

    func testPersistedByIndexNeverReordered() {
        XCTAssertEqual(CornerRoundness.allCases.map(\.rawValue), [0, 1, 2, 3])
        XCTAssertEqual(CornerRoundness.allCases.map(\.label), ["Round", "Medium", "Small", "Square"])
    }
}

final class SharedTextTests: XCTestCase {
    func testABarePostLink() {
        let url = "https://www.reddit.com/r/Android/comments/abc123/some_title/"
        XCTAssertEqual(redditUrlInText(url), url)
    }

    func testATitleBeforeTheLinkAndTrailingPunctuation() {
        XCTAssertEqual(redditUrlInText("Check this out: https://reddit.com/r/apple/s/AbCdEf."), "https://reddit.com/r/apple/s/AbCdEf")
    }

    func testSkipsLinksThatArentReddit() {
        XCTAssertEqual(redditUrlInText("via https://example.com/a then https://redd.it/xyz"), "https://redd.it/xyz")
    }

    func testNoRedditLink() {
        XCTAssertNil(redditUrlInText("just some text https://example.com"))
        XCTAssertNil(redditUrlInText(nil))
    }
}

/// Port of the Flutter build's test/app_version_test.dart: the update checker
/// compares GitHub's latest release with the app version; if they disagree,
/// an up-to-date install keeps being offered its own version.
final class AppVersionTests: XCTestCase {
    func testAppVersionIsTheBuildsVersion() {
        XCTAssertNotNil(Re(#"^\d+\.\d+\.\d+(-[A-Za-z0-9]+)?$"#).matchEntire(RedditConstants.appVersion))
    }

    func testTheUpdateNoticeShowsAReleasesNotesWithoutTheDownloadFooter() {
        // #266
        let body = "- **GIFs:** play as video (#265)\n\nDownload `ilay-for-reddit-2.0.113.apk` (universal) or the APK for your device's ABI."
        XCTAssertEqual(UpdateChecker.releaseNotes(body), "- **GIFs:** play as video (#265)")
        XCTAssertNil(UpdateChecker.releaseNotes("Download `x.apk`"))
        XCTAssertNil(UpdateChecker.releaseNotes(nil))
    }

    func testTheInstalledVersionIsNeverOfferedAsAnUpdate() {
        XCTAssertEqual(UpdateChecker.compareVersions(RedditConstants.appVersion, RedditConstants.appVersion), 0)
    }

    func testVersionsOrderSemverIshPrereleasesBeforeTheirRelease() {
        let ordered = ["1.0.9", "1.0.50", "1.0.51", "2.0.0-beta1", "2.0.0-beta2", "2.0.0-rc1", "2.0.0", "2.0.1", "10.0.0"]
        for (i, a) in ordered.enumerated() {
            for (j, b) in ordered.enumerated() {
                let got = UpdateChecker.compareVersions(a, b).signum()
                XCTAssertEqual(got, (i - j).signum(), "\(a) vs \(b)")
            }
        }
    }

    func testMissingPartsCountAsZero() {
        XCTAssertEqual(UpdateChecker.compareVersions("2.0", "2.0.0"), 0)
        XCTAssertLessThan(UpdateChecker.compareVersions("1.0.51", "2"), 0)
    }
}

final class AnalyticsBucketTests: XCTestCase {
    func testPostsOpenedBuckets() {
        XCTAssertEqual(Analytics.bucket(1, 1, 5, 20), "1")
        XCTAssertEqual(Analytics.bucket(2, 1, 5, 20), "2-5")
        XCTAssertEqual(Analytics.bucket(5, 1, 5, 20), "2-5")
        XCTAssertEqual(Analytics.bucket(6, 1, 5, 20), "6-20")
        XCTAssertEqual(Analytics.bucket(300, 1, 5, 20), "21+")
    }

    func testHomePostBuckets() {
        XCTAssertEqual(Analytics.bucket(0, 0, 9), "0")
        XCTAssertEqual(Analytics.bucket(7, 0, 9), "1-9")
        XCTAssertEqual(Analytics.bucket(10, 0, 9), "10+")
    }
}

/// Requests to our Countly server: what's in them, and what never is.
final class CountlyTests: XCTestCase {
    private let tz = TimeZone(identifier: "Asia/Jerusalem")!
    private let now = Date(timeIntervalSince1970: 1_795_939_200) // 2026-11-29 08:00 UTC, a Sunday

    private func dict(_ base: [(String, String)]) -> [String: String] {
        Dictionary(base, uniquingKeysWith: { a, _ in a })
    }

    func testEveryRequestHidesTheIpAndCarriesOnlyTheRegion() {
        let b = dict(Countly.base(deviceId: "dev-1", countryCode: "il", sdk: "ilay-ios", appVersion: "2.0.125", now: now, timeZone: tz))
        XCTAssertEqual(b["app_key"], Countly.appKey)
        XCTAssertEqual(b["device_id"], "dev-1")
        XCTAssertEqual(b["ip_address"], "0.0.0.0")
        XCTAssertEqual(b["country_code"], "IL")
        XCTAssertEqual(b["hour"], "10") // 08:00 UTC is 10:00 in Israel
        XCTAssertEqual(b["dow"], "0")
        XCTAssertEqual(b["tz"], "120")
        XCTAssertEqual(b["timestamp"], "1795939200000")
        XCTAssertNil(b["city"])
        XCTAssertNil(b["location"])
        XCTAssertNil(dict(Countly.base(deviceId: "d", countryCode: "", sdk: "s", appVersion: "1", now: now))["country_code"])
        XCTAssertNil(dict(Countly.base(deviceId: "d", countryCode: "419", sdk: "s", appVersion: "1", now: now))["country_code"])
        XCTAssertNil(dict(Countly.base(deviceId: "d", countryCode: nil, sdk: "s", appVersion: "1", now: now))["country_code"])
    }

    func testSessionsAndEvents() throws {
        let base = Countly.base(deviceId: "d", countryCode: "US", sdk: "s", appVersion: "1", now: now, timeZone: tz)
        let begin = Countly.beginSession(base, metrics: ["_os": "iOS", "_app_version": "2.0.125"])
        XCTAssertEqual(begin["begin_session"], "1")
        let metrics = try AppJson.parse(Data(begin["metrics"]!.str()!.utf8))
        XCTAssertEqual(metrics["_os"].str(), "iOS")
        XCTAssertEqual(metrics["_app_version"].str(), "2.0.125")

        let end = Countly.endSession(base, seconds: 42)
        XCTAssertEqual(end["end_session"], "1")
        XCTAssertEqual(end["session_duration"], "42")
        XCTAssertEqual(Countly.sessionDuration(base, seconds: 60)["session_duration"], "60")

        let e = Countly.event("api_error", segmentation: ["endpoint": "/r/{sub}/hot", "status": 503, "skip": .null], now: now, timeZone: tz)
        XCTAssertEqual(e["key"].str(), "api_error")
        XCTAssertEqual(e["count"], 1)
        XCTAssertEqual(e["segmentation"]?["endpoint"].str(), "/r/{sub}/hot")
        XCTAssertEqual(e["segmentation"]?["status"], 503)
        XCTAssertNil(e["segmentation"]?["skip"])
        XCTAssertNil(e["dur"])
        XCTAssertEqual(Countly.event("thread_load", now: now, dur: 1.5)["dur"], 1.5)
        XCTAssertNil(Countly.event("x", now: now)["segmentation"])

        let events = try AppJson.parse(Data(Countly.events(base, [e])["events"]!.str()!.utf8))
        XCTAssertEqual(events.arr()?.count, 1)
    }

    func testLoginMethodIsACustomUserProperty() throws {
        let r = Countly.userDetails(Countly.base(deviceId: "d", countryCode: "US", sdk: "s", appVersion: "1", now: now), custom: ["login_method": "website"])
        let details = try AppJson.parse(Data(r["user_details"]!.str()!.utf8))
        XCTAssertEqual(details.obj()?.keys.sorted(), ["custom"]) // nothing about the person
        XCTAssertEqual(details["custom"]?["login_method"].str(), "website")
        XCTAssertEqual(r["ip_address"], "0.0.0.0")
    }

    func testBulkBodyIsAFormWithTheRequests() throws {
        let base = Countly.base(deviceId: "d", countryCode: "US", sdk: "s", appVersion: "1", now: now)
        let body = Countly.bulkBody([Countly.sessionDuration(base, seconds: 5), Countly.endSession(base, seconds: 7)])
        var form: [String: String] = [:]
        for pair in body.split(separator: "&") {
            let kv = pair.split(separator: "=", maxSplits: 1).map(String.init)
            form[kv[0]] = kv[1].removingPercentEncoding
        }
        XCTAssertEqual(form["app_key"], Countly.appKey)
        let requests = try AppJson.parse(Data(form["requests"]!.utf8))
        XCTAssertEqual(requests.arr()?.count, 2)
        XCTAssertEqual(requests[1]["session_duration"].str(), "7")
    }

    func testEndpointsLoseNamesIdsAndQueries() {
        XCTAssertEqual(Countly.endpointTemplate("/r/AskReddit/hot"), "/r/{sub}/hot")
        XCTAssertEqual(Countly.endpointTemplate("/r/pics/comments/1abc2de/my_cat_photo/"), "/r/{sub}/comments/{id}/{slug}")
        XCTAssertEqual(Countly.endpointTemplate("/comments/1abc2de"), "/comments/{id}")
        XCTAssertEqual(Countly.endpointTemplate("/user/some_person/about"), "/user/{user}/about")
        XCTAssertEqual(Countly.endpointTemplate("/api/multi/user/me/m/news"), "/api/multi/user/{user}/m/{multi}")
        XCTAssertEqual(Countly.endpointTemplate("/by_id/t3_a1b2c,t3_d4e5f"), "/by_id/{ids}")
        XCTAssertEqual(Countly.endpointTemplate("/search?q=private+words"), "/search")
        XCTAssertEqual(Countly.endpointTemplate("/svc/shreddit/feeds/home-feed"), "/svc/shreddit/feeds/home-feed")
        XCTAssertEqual(Countly.endpointTemplate("/api/t1_abc99"), "/api/{id}")
        XCTAssertEqual(Countly.endpointTemplate(URL(string: "https://oauth.reddit.com/r/pics/hot?after=t3_x1")!.path), "/r/{sub}/hot")
        XCTAssertEqual(Countly.endpointTemplate("/"), "/")
        XCTAssertEqual(Countly.endpointTemplate("/api/v1/AskReddit/post_requirements.json"), "/api/v1/{sub}/post_requirements.json")
    }

    func testMediaHostsAndProvidersAreOnlyKinds() {
        XCTAssertEqual(Countly.mediaHostKind("i.redd.it"), "reddit_image")
        XCTAssertEqual(Countly.mediaHostKind("external-preview.redd.it"), "reddit_preview")
        XCTAssertEqual(Countly.mediaHostKind("v.redd.it"), "reddit_video")
        XCTAssertEqual(Countly.mediaHostKind("i.imgur.com"), "imgur")
        XCTAssertEqual(Countly.mediaHostKind("media.redgifs.com"), "redgifs")
        XCTAssertEqual(Countly.mediaHostKind("example.org"), "other")
        XCTAssertEqual(Countly.mediaHostKind(nil), "unknown")
        XCTAssertEqual(Countly.providerHost("https://api.groq.com/openai/v1"), "api.groq.com")
        XCTAssertEqual(Countly.providerHost("http://localhost:11434/v1"), "localhost")
    }

    func testCrashTextLosesLinksAndNames() {
        let s = Countly.scrub("Error: failed https://oauth.reddit.com/r/pics/hot?x=1 for r/AskReddit by u/someone (t3_abc12)\n0 Ilay 0x1234 main + 10")
        XCTAssertFalse(s.contains("reddit.com"))
        XCTAssertFalse(s.contains("AskReddit"))
        XCTAssertFalse(s.contains("someone"))
        XCTAssertFalse(s.contains("t3_abc12"))
        XCTAssertTrue(s.contains("r/<name>") && s.contains("u/<name>") && s.contains("<url>") && s.contains("<id>"))
        XCTAssertTrue(s.contains("0 Ilay 0x1234 main + 10"))
    }

    func testThrottleCapsPerKindAndInAll() {
        let t = CountlyThrottle(perKey: 2, total: 3)
        XCTAssertTrue(t.allow("a"))
        XCTAssertTrue(t.allow("a"))
        XCTAssertFalse(t.allow("a"))
        XCTAssertTrue(t.allow("b"))
        XCTAssertFalse(t.allow("c")) // 3 in all
        t.reset()
        XCTAssertTrue(t.allow("a"))
    }

    func testQueueKeepsTheNewestWithinItsCap() {
        let file = FileManager.default.temporaryDirectory.appendingPathComponent("countly-\(UUID().uuidString).jsonl")
        defer { try? FileManager.default.removeItem(at: file) }
        let q = CountlyQueue(file: file, cap: 3)
        for n in 1...5 { q.add(Countly.request([("n", String(n))])) }
        XCTAssertEqual(q.count, 3)
        XCTAssertEqual(q.peek(10).map { $0["n"]?.str() }, ["3", "4", "5"])
        q.drop(2)
        XCTAssertEqual(q.peek(10).map { $0["n"]?.str() }, ["5"])
        // Read back from disk by a new queue (the app restarted).
        XCTAssertEqual(CountlyQueue(file: file, cap: 3).count, 1)
        q.clear()
        XCTAssertEqual(q.count, 0)
        XCTAssertFalse(FileManager.default.fileExists(atPath: file.path))
    }

    func testDurationBuckets() {
        XCTAssertEqual(Countly.durationBucket(120), "<0.5s")
        XCTAssertEqual(Countly.durationBucket(1_500), "1-2s")
        XCTAssertEqual(Countly.durationBucket(20_000), "8s+")
    }
}

final class TranslateTests: XCTestCase {
    func testBatchesKeepOrderAndRespectBothLimits() {
        let texts = ["aaaa", "bb", "cccccc", "d", "ee"]
        XCTAssertEqual(Translate.batches(texts, maxChars: 6, maxCount: 10), [["aaaa", "bb"], ["cccccc"], ["d", "ee"]])
        XCTAssertEqual(Translate.batches(texts, maxChars: 100, maxCount: 2), [["aaaa", "bb"], ["cccccc", "d"], ["ee"]])
        // A text longer than the limit goes alone.
        XCTAssertEqual(Translate.batches(["aaaa", "bb"], maxChars: 3, maxCount: 10), [["aaaa"], ["bb"]])
    }

    func testOldJavaLanguageCodesBecomeTheUsualOnes() {
        XCTAssertEqual(Translate.norm("iw"), "he")
        XCTAssertEqual(Translate.norm("in"), "id")
        XCTAssertEqual(Translate.norm("de"), "de")
    }
}

final class MediaLinksTests: XCTestCase {
    private func texts(_ s: [BodySegment]) -> [String] {
        s.map {
            switch $0 {
            case .text(let t): return "T:\(t)"
            case .media(let u): return "M:\(u.absoluteString)"
            }
        }
    }

    func testAParagraphThatIsOnlyAMediaLinkBecomesMediaInPlace() {
        let body = "Look at this\n\nhttps://preview.redd.it/abc.png?width=640&s=x\n\nThat's it"
        XCTAssertEqual(texts(bodySegments(body, [:], 10)), ["T:Look at this", "M:https://preview.redd.it/abc.png?width=640&s=x", "T:That's it"])
    }

    func testMarkdownLinkToAnImageCountsAsALoneMediaParagraph() {
        XCTAssertEqual(texts(bodySegments("[image](https://i.redd.it/xyz.jpg)", [:], 10)), ["M:https://i.redd.it/xyz.jpg"])
    }

    func testUploadedMediaRefsResolveFromMediaMetadata() {
        let segs = texts(bodySegments("before ![img](abc123) after", ["abc123": "https://i.redd.it/abc123.png"], 10))
        XCTAssertEqual(segs, ["T:before", "M:https://i.redd.it/abc123.png", "T:after"])
    }

    func testMediaInsideASentenceFollowsItsParagraphAndPlainLinksStayText() {
        let body = "see https://i.redd.it/a.jpg here and https://example.com"
        XCTAssertEqual(texts(bodySegments(body, [:], 10)), ["T:see https://i.redd.it/a.jpg here and https://example.com", "M:https://i.redd.it/a.jpg"])
    }

    func testMediaCountIsCapped() {
        let body = (1...5).map { "https://i.redd.it/\($0).jpg" }.joined(separator: "\n\n")
        let media = bodySegments(body, [:], 2).filter { if case .media = $0 { return true } else { return false } }
        XCTAssertEqual(media.count, 2)
    }

    func testAnEmbeddedRedditVideoLinkIsItsVReddItVideo() {
        XCTAssertEqual(inlineRedditVideo(URL(string: "https://reddit.com/link/pdnkxg6/video/pom8yboslath1/player")!)?.absoluteString, "https://v.redd.it/pom8yboslath1")
        XCTAssertNil(inlineRedditVideo(URL(string: "https://www.reddit.com/r/videos/comments/abc/x/")!))
        XCTAssertEqual(resolveVideoUrl("https://reddit.com/link/pdnkxg6/video/pom8yboslath1/player"), "https://v.redd.it/pom8yboslath1/HLSPlaylist.m3u8")
        XCTAssertEqual(resolveVideoUrl("https://v.redd.it/abc"), "https://v.redd.it/abc/HLSPlaylist.m3u8")
        XCTAssertEqual(resolveVideoUrl("https://i.imgur.com/a.gifv"), "https://i.imgur.com/a.mp4")
    }

    func testAnInvalidOrMissingGiphyEntryFallsBackToGiphysOwnCopy() {
        let segs = texts(bodySegments("I could've taken him down!\n![gif](giphy|7AoJzTRD1WzOU)", [:], 3))
        XCTAssertEqual(segs, ["T:I could've taken him down!", "M:https://media.giphy.com/media/7AoJzTRD1WzOU/giphy.webp"])
        XCTAssertNil(giphyUrl("abc123"))
        XCTAssertEqual(giphyUrl("giphy|x1|downsized"), "https://media.giphy.com/media/x1/giphy.webp")
    }

    func testBodiesKeepTheirMarkdownStructure() {
        let code = "Try:\n\n    val x = 1\n    val y = 2"
        XCTAssertEqual(texts(bodySegments(code, [:], 3)), ["T:\(code)"])
        // With media present, indentation of other paragraphs survives too.
        XCTAssertEqual(texts(bodySegments("Try:\n\n    code here\n\nhttps://i.redd.it/a.jpg", [:], 3)), ["T:Try:\n\n    code here", "M:https://i.redd.it/a.jpg"])
    }

    func testTextWithoutMedia() {
        XCTAssertEqual(textWithoutMedia("hello ![img](a)\n\nhttps://i.redd.it/x.jpg\n\nhttps://example.com\n\nbye"), "hello\n\nhttps://example.com\n\nbye")
    }
}

final class DeepLinksTests: XCTestCase {
    private func route(_ s: String) -> Route? { routeForRedditUrl(URL(string: s)!) }

    func testRoutes() {
        XCTAssertEqual(route("https://redd.it/abc"), .post(subreddit: "_", postId: "abc"))
        XCTAssertEqual(route("https://www.reddit.com/r/pics/comments/abc/slug/def/"), .post(subreddit: "pics", postId: "abc", focusCommentId: "def"))
        XCTAssertEqual(route("https://reddit.com/comments/abc"), .post(subreddit: "_", postId: "abc"))
        XCTAssertEqual(route("https://www.reddit.com/gallery/abc"), .post(subreddit: "_", postId: "abc"))
        XCTAssertEqual(route("https://www.reddit.com/user/me/m/feed"), .multireddit(username: "me", name: "feed"))
        XCTAssertEqual(route("https://www.reddit.com/u/me"), .user(username: "me"))
        XCTAssertEqual(route("https://old.reddit.com/r/pics/"), .subreddit(name: "pics"))
        XCTAssertNil(route("https://www.reddit.com/r/pics/s/code"), "a share link must be resolved first")
        XCTAssertNil(route("https://example.com/r/pics"))
    }

    func testSearchLinksAndPagesWithoutAScreen() {
        XCTAssertEqual(route("https://www.reddit.com/search?q=cats+and+dogs"), .search(query: "cats and dogs"))
        XCTAssertEqual(route("https://www.reddit.com/r/pics/search/?q=cats&restrict_sr=1"), .search(subreddit: "pics", query: "cats"))
        XCTAssertNil(route("https://www.reddit.com/search"))
        XCTAssertEqual(route("https://www.reddit.com/r/pics/search"), .subreddit(name: "pics"))
        XCTAssertEqual(route("https://www.reddit.com/r/pics/top/"), .subreddit(name: "pics"))
        XCTAssertNil(route("https://www.reddit.com/r/pics/wiki/index"))
        XCTAssertNil(route("https://www.reddit.com/r/pics/about/rules"))
        XCTAssertNil(route("https://www.reddit.com/r/pics/submit"))
        XCTAssertEqual(route("https://www.reddit.com/user/me/submitted"), .user(username: "me"))
    }

    func testShareLinks() {
        XCTAssertTrue(isShareLink(URL(string: "https://www.reddit.com/r/pics/s/abc")!))
        XCTAssertTrue(isShareLink(URL(string: "https://www.reddit.com/u/me/s/abc")!))
        XCTAssertFalse(isShareLink(URL(string: "https://www.reddit.com/r/pics/comments/abc")!))
        XCTAssertFalse(isShareLink(URL(string: "https://example.com/r/pics/s/abc")!))
    }

    func testHosts() {
        XCTAssertTrue(isRedditHost("REDDIT.com"))
        XCTAssertTrue(isRedditHost("v.redd.it"))
        XCTAssertFalse(isRedditHost("notreddit.com"))
        XCTAssertFalse(isRedditHost(nil))
        XCTAssertTrue(isRedditMediaHost("i.redd.it"))
        XCTAssertFalse(isRedditMediaHost("redd.it"))
    }
}

final class WebTokenTests: XCTestCase {
    private let now = 1_800_000_000_000

    func testReadsReplacesAddsAndRemovesCookiesInAHeader() {
        let h = "loid=1; token_v2=old; reddit_session=s"
        XCTAssertEqual(cookieValue(h, "token_v2"), "old")
        XCTAssertNil(cookieValue(h, "csrf_token"))
        XCTAssertEqual(withCookie(h, "token_v2", "new"), "loid=1; token_v2=new; reddit_session=s")
        XCTAssertEqual(withCookie(h, "token_v2", nil), "loid=1; reddit_session=s")
        XCTAssertEqual(withCookie(h, "csrf_token", "c"), "loid=1; token_v2=old; reddit_session=s; csrf_token=c")
    }

    func testATokenExpiringSoonMissingOrUnreadableNeedsRenewing() {
        func header(_ exp: Int) -> String { "reddit_session=s; token_v2=\(jwt(#"{"exp":\#(exp / 1000),"lid":"t2_x"}"#))" }
        XCTAssertFalse(needsNewToken(header(now + 20 * 3_600_000), now: now))
        XCTAssertTrue(needsNewToken(header(now + 2 * 60_000), now: now))
        XCTAssertTrue(needsNewToken(header(now - 3 * 86_400_000), now: now))
        XCTAssertTrue(needsNewToken("reddit_session=s", now: now))
        XCTAssertTrue(needsNewToken("token_v2=garbage", now: now))
    }

    func testRedditsExpiryHasAFractionOfASecond() {
        XCTAssertEqual(tokenExpiry(jwt(#"{"exp":1793307492.7951}"#)), 1_793_307_492_795)
    }

    func testSetCookieHeadersUpdateTheHeaderAndDeletedCookiesDropOut() {
        XCTAssertEqual(
            mergeSetCookies("loid=1; reddit_session=s", [
                "token_v2=fresh; Domain=.reddit.com; Path=/; Max-Age=86400; Secure",
                "csrf_token=c; Path=/",
                "loid=; Max-Age=0",
            ]),
            "reddit_session=s; token_v2=fresh; csrf_token=c"
        )
    }

    func testReadsTheAccountARedditSessionBelongsTo() {
        XCTAssertEqual(sessionAccount("loid=1; reddit_session=\(jwt(#"{"sub":"t2_abc","exp":1}"#))"), "t2_abc")
        XCTAssertNil(sessionAccount("loid=1; reddit_session=opaque"))
        XCTAssertNil(sessionAccount("loid=1"))
    }

    // URLSession joins repeated Set-Cookie headers with ", ", and a cookie's Expires has a comma of its own.
    func testJoinedSetCookieHeadersSplitBackApart() {
        let joined = "token_v2=fresh; Expires=Thu, 01 Jan 2027 00:00:00 GMT; Path=/, loid=; Max-Age=0, csrf_token=c; Secure"
        let res = HTTPURLResponse(url: URL(string: "https://www.reddit.com/")!, statusCode: 200, httpVersion: nil, headerFields: ["Set-Cookie": joined])!
        XCTAssertEqual(setCookies(res), ["token_v2=fresh; Expires=Thu, 01 Jan 2027 00:00:00 GMT; Path=/", "loid=; Max-Age=0", "csrf_token=c; Secure"])
        XCTAssertEqual(mergeSetCookies("loid=1", setCookies(res)), "token_v2=fresh; csrf_token=c")
    }
}

final class RedgifsTests: XCTestCase {
    func testClipIds() {
        XCTAssertEqual(Redgifs.id("https://www.redgifs.com/watch/SomeClip"), "someclip")
        XCTAssertEqual(Redgifs.id("https://redgifs.com/ifr/abc"), "abc")
        XCTAssertEqual(Redgifs.id("https://i.redgifs.com/i/abc-mobile.jpg"), "abc")
        XCTAssertNil(Redgifs.id("https://example.com/watch/abc"))
        XCTAssertNil(Redgifs.id("https://redgifs.com/users/abc/x"))
    }
}

/// Autoplay videos: Off / On Wi-Fi only / Always, from the old switch and the new pref.
final class AutoplayModeTests: XCTestCase {
    func testTheOldSwitchKeepsItsMeaning() {
        // Before "On Wi-Fi only" there was no autoplayWifiOnly: it reads false.
        XCTAssertEqual(AutoplayMode(media: true, wifiOnly: false), .always)
        XCTAssertEqual(AutoplayMode(media: false, wifiOnly: false), .off)
        XCTAssertEqual(AutoplayMode(media: false, wifiOnly: true), .off)
        XCTAssertEqual(AutoplayMode(media: true, wifiOnly: true), .wifi)
    }

    func testWifiOnlyPlaysOnAnUnmeteredNetworkOnly() {
        XCTAssertTrue(AutoplayMode.wifi.allows(unmetered: true))
        XCTAssertFalse(AutoplayMode.wifi.allows(unmetered: false))
        XCTAssertTrue(AutoplayMode.always.allows(unmetered: false))
        XCTAssertFalse(AutoplayMode.off.allows(unmetered: true))
    }
}

/// Pictures by account id (#185, and posters on cards #270).
final class UserIconsTests: XCTestCase {
    func testNamesMapToPicturesUsersWithoutOneAreLeftOut() {
        let found = RedditRepository.parseUserIcons(json(#"""
        {
          "t2_a": { "name": "Alice", "profile_img": "https://styles.redditmedia.com/a.png?width=256&amp;s=x" },
          "t2_b": { "name": "bob", "profile_img": "" },
          "t2_c": { "profile_img": "https://example.com/c.png" }
        }
        """#))
        XCTAssertEqual(found, ["alice": "https://styles.redditmedia.com/a.png?width=256&s=x"])
    }

    func testAPostCarriesItsAuthorsAccountId() {
        XCTAssertEqual(Post.fromData(json(#"{ "id": "p1", "title": "t", "author": "Alice", "author_fullname": "t2_a" }"#)).authorFullname, "t2_a")
        XCTAssertEqual(Post.fromData(json(#"{ "id": "p2", "title": "t" }"#)).authorFullname, "")
    }
}
