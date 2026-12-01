package com.bennybar.luli_for_reddit.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Profile pictures in comments: Pictures / Initials / None (#364, #369). */
class CommentPicturesSettingTest {
    @Test
    fun `pictures by default, as before`() {
        assertTrue(Settings().showsCommentPictures)
        assertFalse(Settings().commentAvatarsHidden)
    }

    @Test
    fun `initials keep the old off`() {
        assertFalse(Settings(commentAvatars = false).showsCommentPictures)
    }

    @Test
    fun `none shows no pictures whatever the old switch says`() {
        assertFalse(Settings(commentAvatars = true, commentAvatarsHidden = true).showsCommentPictures)
    }
}
