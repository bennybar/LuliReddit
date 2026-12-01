package com.bennybar.luli_for_reddit.feature.inbox

import com.bennybar.luli_for_reddit.model.InboxItem
import com.bennybar.luli_for_reddit.model.InboxKind
import org.junit.Assert.assertEquals
import org.junit.Test

/** #366: notifications of items read since (in Ilay or elsewhere) are taken down. */
class ClearReadNotificationsTest {
    private fun item(id: String, new: Boolean, replies: List<InboxItem> = emptyList()) =
        InboxItem(id, InboxKind.MESSAGE, "a", "s", "b", 0, isNew = new, replies = replies)

    @Test
    fun readItemsAndRepliesInAListing() {
        val items = listOf(
            item("t1_unread", new = true),
            item("t1_read", new = false),
            item("t4_thread", new = true, replies = listOf(item("t4_r1", new = false), item("t4_r2", new = true))),
        )
        assertEquals(listOf("t1_read", "t4_r1"), readIn(items))
    }

    @Test
    fun clearsShownNotificationsNoLongerUnread() {
        val id = InboxNotifications::notificationId
        val active = listOf(id("t1_a"), id("t1_b"), id("t4_c"))
        assertEquals(listOf(id("t1_b")), InboxNotifications.idsToClear(active, listOf("t1_a", "t4_c", "t1_new")))
        assertEquals(active, InboxNotifications.idsToClear(active, emptyList()))
    }
}
