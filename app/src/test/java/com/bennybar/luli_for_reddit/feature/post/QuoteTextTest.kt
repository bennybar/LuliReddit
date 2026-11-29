package com.bennybar.luli_for_reddit.feature.post

import org.junit.Assert.assertEquals
import org.junit.Test

class QuoteTextTest {
    @Test fun oneLine() = assertEquals("> hello there\n\n", quoteForReply("hello there"))

    @Test fun linesTrimmedAndBlankLinesKeptInTheQuote() =
        assertEquals("> first\n>\n> second\n\n", quoteForReply("first   \n\nsecond\t"))

    @Test fun blankLinesAroundDropped() = assertEquals("> mid\n\n", quoteForReply("\n\n  \nmid\n\n"))

    @Test fun windowsLineEnds() = assertEquals("> a\n> b\n\n", quoteForReply("a\r\nb"))

    @Test fun nothingSelected() = assertEquals("", quoteForReply(" \n "))

    @Test fun noDraft() {
        assertEquals("> q\n\n", withQuote(null, "> q\n\n"))
        assertEquals("> q\n\n", withQuote("  ", "> q\n\n"))
    }

    @Test fun appendedUnderDraft() = assertEquals("my reply\n\n> q\n\n", withQuote("my reply\n", "> q\n\n"))
}
