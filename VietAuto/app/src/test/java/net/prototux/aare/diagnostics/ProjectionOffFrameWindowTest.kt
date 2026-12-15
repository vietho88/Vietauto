package net.prototux.aare.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectionOffFrameWindowTest {
    @Test fun stableFocusedIntervalWithNewFramesLogsOnlyOnce() {
        val probe = ProjectionOffFrameWindow()
        assertFalse(probe.observe(false, 10))
        assertTrue(probe.observe(true, 11))
        // Repeated callbacks, e.g. OFF -> DOZE, do not reset the baseline or rearm the timer.
        assertFalse(probe.observe(true, 15))
        assertEquals(SupportEvent.PROJECTION_OFF_FRAMES_PRESENT, probe.finish(15))
        assertFalse(probe.observe(true, 16))
        assertNull(probe.finish(16))
    }

    @Test fun stableFocusedIntervalWithSilentEncoderIsDifferentFromMissingSample() {
        val probe = ProjectionOffFrameWindow()
        assertTrue(probe.observe(true, 0))
        assertEquals(SupportEvent.PROJECTION_OFF_NO_FRAMES, probe.finish(0))
        assertFalse(probe.observe(false, 1))
        assertTrue(probe.observe(true, 2))
        assertNull(probe.finish(null))
    }

    @Test fun wakeOrUnknownStateCancelsWithoutLoggingAndNextOffCanRearm() {
        val probe = ProjectionOffFrameWindow()
        for (state in listOf(false, null)) {
            assertTrue(probe.observe(true, 1))
            assertFalse(probe.observe(state, 2))
            assertNull(probe.finish(3))
        }
    }

    @Test fun lostFocusOrReplacedEncoderDoesNotProduceFalseStall() {
        val probe = ProjectionOffFrameWindow()
        assertTrue(probe.observe(true, 10))
        probe.cancel()
        assertNull(probe.finish(10))
        assertFalse(probe.observe(true, 11)) // Focus regained within the same dark episode.
        probe.observe(false, 11)
        assertTrue(probe.observe(true, 11))
        assertNull(probe.finish(0))
    }

    @Test fun unfocusedStartDoesNotSampleLaterInSameDarkEpisode() {
        val probe = ProjectionOffFrameWindow()
        assertFalse(probe.observe(true, null))
        assertFalse(probe.observe(true, 30))
        assertNull(probe.finish(30))
    }

    @Test fun persistedReportContainsOnlyFixedEventNamesNotFrameCounts() {
        var saved = ""
        val history = SupportHistory("", 6) { rows, _ -> saved = rows; true }
        val probe = ProjectionOffFrameWindow()
        probe.observe(true, 1_234_567)
        probe.finish(9_876_543)?.let { history.record(it) }
        val report = SupportHistory(saved, 6) { _, _ -> true }.preview("0.4.2-vf6", 37)
        assertEquals(listOf("PROJECTION_OFF_FRAMES_PRESENT"), report.lines().drop(1).map { it.substringAfterLast(' ') })
        assertFalse(saved.contains("1234567"))
        assertFalse(saved.contains("9876543"))
    }
}
