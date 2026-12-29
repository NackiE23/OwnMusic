package com.nackie.ownmusic.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TagTest {
    @Test
    fun missingTagsAreNull() {
        assertNull(tagOrNull(null))
        assertNull(tagOrNull(" "))
        assertNull(tagOrNull("<unknown>"))
    }

    @Test
    fun keepsRealTags() {
        assertEquals("Марта Лін", tagOrNull("Марта Лін"))
    }
}
