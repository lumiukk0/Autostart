package com.example.autostart

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {

    // ---- appendTrimmed -------------------------------------------------

    @Test
    fun appendTrimmed_addsFirstLineToEmptyLog() {
        assertEquals("first", appendTrimmed("", "first", 5))
    }

    @Test
    fun appendTrimmed_keepsOrder() {
        assertEquals("a\nb", appendTrimmed("a", "b", 5))
    }

    @Test
    fun appendTrimmed_keepsEverythingWhenUnderLimit() {
        assertEquals("a\nb\nc", appendTrimmed("a\nb", "c", 3))
    }

    @Test
    fun appendTrimmed_dropsOldestLineWhenLimitIsReached() {
        assertEquals("b\nc\nd", appendTrimmed("a\nb\nc", "d", 3))
    }

    @Test
    fun appendTrimmed_dropsOldestLinesOverLimit() {
        assertEquals("b\nc", appendTrimmed("a\nb", "c", 2))
    }

    @Test
    fun appendTrimmed_cutsLongHistoryDownToLimit() {
        assertEquals("4\n5\n6", appendTrimmed("1\n2\n3\n4\n5", "6", 3))
    }

    // ---- isBootAction --------------------------------------------------

    @Test
    fun isBootAction_acceptsBootBroadcasts() {
        assertTrue(isBootAction("android.intent.action.BOOT_COMPLETED"))
        assertTrue(isBootAction("android.intent.action.QUICKBOOT_POWERON"))
    }

    @Test
    fun isBootAction_rejectsOtherBroadcasts() {
        assertFalse(isBootAction(null))
        assertFalse(isBootAction("android.intent.action.USER_PRESENT"))
    }

    @Test
    fun isBootAction_rejectsEmptyString() {
        assertFalse(isBootAction(""))
    }

    @Test
    fun isBootAction_isCaseSensitive() {
        assertFalse(isBootAction("android.intent.action.boot_completed"))
    }

    // ---- formatLogLine -------------------------------------------------

    @Test
    fun formatLogLine_joinsStampAndMessage() {
        assertEquals("01-02 03:04:05  hello", formatLogLine("01-02 03:04:05", "hello"))
    }

    @Test
    fun formatLogLine_keepsOneEventOnOneLine() {
        assertEquals("t  first second", formatLogLine("t", "first\nsecond"))
    }

    // ---- describeLaunchResult -----------------------------------------

    @Test
    fun describeLaunchResult_reportsOkWhenAppCameToForeground() {
        val result = describeLaunchResult("com.x", listOf("com.x"))
        assertTrue(result.startsWith("OK: com.x is open"))
    }

    @Test
    fun describeLaunchResult_reportsOkEvenIfAnotherAppCameLater() {
        val result = describeLaunchResult("com.x", listOf("com.x", "com.other"))
        assertTrue(result.startsWith("OK: com.x is open"))
    }

    @Test
    fun describeLaunchResult_namesTheLastForegroundAppWhenNotOpen() {
        val result = describeLaunchResult("com.x", listOf("com.a", "com.b"))
        assertTrue(result.startsWith("NOT OPEN: com.x"))
        assertTrue(result.contains("Last app in foreground: com.b"))
    }

    @Test
    fun describeLaunchResult_saysUnknownWhenNothingCameToForeground() {
        val result = describeLaunchResult("com.x", emptyList())
        assertTrue(result.startsWith("NOT OPEN: com.x"))
        assertTrue(result.contains("Last app in foreground: unknown"))
    }
}
