package com.bennybar.luli_for_reddit.feature.compose

import com.bennybar.luli_for_reddit.core.AppJson
import com.bennybar.luli_for_reddit.data.InlineMedia
import com.bennybar.luli_for_reddit.data.PostRules
import com.bennybar.luli_for_reddit.data.RedditFormException
import com.bennybar.luli_for_reddit.feature.markdown.mdInsertBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ComposerLogicTest {
    private fun json(s: String) = AppJson.parseToJsonElement(s)

    // --- Post types and drafts ---

    @Test
    fun `old five-tab drafts map onto the merged Images type`() {
        assertEquals(PostType.TEXT, draftPostType(json("""{"kind":0}""")))
        assertEquals(PostType.LINK, draftPostType(json("""{"kind":1}""")))
        assertEquals(PostType.IMAGES, draftPostType(json("""{"kind":2}""")))
        assertEquals(PostType.IMAGES, draftPostType(json("""{"kind":3}""")))
        assertEquals(PostType.VIDEO, draftPostType(json("""{"kind":4}""")))
        assertEquals(PostType.TEXT, draftPostType(json("""{}""")))
        assertEquals("the new field wins", PostType.VIDEO, draftPostType(json("""{"type":"VIDEO","kind":0}""")))
    }

    @Test
    fun `each community has its own draft key`() {
        assertEquals("compose_post", postDraftKey(""))
        assertEquals("compose_post", postDraftKey("  r/ "))
        assertEquals("compose_post_pics", postDraftKey("r/Pics"))
        assertEquals(postDraftKey("pics"), postDraftKey(" /r/PICS "))
    }

    @Test
    fun `a draft for another community isn't restored`() {
        val store = mapOf(
            "compose_post" to """{"sr":"aww","title":"old"}""",
            "compose_post_pics" to """{"sr":"pics","title":"mine"}""",
        )
        assertEquals("compose_post_pics", draftToRestore("pics") { store[it] }?.first)
        assertNull("r/aww's legacy draft stays out of r/funny", draftToRestore("funny") { store[it] })
        assertEquals("the legacy draft comes along for its own community", "compose_post", draftToRestore("AWW") { store[it] }?.first)
        assertEquals("compose_post", draftToRestore(null) { store[it] }?.first)
        assertNull(draftToRestore("pics") { null })
    }

    // --- Community rules ---

    private val aboutAny = json("""{"submission_type":"any","allow_images":true,"allow_galleries":false,"allow_videos":true,
        "submit_text":"Be kind.","original_content_tag_enabled":true}""")
    private val requirements = json("""{"is_flair_required":true,"title_text_min_length":10,"title_text_max_length":50,
        "title_required_strings":["[Q]","[D]"],"title_blacklisted_strings":["free"],"body_restriction_policy":"required",
        "body_blacklisted_strings":["onlyfans"],"domain_whitelist":["youtube.com"],"guidelines_text":"Read the wiki.",
        "gallery_min_items":null,"body_text_max_length":null}""")

    @Test
    fun `rules parse from About and post requirements`() {
        val r = PostRules.parse(aboutAny, requirements)
        assertTrue(r.text && r.link && r.images && r.videos)
        assertFalse(r.galleries)
        assertTrue(r.ocTag)
        assertTrue(r.flairRequired)
        assertEquals(10, r.titleMin)
        assertEquals(50, r.titleMax)
        assertEquals(listOf("[Q]", "[D]"), r.titleRequired)
        assertEquals("required", r.bodyPolicy)
        assertNull(r.bodyMax)
        assertEquals("Be kind.\n\nRead the wiki.", r.submitText)
    }

    @Test
    fun `missing rules allow everything`() {
        val r = PostRules.parse(null, null)
        assertTrue(r.text && r.link && r.images && r.galleries && r.videos)
        assertFalse(r.flairRequired)
        val selfOnly = PostRules.parse(json("""{"submission_type":"self"}"""), null)
        assertTrue(selfOnly.text)
        assertFalse(selfOnly.link || selfOnly.images || selfOnly.videos)
        assertFalse(PostRules.parse(json("""{"submission_type":"link"}"""), null).text)
    }

    private fun check(
        type: PostType = PostType.TEXT, title: String = "[Q] A good long title", body: String = "Hello there",
        url: String = "", images: Int = 0, video: Boolean = false, flair: Boolean = true,
    ) = PostDraftCheck(type, title, body, url, images, video, flair)

    private fun fields(p: List<PostProblem>) = p.map { it.field }

    @Test
    fun `a post that follows the rules has no problems`() {
        assertEquals(emptyList<PostProblem>(), postProblems(check(), PostRules.parse(aboutAny, requirements)))
    }

    @Test
    fun `title rules`() {
        val r = PostRules.parse(aboutAny, requirements)
        assertEquals(listOf(PostField.TITLE), fields(postProblems(check(title = "[Q] short"), r)))
        assertEquals(listOf(PostField.TITLE), fields(postProblems(check(title = "[Q] " + "x".repeat(60)), r)))
        assertTrue(postProblems(check(title = "[q] get it FREE now please"), r).any { it.message.contains("\"free\"") })
        assertTrue(postProblems(check(title = "No tag in this title at all"), r).any { it.message.contains("needs one of") })
        assertEquals("Add a title.", postProblems(check(title = "  "), null).single().message)
    }

    @Test
    fun `body, flair, link and media rules`() {
        val r = PostRules.parse(aboutAny, requirements)
        assertEquals(listOf(PostField.BODY), fields(postProblems(check(body = ""), r)))
        assertEquals(listOf(PostField.BODY), fields(postProblems(check(body = "my OnlyFans link"), r)))
        assertEquals(listOf(PostField.FLAIR), fields(postProblems(check(flair = false), r)))
        assertEquals(listOf(PostField.URL), fields(postProblems(check(type = PostType.LINK, url = "https://vimeo.com/1"), r)))
        assertEquals(emptyList<PostField>(), fields(postProblems(check(type = PostType.LINK, url = "https://www.youtube.com/watch?v=1"), r)))
        assertEquals(emptyList<PostField>(), fields(postProblems(check(type = PostType.LINK, url = "https://m.youtube.com/x"), r)))
        assertEquals(listOf(PostField.URL), fields(postProblems(check(type = PostType.LINK, url = "youtube.com/x"), r)))
        assertEquals(listOf(PostField.MEDIA), fields(postProblems(check(type = PostType.IMAGES, images = 0), r)))
        assertEquals("no galleries here", listOf(PostField.MEDIA), fields(postProblems(check(type = PostType.IMAGES, images = 3), r)))
        assertEquals(emptyList<PostField>(), fields(postProblems(check(type = PostType.IMAGES, images = 1), r)))
        assertEquals(listOf(PostField.MEDIA), fields(postProblems(check(type = PostType.VIDEO), r)))
    }

    @Test
    fun `a type the community doesn't take is a problem`() {
        val selfOnly = PostRules.parse(json("""{"submission_type":"self"}"""), null)
        assertEquals(PostField.TYPE, postProblems(check(type = PostType.LINK, url = "https://a.com"), selfOnly).first().field)
        assertEquals(emptyList<PostProblem>(), postProblems(check(), selfOnly))
    }

    @Test
    fun `Reddit's own length limits hold without rules`() {
        assertEquals(listOf(PostField.TITLE), fields(postProblems(check(title = "x".repeat(301)), null)))
        assertEquals(listOf(PostField.BODY), fields(postProblems(check(body = "x".repeat(40_001)), null)))
    }

    // --- Reddit's errors ---

    @Test
    fun `submit errors read as what to do`() {
        val flair = submitErrorText(RedditFormException("SUBMIT_VALIDATION_FLAIR_REQUIRED", "Your post must contain post flair.", "flair"))
        assertEquals(PostField.FLAIR, flair?.field)
        assertEquals(
            "Reddit wants you to wait 9 minutes before posting again.",
            submitErrorText(RedditFormException("RATELIMIT", "Looks like you've been doing that a lot. Take a break for 9 minutes before trying again.", "ratelimit"))?.message,
        )
        assertEquals("Reddit wants you to wait 1 second before posting again.", rateLimitText("take a break for 1 second"))
        assertEquals(PostField.SUBREDDIT, submitErrorText(RedditFormException("SUBREDDIT_NOEXIST", "that subreddit doesn't exist", "sr"))?.field)
        // Reddit's captcha answer for new accounts, from a real submit (2026-12-01).
        val captcha = submitErrorText(RedditFormException("BAD_CAPTCHA", "That was a tricky one. Why don't you try that again.", "captcha"))
        assertEquals(true, captcha?.message?.startsWith("Reddit wants a captcha"))
        assertEquals(PostField.TYPE, submitErrorText(RedditFormException("NO_SELFS", "doesn't allow text posts", "sr"))?.field)
        assertEquals(PostField.URL, submitErrorText(RedditFormException("ALREADY_SUB", "that link has already been submitted", "url"))?.field)
        val title = submitErrorText(RedditFormException("SUBMIT_VALIDATION_TITLE_BLACKLISTED_STRING", "Your title contains \"x\"", "title"))
        assertEquals(PostField.TITLE, title?.field)
        assertTrue(title!!.message.endsWith("Your title contains \"x\""))
        assertNull("unknown codes keep Reddit's words", submitErrorText(RedditFormException("SOMETHING_NEW", "Huh", null)))
        assertEquals("Huh", postErrorText(RedditFormException("SOMETHING_NEW", "Huh", null)))
        assertNull(submitErrorText(Exception("plain")))
    }

    // --- Inline media, insertion, galleries ---

    @Test
    fun `inline media lines`() {
        assertEquals("gif", InlineMedia.kind("image/gif"))
        assertEquals("video", InlineMedia.kind("video/mp4"))
        assertEquals("img", InlineMedia.kind("image/png"))
        val line = InlineMedia.markdown("img", "abc123", "a \"quote\"")
        assertEquals("![img](abc123 \"a 'quote'\")", line)
        assertTrue(InlineMedia.contains("Look:\n\n$line\n\nnice"))
        assertFalse("Giphy embeds aren't uploads", InlineMedia.contains("![gif](giphy|xyz)"))
        assertFalse(InlineMedia.contains("![alt](https://example.com/a.png)"))
        assertEquals(listOf("img" to "abc123", "video" to "v_1"), InlineMedia.find("$line ![video](v_1 \"\")"))
        assertEquals("a [x] b", InlineMedia.replace("a ![gif](g1 \"\") b") { "[x]" })
        assertEquals(mapOf("output_mode" to "rtjson", "markdown_text" to "md"), InlineMedia.convertParams("md"))
    }

    @Test
    fun `blocks go in at the caret as their own paragraph`() {
        assertEquals("one\n\nBLOCK\n\ntwo", mdInsertBlock("one\ntwo", 3, 3, "BLOCK").text)
        val e = mdInsertBlock("", 0, 0, "B")
        assertEquals("B\n\n", e.text)
        assertEquals(3, e.selStart)
        assertEquals("a\n\nB\n\n", mdInsertBlock("a", -1, -1, "B").text)
        assertEquals("a\n\nB\n\nc", mdInsertBlock("a\n\nc", 3, 3, "B").text)
    }

    @Test
    fun `gallery pictures move`() {
        val l = listOf("a", "b", "c", "d")
        assertEquals(listOf("b", "a", "c", "d"), l.moved(0, 1))
        assertEquals(listOf("a", "d", "b", "c"), l.moved(3, 1))
        assertEquals(listOf("a", "b", "d", "c"), l.moved(2, 99))
        assertEquals(l, l.moved(9, 0))
    }

    @Test
    fun `link hosts`() {
        assertEquals("youtube.com", linkHost("https://www.YouTube.com/watch"))
        assertEquals("a.b.com", linkHost("http://a.b.com:8080/x"))
        assertNull(linkHost("ftp://x.com"))
        assertNull(linkHost("https://localhost/"))
    }

    @Test
    fun `inline media split keeps text and files in order`() {
        val body = "Intro\n\n![img](abc \"\")\n\nMiddle\n\n![video](v1 \"cap\")"
        assertEquals(
            listOf("Intro\n\n" to null, "" to ("img" to "abc"), "\n\nMiddle\n\n" to null, "" to ("video" to "v1")),
            InlineMedia.split(body),
        )
        assertEquals(listOf("plain" to null), InlineMedia.split("plain"))
    }
}
