package com.bennybar.luli_for_reddit.data

import org.junit.Assert.assertEquals
import org.junit.Test

/** Custom feed requests (#368): a feed's `path` from Reddit ends in "/". */
class MultiRequestTest {
    @Test
    fun pathLosesItsSlashes() {
        assertEquals("/user/bob/m/news", multiPath("/user/bob/m/news/"))
        assertEquals("/user/bob/m/news", multiPath("/user/bob/m/news"))
        assertEquals("/user/bob/m/news", multiPath("user/bob/m/news/"))
    }

    @Test
    fun addingFromTheManageScreenHasNoDoubleSlash() {
        val (path, form) = addToMultiRequest("/user/bob/m/news/", "r/Android")
        assertEquals("/api/multi/user/bob/m/news/r/Android", path)
        assertEquals("""{"name":"Android"}""", form["model"])
        assertEquals("/user/bob/m/news", form["multipath"])
        assertEquals("Android", form["srname"])
        assertEquals("json", form["api_type"])
    }
}
