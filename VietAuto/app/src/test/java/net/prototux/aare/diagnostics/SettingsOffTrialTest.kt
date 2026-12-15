package net.prototux.aare.diagnostics

import net.prototux.aare.diagnostics.PhoneOffEdge.Level
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsOffTrialTest {
    private val pureSettings = SettingsOffTrial(
        exactOwnSettings = true, split = false, assistant = false, fullScreenMedia = false, shellOverlay = false,
    )

    @Test fun onlyRealTransitionFromKnownOnToOffIsAnEdge() {
        val edge = PhoneOffEdge()
        assertFalse(edge.observe(Level.OFF))  // Initial sample, not an observed transition.
        assertFalse(edge.observe(Level.ON))
        assertTrue(edge.observe(Level.OFF))
        assertFalse(edge.observe(Level.OFF))
        assertFalse(edge.observe(Level.OTHER))  // AOD/doze, disconnected or unknown.
        assertFalse(edge.observe(Level.OFF))
        assertFalse(edge.observe(Level.ON))
        assertFalse(edge.observe(Level.OTHER))
        assertFalse(edge.observe(Level.OFF))
        assertFalse(edge.observe(Level.ON))
        edge.reset()
        assertFalse(edge.observe(Level.OFF))  // Fresh observer never inherits the old ON.
    }

    @Test fun exactAppOwnedRouteIsTheOnlyEligibleRoute() {
        assertTrue(pureSettings.shouldRequest(500L, 1_000L, projectionStable = true, calibration = false, alreadyRequested = false))
        for (screenWithOtherContent in listOf(
            pureSettings.copy(exactOwnSettings = false),
            pureSettings.copy(split = true),
            pureSettings.copy(assistant = true),
            pureSettings.copy(fullScreenMedia = true),
            pureSettings.copy(shellOverlay = true),
        )) {
            assertFalse(screenWithOtherContent.shouldRequest(0L, 1_000L, projectionStable = true, calibration = false, alreadyRequested = false))
        }
    }

    @Test fun noRequestDuringTransitionWithoutFocusOrAfterOneRequest() {
        assertFalse(pureSettings.shouldRequest(null, 1_000L, projectionStable = true, calibration = false, alreadyRequested = false))
        assertFalse(pureSettings.shouldRequest(501L, 1_000L, projectionStable = true, calibration = false, alreadyRequested = false))
        assertFalse(pureSettings.shouldRequest(0L, 1_000L, projectionStable = false, calibration = false, alreadyRequested = false))
        assertFalse(pureSettings.shouldRequest(0L, 1_000L, projectionStable = true, calibration = true, alreadyRequested = false))
        assertFalse(pureSettings.shouldRequest(0L, 1_000L, projectionStable = true, calibration = false, alreadyRequested = true))
    }
}
