package net.prototux.aare.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProjectionOffFrameWindowTest {
    private val initial = ProjectionOffSample(encoded = 10, generation = 7, writes = 8, acks = 6, ackless = false)

    @Test fun stableFocusedIntervalWithFrameWriteAndAckLogsEachOnce() {
        val probe = ProjectionOffFrameWindow()
        assertFalse(probe.observe(false, initial))
        assertTrue(probe.observe(true, initial))
        // OFF -> DOZE does not reset the baseline or rearm the timer.
        val later = initial.copy(encoded = 15, writes = 13, acks = 10)
        assertFalse(probe.observe(true, later))
        assertEquals(listOf(
            SupportEvent.PROJECTION_OFF_FRAMES_PRESENT,
            SupportEvent.PROJECTION_OFF_WRITES_PRESENT,
            SupportEvent.PROJECTION_OFF_VIDEO_ACK_PRESENT,
        ), probe.finish(later))
        assertFalse(probe.observe(true, later))
        assertTrue(probe.finish(later).isEmpty())
    }

    @Test fun anEncoderCallbackDoesNotCountAsLocalWriteOrAck() {
        val probe = ProjectionOffFrameWindow()
        assertTrue(probe.observe(true, initial))
        assertEquals(listOf(
            SupportEvent.PROJECTION_OFF_FRAMES_PRESENT,
            SupportEvent.PROJECTION_OFF_NO_WRITES,
            SupportEvent.PROJECTION_OFF_NO_VIDEO_ACK,
        ), probe.finish(initial.copy(encoded = 20)))
    }

    @Test fun localWriteCanDrainEarlierFramesEvenIfEncoderIsQuietAndAcksUnavailable() {
        for ((start, end) in listOf(
            initial.copy(ackless = true) to initial,
            initial to initial.copy(ackless = true),
            initial.copy(acks = 0) to initial.copy(acks = 0),
        )) {
            val probe = ProjectionOffFrameWindow()
            assertTrue(probe.observe(true, start))
            assertEquals(listOf(
                SupportEvent.PROJECTION_OFF_NO_FRAMES,
                SupportEvent.PROJECTION_OFF_WRITES_PRESENT,
                SupportEvent.PROJECTION_OFF_VIDEO_ACK_UNAVAILABLE,
            ), probe.finish(end.copy(writes = 12)))
        }
    }

    @Test fun acksForOldPacketsCanArriveWithoutWritesDuringWindow() {
        val probe = ProjectionOffFrameWindow()
        val start = initial.copy(ackless = true)
        assertTrue(probe.observe(true, start))
        assertEquals(listOf(
            SupportEvent.PROJECTION_OFF_NO_FRAMES,
            SupportEvent.PROJECTION_OFF_NO_WRITES,
            SupportEvent.PROJECTION_OFF_VIDEO_ACK_PRESENT,
        ), probe.finish(initial.copy(acks = 7)))
    }

    @Test fun wakeUnknownAndLostFocusSuppressTheReport() {
        for (state in listOf(false, null)) {
            val probe = ProjectionOffFrameWindow()
            assertTrue(probe.observe(true, initial))
            assertFalse(probe.observe(state, initial))
            assertTrue(probe.finish(initial).isEmpty())
            assertTrue(probe.observe(true, initial))
            probe.cancel()
            assertTrue(probe.finish(initial).isEmpty())
            assertFalse(probe.observe(true, initial))
        }
    }

    @Test fun replacementOrCounterResetNeverLooksLikeAStall() {
        for (end in listOf(null, initial.copy(generation = 8), initial.copy(encoded = 0),
            initial.copy(writes = 0), initial.copy(acks = 0))) {
            val probe = ProjectionOffFrameWindow()
            assertTrue(probe.observe(true, initial))
            assertTrue(probe.finish(end).isEmpty())
        }
    }

    @Test fun unfocusedStartDoesNotSampleLaterInSameDarkEpisode() {
        val probe = ProjectionOffFrameWindow()
        assertFalse(probe.observe(true, null))
        assertFalse(probe.observe(true, initial))
        assertTrue(probe.finish(initial).isEmpty())
    }

    @Test fun persistedReportUsesOnlyClosedEventNamesAndOriginalMetadata() {
        var saved = ""
        val history = SupportHistory("", 6) { rows, _ -> saved = rows; true }
        val probe = ProjectionOffFrameWindow()
        val start = ProjectionOffSample(encoded = 1_234_567, generation = 999_999, writes = 35, acks = 40, ackless = false)
        probe.observe(true, start)
        val observations = probe.finish(start.copy(encoded = 9_876_543, writes = 36, acks = 41))
        observations.forEach { history.record(it) }
        val report = SupportHistory(saved, 6) { _, _ -> true }.preview("0.4.2-vf6", 37)
        assertEquals(observations.map { it.name }.reversed(), report.lines().drop(1).map { it.substringAfterLast(' ') })
        assertEquals(listOf("NONE||0"), saved.lines().map { it.split('|').drop(3).joinToString("|") }.distinct())
    }
}
