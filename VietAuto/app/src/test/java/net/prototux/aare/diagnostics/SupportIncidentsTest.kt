package net.prototux.aare.diagnostics

import org.junit.Assert.*
import org.junit.Test

class SupportIncidentsTest {
    private var elapsed = 0L
    private var wall = 1_800_000_000_000L
    private var enabled = false
    private var saved = ""
    private var writes = 0
    private var fail = false

    private fun open(build: Int = 8) = SupportIncidents(enabled, saved, build, { elapsed }, { wall }) { on, rows, _ ->
        if (fail) false else {
            enabled = on
            saved = rows
            writes++
            true
        }
    }

    private fun openEnabled() = open().also {
        assertTrue(it.setEnabled(true))
        assertTrue(it.isEnabled())
    }

    private fun time(ms: Long) {
        wall += ms - elapsed
        elapsed = ms
    }

    private fun SupportIncidents.report() = preview("0.4.4-vf6", 37)

    @Test fun defaultOffAndNormalWorkDoNotWriteIncidents() {
        val journal = open()
        journal.record(SupportEvent.LINK_LOST)
        assertFalse(journal.isEnabled())
        assertEquals("", journal.report())
        assertEquals(0, writes)
        assertTrue(journal.setEnabled(true))
        journal.record(SupportEvent.PICKER_OPENED)
        journal.record(SupportEvent.WIRELESS_CONNECTING)
        journal.record(SupportEvent.SESSION_ENDED)
        journal.record(SupportEvent.USER_STOPPED)
        journal.record(SupportEvent.SERVICE_STOPPED)
        assertEquals(1, writes)
        assertEquals("", saved)
    }

    @Test fun reportIncludesExactlyTheWindowAndPreservesAReviewedSnapshot() {
        val journal = openEnabled()
        journal.record(SupportEvent.PHONE_SCREEN_DOZING)
        time(1)
        journal.record(SupportEvent.WIRELESS_CONNECTING)
        time(20_000)
        journal.record(SupportEvent.LAUNCH_READY)
        time(20_001)
        journal.record(SupportEvent.LINK_LOST)
        val reviewed = journal.report()
        time(20_501)
        journal.record(SupportEvent.WIRELESS_RETRY)
        time(40_001)
        journal.record(SupportEvent.HEAD_UNIT_READY)
        time(40_002)
        journal.record(SupportEvent.VIDEO_STARTED)
        val refreshed = journal.report()
        assertTrue(refreshed.startsWith("VietAuto 0.4.4-vf6 | Android API 37"))
        assertTrue(refreshed.contains("-20000 ms  WIRELESS_CONNECTING"))
        assertTrue(refreshed.contains("-1 ms  LAUNCH_READY"))
        assertTrue(refreshed.contains("+0 ms  LINK_LOST"))
        assertTrue(refreshed.contains("+500 ms  WIRELESS_RETRY"))
        assertTrue(refreshed.contains("+20000 ms  HEAD_UNIT_READY"))
        assertFalse(refreshed.contains("PHONE_SCREEN_DOZING"))
        assertFalse(refreshed.contains("VIDEO_STARTED"))
        assertFalse(reviewed.contains("WIRELESS_RETRY"))
        assertEquals(refreshed, open().report())
    }

    @Test fun overlappingFailuresUseOneReportAndRepeatedEventsAreDeduplicated() {
        val journal = openEnabled()
        journal.record(SupportEvent.DISPLAY_LOST)
        time(100)
        journal.record(SupportEvent.LAUNCH_FAILED)
        time(110)
        journal.record(SupportEvent.LAUNCH_FAILED)
        time(120)
        journal.record(SupportEvent.DISPLAY_LOST)
        time(130)
        journal.record(SupportEvent.LINK_LOST)
        val report = journal.report()
        assertEquals(1, saved.lines().size)
        assertEquals(1, report.lines().count { "ms  LAUNCH_FAILED" in it })
        assertEquals(1, report.lines().count { "ms  DISPLAY_LOST" in it })
        assertTrue(report.contains("+130 ms  LINK_LOST"))
        time(20_001)
        journal.record(SupportEvent.LINK_LOST)
        assertEquals(2, saved.lines().size)
    }

    @Test fun preAndPostContextAndSavedReportsStayBounded() {
        val journal = openEnabled()
        repeat(100) { time(it * 600L); journal.record(SupportEvent.LAUNCH_STARTED) }
        time(60_000)
        journal.record(SupportEvent.DISPLAY_LOST)
        repeat(99) { time(60_001L + it * 200); journal.record(SupportEvent.entries[it % SupportEvent.entries.size]) }
        val context = journal.report().lines().filter { " ms  " in it }
        assertTrue(context.any { "+0 ms  DISPLAY_LOST" in it })
        assertTrue(context.size <= 2 * SupportIncidents.MAX_CONTEXT + 1)
        assertEquals(1, saved.lines().size)
        repeat(5) {
            time(elapsed + SupportIncidents.WINDOW_MS + 1)
            journal.record(SupportEvent.LINK_LOST)
        }
        assertEquals(SupportIncidents.MAX_INCIDENTS, saved.lines().size)
        assertFalse(journal.report().contains("DISPLAY_LOST"))
    }

    @Test fun expiredReportsAreNotRetainedAcrossAccessOrRestart() {
        val journal = openEnabled()
        journal.record(SupportEvent.LINK_LOST)
        time(SupportIncidents.RETENTION_MS)
        assertTrue(journal.report().contains("LINK_LOST"))
        time(SupportIncidents.RETENTION_MS + 1)
        assertEquals("", open().report())
        assertEquals("", saved)
    }

    @Test fun restartDoesNotExtendOldIncidentOrRetainOrdinaryPrecedingContext() {
        val first = openEnabled()
        first.record(SupportEvent.PHONE_SCREEN_OFF)
        val second = open()
        second.record(SupportEvent.DISPLAY_LOST)
        val before = second.report()
        assertFalse(before.contains("PHONE_SCREEN_OFF"))
        time(1900)
        val restarted = open()
        restarted.record(SupportEvent.WIRELESS_RETRY)
        assertEquals(before, restarted.report())
    }

    @Test fun disablingAndClearDeleteReportsAndPendingContext() {
        val journal = openEnabled()
        journal.record(SupportEvent.LINK_LOST)
        time(1000)
        journal.record(SupportEvent.LAUNCH_STARTED)
        assertTrue(journal.clear())
        assertTrue(journal.isEnabled())
        journal.record(SupportEvent.DISPLAY_LOST)
        assertFalse(journal.report().contains("LAUNCH_STARTED"))
        assertTrue(journal.setEnabled(false))
        assertFalse(open().isEnabled())
        assertEquals("", saved)
        journal.record(SupportEvent.LINK_LOST)
        assertEquals("", journal.report())
    }

    @Test fun rejectsUnrecognizedRestoredPayloadsAndWrongIncidentTypes() {
        enabled = true
        saved = listOf(
            "$wall|8|LINK_LOST|0,LINK_LOST;19,PRIVATE 192.0.2.1",
            "$wall|8|LINK_LOST|1,WIRELESS_RETRY;0,LINK_LOST",
            "$wall|8|USER_STOPPED|0,USER_STOPPED",
        ).joinToString("\n")
        val journal = open()
        assertEquals("", journal.report())
        journal.record(SupportEvent.DISPLAY_LOST)
        assertTrue(open().report().contains("DISPLAY_LOST"))
        assertFalse(saved.contains("PRIVATE"))
        assertFalse(saved.contains("192.0.2.1"))
    }

    @Test fun storageErrorsDoNotClaimAChangeSucceeded() {
        val journal = open()
        fail = true
        assertFalse(journal.setEnabled(true))
        assertFalse(journal.isEnabled())
        fail = false
        assertTrue(journal.setEnabled(true))
        journal.record(SupportEvent.LINK_LOST)
        fail = true
        assertFalse(journal.clear())
        assertFalse(journal.setEnabled(false))
        assertTrue(journal.isEnabled())
        assertTrue(journal.report().contains("LINK_LOST"))
    }
}
