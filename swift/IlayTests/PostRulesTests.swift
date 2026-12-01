import XCTest
@testable import Ilay

/// New post: the community's rules, Reddit's submit errors, gallery order, drafts.
final class PostRulesTests: XCTestCase {
    private func json(_ text: String) -> JsonElement { parseJsonOrNull(text)! }

    func testParsesRequirementsAndAbout() {
        let req = json("""
        {"is_flair_required": true, "title_text_min_length": 10, "title_text_max_length": 120,
         "title_required_strings": ["[Q]", "[A]"], "title_blacklisted_strings": ["help"],
         "body_restriction_policy": "required", "body_text_min_length": 20, "body_blacklisted_strings": ["spam"],
         "domain_blacklist": ["Bad.com"], "gallery_min_items": 3, "gallery_max_items": 6, "guidelines_text": "Be nice"}
        """)
        let about = json(#"{"submission_type": "any", "allow_images": true, "allow_galleries": false, "allow_videos": false, "original_content_tag_enabled": true, "submit_text": "Read the wiki"}"#)
        let r = PostRules.parse(requirements: req, about: about)
        XCTAssertTrue(r.flairRequired)
        XCTAssertEqual(r.titleMin, 10)
        XCTAssertEqual(r.titleMax, 120)
        XCTAssertEqual(r.titleRequired, ["[Q]", "[A]"])
        XCTAssertEqual(r.bodyPolicy, .required)
        XCTAssertEqual(r.domainBlacklist, ["bad.com"])
        XCTAssertEqual(r.galleryMin, 3)
        XCTAssertEqual(r.galleryMax, 6)
        XCTAssertTrue(r.ocEnabled)
        XCTAssertEqual(r.guidelines, "Be nice", "guidelines_text wins over submit_text")
        XCTAssertTrue(r.allows(.images, images: 1))
        XCTAssertFalse(r.allows(.images, images: 2), "no galleries")
        XCTAssertFalse(r.allows(.video))
    }

    func testSubmissionTypes() {
        let linkOnly = PostRules.parse(requirements: nil, about: json(#"{"submission_type": "link"}"#))
        XCTAssertFalse(linkOnly.allows(.text))
        XCTAssertTrue(linkOnly.allows(.link))
        let selfOnly = PostRules.parse(requirements: nil, about: json(#"{"submission_type": "self", "submit_text": " Rules "}"#))
        XCTAssertTrue(selfOnly.allows(.text))
        XCTAssertFalse(selfOnly.allows(.link))
        XCTAssertFalse(selfOnly.allows(.images))
        XCTAssertEqual(selfOnly.guidelines, "Rules")
        XCTAssertEqual(PostRules.parse(requirements: nil, about: nil), PostRules(), "nothing known: everything allowed")
    }

    func testProblems() {
        var r = PostRules()
        r.titleMin = 10
        r.titleRequired = ["[Q]"]
        r.titleBlacklist = ["help"]
        r.flairRequired = true
        r.bodyPolicy = .required
        r.domainWhitelist = ["youtube.com"]
        let fields = { (p: [PostProblem]) in p.map(\.field) }
        XCTAssertEqual(fields(r.problems(kind: .text, title: "help me", body: "", url: "", hasFlair: false, images: 0)),
                       [.title, .title, .title, .flair, .body])
        XCTAssertEqual(r.problems(kind: .text, title: "[q] a good long title", body: "text", url: "", hasFlair: true, images: 0), [], "required strings ignore case")
        XCTAssertEqual(fields(r.problems(kind: .link, title: "[Q] a good long title", body: "", url: "https://vimeo.com/1", hasFlair: true, images: 0)), [.url])
        XCTAssertEqual(r.problems(kind: .link, title: "[Q] a good long title", body: "", url: "https://m.youtube.com/watch", hasFlair: true, images: 0), [], "subdomains count")
        XCTAssertEqual(r.problems(kind: .text, title: "", body: "x", url: "", hasFlair: true, images: 0), [], "an empty title isn't checked yet")
        var g = PostRules()
        g.galleryMin = 3
        XCTAssertEqual(fields(g.problems(kind: .images, title: "t", body: "", url: "", hasFlair: false, images: 2)), [.media])
        XCTAssertEqual(g.problems(kind: .images, title: "t", body: "", url: "", hasFlair: false, images: 1), [], "one image is an image post")
        var noBody = PostRules()
        noBody.bodyPolicy = .notAllowed
        XCTAssertEqual(fields(noBody.problems(kind: .text, title: "t", body: "text", url: "", hasFlair: false, images: 0)), [.body])
        XCTAssertEqual(noBody.problems(kind: .link, title: "t", body: "text", url: "https://a.com", hasFlair: false, images: 0), [], "the body rule is for text posts")
    }

    func testSubmitErrors() {
        let body = json(#"{"json": {"errors": [["SUBMIT_VALIDATION_FLAIR_REQUIRED", "Your post must contain post flair.", "flair"], ["RATELIMIT", "Looks like you've been doing that a lot. Take a break for 5 minutes before trying again.", "ratelimit"]]}}"#)
        let errors = SubmitError.all(body)
        XCTAssertEqual(errors.count, 2)
        XCTAssertEqual(errors[0].target, .flair)
        XCTAssertEqual(errors[0].errorDescription, "This community needs a flair on every post: pick one.")
        XCTAssertEqual(errors[1].errorDescription, "Reddit wants you to wait 5 minutes before posting again.")
        XCTAssertNil(errors[1].target)
        XCTAssertEqual(SubmitError(code: "SUBMIT_VALIDATION_TITLE_BLACKLISTED_STRING", message: "Not that", field: "").target, .title)
        XCTAssertEqual(SubmitError(code: "SUBMIT_VALIDATION_BODY_REQUIRED", message: "", field: "").target, .body)
        XCTAssertEqual(SubmitError(code: "NO_TEXT", message: "we need something here", field: "title").errorDescription, "Add a title.")
        XCTAssertEqual(SubmitError(code: "SOMETHING_NEW", message: "Reddit's words", field: "").errorDescription, "Reddit's words")
        // Reddit's captcha answer for new accounts, from a real submit (2026-12-01).
        let captcha = SubmitError(code: "BAD_CAPTCHA", message: "That was a tricky one. Why don't you try that again.", field: "captcha")
        XCTAssertTrue(captcha.errorDescription?.hasPrefix("Reddit wants a captcha") == true)
        XCTAssertEqual(SubmitError(code: "ALREADY_SUB", message: "", field: "url").target, .url)
        XCTAssertEqual(SubmitError.wait(in: "Take a break for 1 minute before"), "1 minute")
        XCTAssertEqual(SubmitError.all(json(#"{"json": {"errors": []}}"#)), [])
    }

    func testGalleryOrderAndNewPostId() {
        XCTAssertEqual(movedItem(["a", "b", "c", "d"], from: 0, to: 2), ["b", "c", "a", "d"])
        XCTAssertEqual(movedItem(["a", "b", "c"], from: 2, to: 0), ["c", "a", "b"])
        XCTAssertEqual(movedItem(["a", "b"], from: 0, to: 5), ["a", "b"])
        XCTAssertEqual(newPostId(json(#"{"json": {"data": {"id": "t3_abc12"}}}"#)), "abc12")
        XCTAssertEqual(newPostId(json(#"{"json": {"data": {"url": "https://www.reddit.com/r/x/comments/zz9/title/"}}}"#)), "zz9")
        XCTAssertNil(newPostId(json(#"{"json": {"data": {}}}"#)))
    }

    func testKindsAndDraftKeys() {
        XCTAssertEqual(PostKind.stored(nil), .text)
        XCTAssertEqual(PostKind.stored(2), .images, "old Image")
        XCTAssertEqual(PostKind.stored(3), .images, "old Gallery")
        XCTAssertEqual(PostKind.stored(4), .video)
        XCTAssertEqual(PostDraftKey.of(" r/AskReddit "), "compose_post_askreddit")
        XCTAssertEqual(PostDraftKey.of(""), "compose_post")
        XCTAssertTrue(PostDraftKey.isPost("compose_post"))
        XCTAssertTrue(PostDraftKey.isPost("compose_post_pics"))
        XCTAssertFalse(PostDraftKey.isPost("compose_msg"))
    }

    func testDraftKeepsEverything() throws {
        let file = try ComposeFile.keep(MediaAttachment(bytes: Data([1, 2, 3]), filename: "a.png", mimeType: "image/png", isVideo: false))
        defer { file.delete() }
        var d = PostDraft()
        d.subreddit = "pics"
        d.title = "T"
        d.kind = .images
        d.flairId = "f1"
        d.flairText = "OC"
        d.nsfw = true
        d.oc = true
        d.sendReplies = false
        var captioned = file
        captioned.caption = "first"
        captioned.link = "https://a.com"
        d.images = [captioned]
        d.inlineUrls = ["abc": "https://s3/abc.png"]
        XCTAssertEqual(PostDraft.decode(d.encoded), d)
        // A file that's gone isn't brought back.
        var gone = d
        gone.images = [ComposeFile(id: "missing", mimeType: "image/png")]
        XCTAssertEqual(PostDraft.decode(gone.encoded)?.images, [])
        // The old format (text fields and kind only) still reads.
        let old = PostDraft.decode(#"{"sr":"a","title":"t","body":"b","url":"","kind":3}"#)
        XCTAssertEqual(old?.kind, .images)
        XCTAssertEqual(old?.sendReplies, true)
        XCTAssertFalse(PostDraft(subreddit: "only").hasContent, "a community alone isn't a draft")
    }

    // Inline photos' local copies are kept by id, so the preview finds them after the
    // app's folder moved (an update); posting or discarding deletes them.
    func testInlineCopiesResolveByIdAndAreDeleted() throws {
        let file = try ComposeFile.keep(MediaAttachment(bytes: Data([1, 2, 3]), filename: "a.jpg", mimeType: "image/jpeg", isVideo: false))
        var draft = PostDraft()
        draft.inlineUrls = ["asset1": PostDraft.localPrefix + file.id, "asset2": "https://s3/x"]
        XCTAssertEqual(draft.previewMedia["asset1"], file.url.absoluteString)
        XCTAssertEqual(draft.previewMedia["asset2"], "https://s3/x")
        let restored = PostDraft.decode(draft.encoded)
        XCTAssertEqual(restored?.inlineUrls, draft.inlineUrls)
        draft.inlineUrls["bad"] = PostDraft.localPrefix + "../escape"
        draft.deleteInlineCopies()
        XCTAssertFalse(FileManager.default.fileExists(atPath: file.url.path))
    }
}
