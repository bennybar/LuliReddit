import XCTest
@testable import Ilay

final class AuthorFlairTests: XCTestCase {
    private func flair(_ s: String) -> UserFlair? { flairOf(json(s), "author") }
    private func linkFlair(_ s: String) -> UserFlair? { flairOf(json(s), "link") }

    func testRichtextKeepsTextAndEmojiInOrder() {
        let f = flair(#"{"author_flair_richtext":[{"e":"emoji","a":":watch:","u":"https://emoji.redditmedia.com/w.png"},{"e":"text","t":" Galaxy Watch Ultra "}],"author_flair_text":":watch: Galaxy Watch Ultra"}"#)!
        XCTAssertEqual(f.parts, [FlairPart(emojiUrl: "https://emoji.redditmedia.com/w.png"), FlairPart(text: " Galaxy Watch Ultra")])
        XCTAssertEqual(f.text, "Galaxy Watch Ultra")
    }

    func testEmojiOnlyFlairIsKept() {
        XCTAssertEqual(flair(#"{"author_flair_richtext":[{"e":"emoji","a":":x:","u":"https://e/x.png"}],"author_flair_text":":x:"}"#)!.parts, [FlairPart(emojiUrl: "https://e/x.png")])
    }

    func testPlainTextLosesItsEmojiCodes() {
        XCTAssertEqual(flair(#"{"author_flair_text":":mod: Moderator"}"#)!.text, "Moderator")
    }

    func testNoFlairIsNil() {
        XCTAssertNil(flair(#"{"author_flair_text":null}"#))
        XCTAssertNil(flair(#"{"author_flair_text":":x:"}"#))
    }

    func testAPostsFlairKeepsItsImages() {
        let f = linkFlair(#"{"link_flair_richtext":[{"e":"emoji","a":":a16:","u":"https://emoji.redditmedia.com/a.png"},{"e":"text","t":" Android 16"}],"link_flair_text":":a16: Android 16"}"#)!
        XCTAssertEqual(f.parts, [FlairPart(emojiUrl: "https://emoji.redditmedia.com/a.png"), FlairPart(text: " Android 16")])
    }

    func testPlainFlairTextLosesItsEmojiCodes() {
        XCTAssertEqual(linkFlair(#"{"link_flair_text":":Discussion: Discussion"}"#)!.text, "Discussion")
        XCTAssertEqual(linkFlair(#"{"link_flair_text":":q:  Help   :x_y-1: me"}"#)!.text, "Help me")
        XCTAssertEqual(linkFlair(#"{"link_flair_text":"10:30 AM"}"#)!.text, "10:30 AM")
        XCTAssertNil(linkFlair(#"{"link_flair_text":":star:"}"#))
    }
}

final class CrosspostAndStubTests: XCTestCase {
    func testAnIReddItGifHintedAsAnImageIsAGifWithRedditsMp4Copy() {
        // #265: no reddit_video_preview, the mp4 only in the preview variants.
        let p = Post.fromData(json(#"""
        {
          "id": "x5", "title": "Y'all asked for it", "url": "https://i.redd.it/5h9y0fyi4n3i1.gif",
          "domain": "i.redd.it", "post_hint": "image",
          "preview": { "images": [ {
            "source": { "url": "https://preview.redd.it/5h9y0fyi4n3i1.gif?format=png8&s=a", "width": 720, "height": 480 },
            "variants": {
              "gif": { "source": { "url": "https://preview.redd.it/5h9y0fyi4n3i1.gif?s=b" } },
              "mp4": { "source": { "url": "https://preview.redd.it/5h9y0fyi4n3i1.gif?format=mp4&s=c" } }
            }
          } ] }
        }
        """#))
        XCTAssertEqual(p.type, .gif)
        XCTAssertEqual(p.gifMp4Url, "https://preview.redd.it/5h9y0fyi4n3i1.gif?format=mp4&s=c")
    }

    func testACrosspostOfATextPostShowsTheOriginalsTextButStaysALinkPost() {
        let p = Post.fromData(json(#"""
        {
          "id": "x2", "title": "Audio book app suggestion.", "subreddit": "audiobookshelf",
          "url": "/r/audiobooks/comments/abc/audio_book_app_suggestion/", "is_self": false, "selftext": "",
          "crosspost_parent_list": [
            { "id": "abc", "subreddit": "audiobooks", "is_self": true, "selftext": "Can you suggest a good app?",
              "url": "https://www.reddit.com/r/audiobooks/comments/abc/audio_book_app_suggestion/" }
          ]
        }
        """#))
        XCTAssertEqual(p.type, .selfPost)
        XCTAssertEqual(p.selftext, "Can you suggest a good app?")
        XCTAssertEqual(p.crosspostFrom, "audiobooks")
        XCTAssertEqual(p.crosspostId, "abc")
        XCTAssertFalse(p.isSelf, "not editable as the user's own text")
    }

    // A crosspost of a profile post, as a listing sends it when it leaves out
    // `crosspost_parent_list`: only the original's fullname and permalink.
    private let child = #"""
    { "id": "x9", "name": "t3_x9", "title": "Dumb prize indeed...", "subreddit": "WinStupidPrizes",
      "subreddit_name_prefixed": "r/WinStupidPrizes", "author": "jackal-molotov", "score": 120, "num_comments": 14,
      "permalink": "/r/WinStupidPrizes/comments/x9/dumb_prize_indeed/", "is_self": false, "selftext": "",
      "domain": "reddit.com", "url": "/user/jackal-molotov/comments/1xoodhe/deserved/",
      "crosspost_parent": "t3_1xoodhe" }
    """#
    private let parent = #"""
    { "id": "1xoodhe", "name": "t3_1xoodhe", "title": "Deserved", "subreddit": "u_jackal-molotov",
      "is_self": false, "is_video": true, "domain": "v.redd.it", "url": "https://v.redd.it/abc123",
      "post_hint": "hosted:video", "thumbnail": "https://b.thumbs.redditmedia.com/t.jpg",
      "media": { "reddit_video": { "hls_url": "https://v.redd.it/abc123/HLSPlaylist.m3u8", "fallback_url": "https://v.redd.it/abc123/CMAF_720.mp4" } },
      "preview": { "images": [ { "source": { "url": "https://preview.redd.it/p.jpg", "width": 720, "height": 1280 }, "resolutions": [] } ] } }
    """#

    func testACrosspostWithoutItsParentListIsRecognisedByCrosspostParent() {
        let p = Post.fromData(json(child))
        XCTAssertEqual(p.crosspostParent, "t3_1xoodhe")
        XCTAssertNil(p.crosspostId)
        XCTAssertTrue(p.missingCrosspostParent)
        XCTAssertEqual(p.type, .link)
    }

    func testMergingTheFetchedParentGivesTheSamePostAsTheParentList() {
        let withList = json(String(child.dropLast()) + #","crosspost_parent_list": [\#(parent)] }"#)
        let merged = Post.fromData(Post.withCrosspostParent(json(child), json(parent)))
        XCTAssertEqual(merged, Post.fromData(withList))
        XCTAssertFalse(merged.missingCrosspostParent)
        XCTAssertEqual(merged.type, .video)
        XCTAssertEqual(merged.hlsUrl, "https://v.redd.it/abc123/HLSPlaylist.m3u8")
        XCTAssertEqual(merged.previewUrl, "https://preview.redd.it/p.jpg")
        XCTAssertEqual(merged.crosspostFrom, "u_jackal-molotov")
        XCTAssertEqual(merged.crosspostId, "1xoodhe")
        // The crosspost's own title, place, author and counts stay.
        XCTAssertEqual(merged.title, "Dumb prize indeed...")
        XCTAssertEqual(merged.subreddit, "WinStupidPrizes")
        XCTAssertEqual(merged.author, "jackal-molotov")
        XCTAssertEqual(merged.score, 120)
        XCTAssertEqual(merged.numComments, 14)
        // The feed shows it in place once the original has loaded.
        let listed = Post.fromData(json(child)).with { $0.feedReason = "Popular" }
        XCTAssertEqual(Crossposts.merged(listed, in: [listed.id: merged]), merged.with { $0.feedReason = "Popular" })
    }

    func testLinksToRedditPostsOpenInTheApp() {
        XCTAssertEqual(redditPostRoute("/r/pics/comments/abc/a_title/"), .post(subreddit: "pics", postId: "abc"))
        XCTAssertEqual(redditPostRoute("/user/jackal-molotov/comments/1xoodhe/deserved/"), .post(subreddit: "_", postId: "1xoodhe"))
        XCTAssertEqual(redditPostRoute("https://www.reddit.com/r/pics/comments/abc/a_title/"), .post(subreddit: "pics", postId: "abc"))
        XCTAssertEqual(redditPostRoute("https://reddit.com/user/jackal-molotov/comments/1xoodhe/deserved/"), .post(subreddit: "_", postId: "1xoodhe"))
        XCTAssertEqual(redditPostRoute("https://old.reddit.com/comments/abc"), .post(subreddit: "_", postId: "abc"))
        XCTAssertEqual(redditPostRoute("https://redd.it/abc"), .post(subreddit: "_", postId: "abc"))
        XCTAssertNil(redditPostRoute("https://www.reddit.com/r/pics/"))
        XCTAssertNil(redditPostRoute("https://i.redd.it/abc.jpg"))
        XCTAssertNil(redditPostRoute("https://v.redd.it/abc"))
        XCTAssertNil(redditPostRoute("https://example.com/r/pics/comments/abc/"))
        XCTAssertNil(redditPostRoute(""))
        let p = Post.fromData(json(child))
        XCTAssertEqual(redditLinkLabel(p.with { $0.url = "/r/pics/comments/abc/x/" }), "Crossposted from r/pics")
        XCTAssertEqual(redditLinkLabel(p), "Reddit post")
        XCTAssertNil(redditLinkLabel(p.with { $0.url = "https://example.com/a" }))
    }

    // A "repost": a link post whose url is a share link to the profile post.
    private let shareChild = #"""
    { "id": "y7", "name": "t3_y7", "title": "Dumb prize indeed...", "subreddit": "WinStupidPrizes",
      "author": "jackal-molotov", "score": 88, "num_comments": 9, "is_self": false, "selftext": "",
      "domain": "reddit.com", "url": "https://www.reddit.com/u/jackal-molotov/s/EsXFnpHs3G" }
    """#

    func testALinkPostToAShareLinkIsFlaggedForItsOriginal() {
        let p = Post.fromData(json(shareChild))
        XCTAssertEqual(p.type, .link)
        XCTAssertTrue(p.shareLink)
        XCTAssertTrue(p.missingCrosspostParent, "joins the per-page by_id batch once resolved")
        XCTAssertNil(p.crosspostParent)
        // Not share links: a permalink, another site.
        XCTAssertFalse(Post.fromData(json(child)).shareLink)
        XCTAssertFalse(p.with { $0.url = "https://example.com/a/b/s/c" }.shareLink)
    }

    func testAnUnresolvedShareLinkIsARedditPostOpenedViaOpenLink() {
        let p = Post.fromData(json(shareChild))
        // No route of its own (must be resolved first), so taps go through openLink, which resolves it.
        XCTAssertNil(redditPostRoute(p.url))
        XCTAssertEqual(redditLinkLabel(p), "Reddit post")
    }

    func testAResolvedShareLinkMergesIntoACrosspostOfTheOriginal() {
        // What resolveShareLink returns for it; its post id is the one fetched in the page's batch.
        guard case let .post(_, id, _)? = redditPostRoute("https://www.reddit.com/user/jackal-molotov/comments/1xoodhe/deserved/") else { return XCTFail() }
        let fullname = "t3_\(id)"
        XCTAssertEqual(fullname, "t3_1xoodhe")
        let merged = Post.fromData(Post.withCrosspostParent(json(shareChild), json(parent), fullname: fullname))
        XCTAssertFalse(merged.shareLink)
        XCTAssertFalse(merged.missingCrosspostParent)
        XCTAssertEqual(merged.type, .video)
        XCTAssertEqual(merged.hlsUrl, "https://v.redd.it/abc123/HLSPlaylist.m3u8")
        XCTAssertEqual(merged.crosspostFrom, "u_jackal-molotov")
        XCTAssertEqual(merged.crosspostId, "1xoodhe")
        XCTAssertEqual(merged.crosspostParent, fullname)
        XCTAssertEqual(merged.title, "Dumb prize indeed...")
        XCTAssertEqual(merged.subreddit, "WinStupidPrizes")
        XCTAssertEqual(merged.author, "jackal-molotov")
        XCTAssertEqual(merged.score, 88)
        XCTAssertEqual(merged.numComments, 9)
        // The card shows it in place once the original has loaded.
        let listed = Post.fromData(json(shareChild))
        XCTAssertEqual(Crossposts.merged(listed, in: [listed.id: merged]), merged)
    }

    func testContinueThisThreadStubsGetUniqueIds() {
        func stub(_ parent: String) -> Comment {
            Comment.fromChild(json(#"{"kind": "more", "data": {"id": "_", "name": "t1__", "parent_id": "\#(parent)", "count": 0, "children": []}}"#), 9)
        }
        let a = stub("t1_aaa")
        let b = stub("t1_bbb")
        XCTAssertNotEqual(a.fullname, b.fullname)
        XCTAssertEqual(a.parentId, "t1_aaa")
        XCTAssertEqual(a.moreChildren, [])
    }
}

final class PostPollTests: XCTestCase {
    private func p(_ poll: String) -> Post {
        Post.fromData(json(#"{"id":"p1","title":"Poll","subreddit":"polls","permalink":"/r/polls/comments/p1/poll/","poll_data":\#(poll)}"#))
    }

    func testBeforeVotingOptionsOnlyNoResults() {
        let x = p(#"{"options":[{"id":"11","text":"Yes"},{"id":"12","text":"No"}],"user_selection":null}"#)
        XCTAssertEqual(x.pollOptions, ["Yes", "No"])
        XCTAssertEqual(x.pollVotes, [])
        XCTAssertNil(x.pollChoice)
    }

    func testAfterVotingCountsAndYourChoiceLineUpWithTheOptions() {
        let x = p(#"{"options":[{"id":"11","text":"Yes","vote_count":30},{"id":"x","text":""},{"id":"12","text":"No","vote_count":10}],"user_selection":"12"}"#)
        XCTAssertEqual(x.pollOptions, ["Yes", "No"])
        XCTAssertEqual(x.pollVotes, [30, 10])
        XCTAssertEqual(x.pollChoice, 1)
    }
}

/// Port of test/post_video_detection_test.dart.
final class PostVideoDetectionTests: XCTestCase {
    func testACrosspostedVReddItVideoIsAVideoNotALink() {
        // Shape of a real crosspost: no media of its own, the video on the parent.
        let p = Post.fromData(json(#"""
        { "id": "x1", "title": "Crossposted clip", "subreddit": "funny", "url": "https://v.redd.it/abc123",
          "domain": "v.redd.it", "is_video": false, "media": null,
          "crosspost_parent_list": [ { "subreddit": "videos", "is_video": true,
            "media": { "reddit_video": { "hls_url": "https://v.redd.it/abc123/HLSPlaylist.m3u8?a=1",
              "fallback_url": "https://v.redd.it/abc123/DASH_720.mp4" } } } ] }
        """#))
        XCTAssertEqual(p.type, .video)
        XCTAssertEqual(p.hlsUrl, "https://v.redd.it/abc123/HLSPlaylist.m3u8?a=1")
        XCTAssertEqual(p.fallbackVideoUrl, "https://v.redd.it/abc123/DASH_720.mp4")
    }

    func testACrosspostedGalleryIsAGallery() {
        let p = Post.fromData(json(#"""
        { "id": "x2", "title": "Crossposted gallery", "url": "https://www.reddit.com/gallery/g1",
          "crosspost_parent_list": [ { "gallery_data": { "items": [ { "media_id": "m1" } ] },
            "media_metadata": { "m1": { "s": { "u": "https://preview.redd.it/m1.jpg", "x": 800, "y": 600 } } } } ] }
        """#))
        XCTAssertEqual(p.type, .gallery)
        XCTAssertEqual(p.gallery.map(\.url), ["https://preview.redd.it/m1.jpg"])
    }

    func testABareVReddItLinkWithNoMetadataGetsItsHlsStream() {
        let p = Post.fromData(json(#"{ "id": "x3", "title": "Bare link", "url": "https://v.redd.it/zzz999", "domain": "v.redd.it" }"#))
        XCTAssertEqual(p.type, .video)
        XCTAssertEqual(p.hlsUrl, "https://v.redd.it/zzz999/HLSPlaylist.m3u8")
    }

    func testAnOrdinaryLinkIsStillALink() {
        let p = Post.fromData(json(#"{ "id": "x4", "title": "Article", "url": "https://example.com/story", "domain": "example.com" }"#))
        XCTAssertEqual(p.type, .link)
        XCTAssertNil(p.hlsUrl)
    }
}

final class PostParsingTests: XCTestCase {
    func testAFullListingPost() {
        let p = Post.fromData(json(#"""
        { "id": "abc", "name": "t3_abc", "title": "  Hi  ", "subreddit": "pics", "subreddit_name_prefixed": "r/pics",
          "author": "me", "score": 5, "num_comments": 2, "upvote_ratio": 0.9, "created_utc": 1700000000.0,
          "permalink": "/r/pics/comments/abc/hi/", "url": "https://i.redd.it/a.jpg", "domain": "i.redd.it",
          "likes": true, "thumbnail": "self", "link_flair_text": "  ", "suggested_sort": "qa",
          "sr_detail": {"community_icon": "https://x/i.png?a=1&amp;b=2", "icon_img": ""},
          "preview": {"images": [{"source": {"url": "https://p/full.jpg", "width": 2000, "height": 1000},
            "resolutions": [{"url": "https://p/s.jpg", "width": 320}, {"url": "https://p/m.jpg", "width": 640}, {"url": "https://p/l.jpg", "width": 1080}],
            "variants": {"nsfw": {"resolutions": [{"url": "https://p/b1.jpg", "width": 108}, {"url": "https://p/b2.jpg", "width": 320}]}}}]} }
        """#))
        XCTAssertEqual(p.title, "Hi")
        XCTAssertEqual(p.createdUtc, 1_700_000_000_000)
        XCTAssertEqual(p.likes, true)
        XCTAssertNil(p.thumbnailUrl)
        XCTAssertNil(p.linkFlairText)
        XCTAssertEqual(p.suggestedSort, "qa")
        XCTAssertEqual(p.subredditIcon, "https://x/i.png?a=1&b=2")
        XCTAssertEqual(p.previewUrl, "https://p/full.jpg")
        XCTAssertEqual(p.previewMedUrl, "https://p/m.jpg")
        XCTAssertEqual(p.blurredPreviewUrl, "https://p/b2.jpg")
        XCTAssertEqual(p.previewWidth, 2000)
        XCTAssertEqual(p.type, .image)
    }

    func testSnippetDropsMediaAndFollowsAnEdit() {
        let p = Post.fromData(json(#"{"id":"a","selftext":"hello\n\nhttps://i.redd.it/a.jpg"}"#))
        XCTAssertEqual(p.snippet, "hello")
        XCTAssertEqual(p.with { $0.selftext = "new https://x" }.snippet, "new https://x")
    }

    func testInboxItemRefs() {
        let i = InboxItem.fromChild(json(#"{"kind":"t1","data":{"name":"t1_c","type":"post_reply","context":"/r/pics/comments/abc/slug/c1/?context=3","author":"a","body":"b"}}"#))
        XCTAssertEqual(i.kind, .postReply)
        XCTAssertEqual(i.postRef?.subreddit, "pics")
        XCTAssertEqual(i.postRef?.postId, "abc")
        XCTAssertEqual(i.contextCommentId, "c1")
        let m = InboxItem.fromChild(json(#"{"kind":"t4","data":{"id":"x","subject":" Hi ","replies":{"data":{"children":[{"kind":"t4","data":{"id":"y"}}]}}}}"#))
        XCTAssertTrue(m.isMessage)
        XCTAssertEqual(m.fullname, "t4_x")
        XCTAssertEqual(m.subject, "Hi")
        XCTAssertEqual(m.replies.map(\.fullname), ["t4_y"])
    }

    func testUserAndSubredditCleanUrls() {
        let u = RedditUser.fromData(json(#"{"name":"me","icon_img":"https://x/a.png?s=1&amp;t=2","subreddit":{"banner_img":"","public_description":" d ","user_is_subscriber":true}}"#))
        XCTAssertEqual(u.iconUrl, "https://x/a.png")
        XCTAssertNil(u.bannerUrl)
        XCTAssertEqual(u.description, "d")
        XCTAssertTrue(u.following)
        let s = Subreddit.fromData(json(#"{"display_name":"pics","community_icon":"","icon_img":"https://x/b.png?a&amp;b"}"#))
        XCTAssertEqual(s.namePrefixed, "r/pics")
        XCTAssertEqual(s.iconUrl, "https://x/b.png?a&b")
        XCTAssertNil(s.userIsSubscriber)
    }

    func testMultireddit() {
        let m = Multireddit.fromData(json(#"{"name":"f","path":"/user/me/m/f/","subreddits":[{"name":"a"},{"name":""}],"icon_url":""}"#))
        XCTAssertEqual(m.displayName, "f")
        XCTAssertEqual(m.subreddits, ["a"])
        XCTAssertEqual(m.visibility, "private")
        XCTAssertNil(m.iconUrl)
    }
}

/// Port of test/comment_media_test.dart.
final class CommentMediaTests: XCTestCase {
    func testAGifOnlyCommentResolvesItsGiphyMedia() {
        let c = Comment.fromChild(json(#"""
        {"kind": "t1", "data": {
          "id": "c1", "name": "t1_c1", "author": "mrsir1987",
          "body": "![gif](giphy|3o7btPCcdNniyf0ArS|downsized)",
          "score": 6100, "created_utc": 1700000000,
          "media_metadata": {
            "giphy|3o7btPCcdNniyf0ArS|downsized": {
              "status": "valid", "e": "AnimatedImage", "m": "image/gif",
              "s": {"y": 200,
                    "gif": "https://external-preview.redd.it/abc.gif?width=200&amp;height=200&amp;s=x",
                    "mp4": "https://external-preview.redd.it/abc.gif?format=mp4&amp;s=y",
                    "x": 200},
              "t": "giphy", "id": "giphy|3o7btPCcdNniyf0ArS|downsized"
            },
            "emote|t5_2qh1i|1234": { "status": "valid", "e": "Image", "s": {"u": "https://reddit-econ.example/emote.png"} }
          }
        }}
        """#), 0)
        XCTAssertEqual(Array(c.media.keys), ["giphy|3o7btPCcdNniyf0ArS|downsized"])
        let segs = bodySegments(c.body, c.media, 3)
        guard segs.count == 1, case .media(let u) = segs[0] else { return XCTFail("\(segs)") }
        XCTAssertEqual(u.absoluteString, "https://external-preview.redd.it/abc.gif?width=200&height=200&s=x")
        XCTAssertTrue(isImageUrl(u))
        XCTAssertTrue(isGifUrl(u))
    }

    func testTextAroundAMediaRefIsKeptUnknownRefsAreLeftAlone() {
        let segs = bodySegments("lol ![gif](giphy|a) and ![img](missing)", ["giphy|a": "https://i.redd.it/a.gif"], 3)
        XCTAssertEqual(segs, [.text("lol"), .media(URL(string: "https://i.redd.it/a.gif")!), .text("and ![img](missing)")])
    }

    // The composer's inline photo lines carry a caption: `![img](id "caption")` (the post preview).
    func testAMediaRefWithACaptionIsMedia() {
        // Its upload address has no file extension, and is still media.
        let s3 = "https://reddit-uploaded-media.s3-accelerate.amazonaws.com/"
        let segs = bodySegments("A photo below:\n\n![img](bqs4 \"\")\n\nand ![img](x9 \"a caption\")", ["bqs4": s3 + "bqs4", "x9": s3 + "x9"], 3)
        XCTAssertEqual(segs, [.text("A photo below:"), .media(URL(string: s3 + "bqs4")!), .text("and"), .media(URL(string: s3 + "x9")!)])
        // The preview's local copy.
        let local = "file:///tmp/compose_media/4CD8"
        XCTAssertEqual(bodySegments("Look\n\n![img](a1 \"\")", ["a1": local], 3), [.text("Look"), .media(URL(string: local)!)])
    }
}
