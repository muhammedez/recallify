package com.muhammedez.recallify.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderLogicTest {

    // -- Quiet hours: normal range --

    @Test
    fun quietHours_inRange_startInclusive() {
        assertTrue(ReminderLogic.isInQuietHours(1320, 1320, 1380)) // 22:00 in [22:00, 23:00)
    }

    @Test
    fun quietHours_inRange_middle() {
        assertTrue(ReminderLogic.isInQuietHours(1350, 1320, 1380)) // 22:30 in [22:00, 23:00)
    }

    @Test
    fun quietHours_inRange_endExclusive() {
        assertFalse(ReminderLogic.isInQuietHours(1380, 1320, 1380)) // 23:00 not in [22:00, 23:00)
    }

    @Test
    fun quietHours_beforeRange() {
        assertFalse(ReminderLogic.isInQuietHours(600, 1320, 1380)) // 10:00 not in [22:00, 23:00)
    }

    @Test
    fun quietHours_afterRange() {
        assertFalse(ReminderLogic.isInQuietHours(1381, 1320, 1380)) // 23:01 not in [22:00, 23:00)
    }

    // -- Quiet hours: overnight range (e.g. 22:00 to 07:00) --

    @Test
    fun quietHours_overnight_startEdge() {
        assertTrue(ReminderLogic.isInQuietHours(1320, 1320, 420)) // 22:00 in [22:00, 07:00)
    }

    @Test
    fun quietHours_overnight_lateNight() {
        assertTrue(ReminderLogic.isInQuietHours(1380, 1320, 420)) // 23:00 in [22:00, 07:00)
    }

    @Test
    fun quietHours_overnight_midnight() {
        assertTrue(ReminderLogic.isInQuietHours(0, 1320, 420)) // 00:00 in [22:00, 07:00)
    }

    @Test
    fun quietHours_overnight_earlyMorning() {
        assertTrue(ReminderLogic.isInQuietHours(360, 1320, 420)) // 06:00 in [22:00, 07:00)
    }

    @Test
    fun quietHours_overnight_endExclusive() {
        assertFalse(ReminderLogic.isInQuietHours(420, 1320, 420)) // 07:00 not in [22:00, 07:00)
    }

    @Test
    fun quietHours_overnight_daytime() {
        assertFalse(ReminderLogic.isInQuietHours(720, 1320, 420)) // 12:00 not in [22:00, 07:00)
    }

    // -- Max repeat --

    @Test
    fun maxRepeat_reached() {
        assertTrue(ReminderLogic.shouldAutoDismiss(3, 3))
    }

    @Test
    fun maxRepeat_exceeded() {
        assertTrue(ReminderLogic.shouldAutoDismiss(5, 3))
    }

    @Test
    fun maxRepeat_notReached() {
        assertFalse(ReminderLogic.shouldAutoDismiss(2, 3))
    }

    @Test
    fun maxRepeat_disabled() {
        assertFalse(ReminderLogic.shouldAutoDismiss(10, 0))
    }

    @Test
    fun maxRepeat_zeroCount_disabled() {
        assertFalse(ReminderLogic.shouldAutoDismiss(0, 0))
    }

    // -- Reminder due --

    @Test
    fun reminderDue_exactlyAtTime() {
        assertTrue(ReminderLogic.isReminderDue(1000L, 1000L))
    }

    @Test
    fun reminderDue_pastTime() {
        assertTrue(ReminderLogic.isReminderDue(500L, 1000L))
    }

    @Test
    fun reminderDue_notDue() {
        assertFalse(ReminderLogic.isReminderDue(1500L, 1000L))
    }

    // -- Cleanup old history --

    @Test
    fun cleanup_olderThanCutoff() {
        assertTrue(ReminderLogic.shouldCleanUp(1000L, 2000L, 30))
    }

    @Test
    fun cleanup_newerThanCutoff() {
        assertFalse(ReminderLogic.shouldCleanUp(3000L, 2000L, 30))
    }

    @Test
    fun cleanup_exactCutoff() {
        assertFalse(ReminderLogic.shouldCleanUp(2000L, 2000L, 30))
    }

    @Test
    fun cleanup_nullTimestamp() {
        assertFalse(ReminderLogic.shouldCleanUp(null, 2000L, 30))
    }

    @Test
    fun cleanup_daysDisabled() {
        assertFalse(ReminderLogic.shouldCleanUp(1000L, 2000L, 0))
    }
}
