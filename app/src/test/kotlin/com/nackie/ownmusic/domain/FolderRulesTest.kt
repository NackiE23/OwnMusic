package com.nackie.ownmusic.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FolderRulesTest {
    private val music = "/storage/emulated/0/Music"
    private val voice = "/storage/emulated/0/Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Voice Notes"

    @Test
    fun hidesVoiceMessagesFromTheStart() {
        assertEquals(voice, FolderRules().hiddenBy("$voice/202652"))
        assertNull(FolderRules().hiddenBy("$music/Rock"))
    }

    @Test
    fun showsADefaultFolderOnRequest() {
        assertNull(FolderRules().show(voice).hiddenBy("$voice/202652"))
    }

    @Test
    fun hidesAFolderWithEverythingInside() {
        val rules = FolderRules().hide("$music/Rock")

        assertEquals("$music/Rock", rules.hiddenBy("$music/Rock/Live"))
        assertNull(rules.hiddenBy("$music/Rock and roll"))
        assertNull(rules.hiddenBy(music))
    }

    @Test
    fun theNearestRuleWins() {
        val rules = FolderRules().hide(music).show("$music/Rock")

        assertEquals(music, rules.hiddenBy("$music/Jazz"))
        assertNull(rules.hiddenBy("$music/Rock/Live"))
    }

    @Test
    fun hidingAParentDropsRulesInside() {
        val rules = FolderRules().show("$music/Rock").hide(music)

        assertEquals(music, rules.hiddenBy("$music/Rock"))
    }
}
