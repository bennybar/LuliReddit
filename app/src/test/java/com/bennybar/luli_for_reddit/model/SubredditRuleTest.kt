package com.bennybar.luli_for_reddit.model

import com.bennybar.luli_for_reddit.core.AppJson
import org.junit.Assert.assertEquals
import org.junit.Test

class SubredditRuleTest {
    private val json = AppJson.parseToJsonElement(
        """{"rules":[
            {"kind":"link","short_name":"No self-promotion ","description":"x","violation_reason":"Self promo","priority":0},
            {"kind":"comment","short_name":"Be civil","priority":1},
            {"kind":"all","short_name":"No spam","priority":2},
            {"kind":"all","short_name":"  "},
            "junk"
        ],"site_rules":["Spam"]}""",
    )

    @Test
    fun `parses rules with names and kinds, skipping blanks`() {
        assertEquals(
            listOf(SubredditRule("No self-promotion", "link"), SubredditRule("Be civil", "comment"), SubredditRule("No spam", "all")),
            SubredditRule.listFrom(json),
        )
    }

    @Test
    fun `posts get link and all rules, comments get comment and all`() {
        val rules = SubredditRule.listFrom(json)
        assertEquals(listOf("No self-promotion", "No spam"), SubredditRule.forThing(rules, "t3_abc").map { it.shortName })
        assertEquals(listOf("Be civil", "No spam"), SubredditRule.forThing(rules, "t1_abc").map { it.shortName })
    }

    @Test
    fun `missing or odd responses give no rules`() {
        assertEquals(emptyList<SubredditRule>(), SubredditRule.listFrom(null))
        assertEquals(emptyList<SubredditRule>(), SubredditRule.listFrom(AppJson.parseToJsonElement("""{"rules":{}}""")))
    }

    @Test
    fun `sub rule report sends rule_reason and the sub`() {
        assertEquals(
            mapOf("thing_id" to "t3_x", "reason" to "No spam", "rule_reason" to "No spam", "sr_name" to "androidapps", "api_type" to "json"),
            reportParams("t3_x", "No spam", "androidapps", subRule = true),
        )
    }

    @Test
    fun `site reason report is unchanged`() {
        assertEquals(mapOf("thing_id" to "t3_x", "reason" to "Spam"), reportParams("t3_x", "Spam", "androidapps"))
        assertEquals(mapOf("thing_id" to "t1_x", "reason" to "x"), reportParams("t1_x", "x", null, subRule = true))
    }
}
