package com.example.autostart

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {

    @Test
    fun appendTrimmed_addsFirstLineToEmptyLog() {
        assertEquals("first", appendTrimmed("", "first", 5))
    }

    @Test
    fun appendTrimmed_keepsOrder() {
        assertEquals("a\nb", appendTrimmed("a", "b", 5))
    }

    @Test
    fun appendTrimmed_dropsOldestLinesOverLimit() {
        assertEquals("b\nc", appendTrimmed("a\nb", "c", 2))
    }

    @Test
    fun isBootAction_acceptsBootBroadcasts() {
        assertTrue(isBootAction("android.intent.action.BOOT_COMPLETED"))
        assertTrue(isBootAction("android.intent.action.QUICKBOOT_POWERON"))
    }

    @Test
    fun isBootAction_rejectsEverythingElse() {
        assertFalse(isBootAction(null))
        assertFalse(isBootAction("android.intent.action.USER_PRESENT"))
    }
}
