package com.bennybar.luli_for_reddit.feature.feed

import com.bennybar.luli_for_reddit.settings.SwipeAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProfileCommentsTest {
    @Test
    fun onlyTheVoteSwipesActOnAProfilesComments() {
        assertEquals(1, profileSwipeVote(SwipeAction.UPVOTE))
        assertEquals(-1, profileSwipeVote(SwipeAction.DOWNVOTE))
        for (a in SwipeAction.entries - setOf(SwipeAction.UPVOTE, SwipeAction.DOWNVOTE)) assertNull(a.name, profileSwipeVote(a))
    }

    @Test
    fun theSameVoteAgainTakesItBack() {
        assertEquals(1, nextVote(0, 1))
        assertEquals(0, nextVote(1, 1))
        assertEquals(-1, nextVote(1, -1))
        assertEquals(0, nextVote(-1, -1))
        assertEquals(1, nextVote(-1, 1))
    }
}
