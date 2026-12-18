package net.prototux.aare.diagnostics

import net.prototux.aare.adb.*
import org.junit.Assert.*
import org.junit.Test

class DiagnosticChecksTest {
    private fun facts() = DiagnosticFacts(AdbBridgeState(), false, false, false,
        true, true, true, true, true, false)

    @Test fun idleCarIsNotReportedAsFailure() {
        val result = diagnosticChecks(facts()).single { it.target == DiagnosticTarget.CONNECTION }
        assertEquals(DiagnosticLevel.IDLE, result.level)
    }

    @Test fun liveTransportDoesNotImplyWorkingHelpers() {
        val checks = diagnosticChecks(facts().copy(bridge = AdbBridgeState(AdbPhase.CONNECTED)))
        assertEquals(DiagnosticLevel.READY, checks[0].level)
        assertEquals(DiagnosticLevel.UNKNOWN, checks[1].level)
        assertEquals(DiagnosticLevel.UNKNOWN, checks[2].level)
    }

    @Test fun failedAudioDoesNotInvalidateLauncher() {
        val bridge = AdbBridgeState(AdbPhase.CONNECTED)
            .helperResult(AdbHelper.LAUNCHER, true).helperResult(AdbHelper.AUDIO, false)
        val checks = diagnosticChecks(facts().copy(bridge = bridge))
        assertEquals(DiagnosticLevel.READY, checks[1].level)
        assertEquals(DiagnosticLevel.ATTENTION, checks[2].level)
    }

    @Test fun staleHelpersAreNeverReadyAfterTransportLoss() {
        val checks = diagnosticChecks(facts().copy(bridge = AdbBridgeState(
            AdbPhase.PAIRED, setOf(AdbHelper.LAUNCHER, AdbHelper.AUDIO))))
        assertTrue(checks.take(3).none { it.level == DiagnosticLevel.READY })
    }

    @Test fun unreadablePermissionIsUnknownRatherThanGranted() {
        val check = diagnosticChecks(facts().copy(notificationAccess = null))
            .single { it.target == DiagnosticTarget.NOTIFICATIONS }
        assertEquals(DiagnosticLevel.UNKNOWN, check.level)
    }

    @Test fun missingPermissionPointsToCorrectSettings() {
        val checks = diagnosticChecks(facts().copy(notificationAccess = false, batteryUnrestricted = false))
        assertEquals(DiagnosticLevel.ATTENTION, checks.single { it.target == DiagnosticTarget.NOTIFICATIONS }.level)
        assertEquals(DiagnosticLevel.ATTENTION, checks.single { it.target == DiagnosticTarget.BATTERY }.level)
    }

    @Test fun recoveredConnectionDoesNotShowPreviousError() {
        val check = diagnosticChecks(facts().copy(connected = true, sessionError = true))
            .single { it.target == DiagnosticTarget.CONNECTION }
        assertEquals(DiagnosticLevel.READY, check.level)
    }
}
