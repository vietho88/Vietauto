package net.prototux.aare.adb

import org.junit.Assert.*
import org.junit.Test

class AdbBridgeStateTest {
    @Test fun onlyRestartAfterFailureWithConsentAndOutsideManualPairing() {
        val fresh = CarReconnect()
        check(!fresh.mayRestart(true, AdbPhase.PAIRED, false))
        val failed = fresh.failed()
        check(failed.mayRestart(true, AdbPhase.PAIRED, false))
        check(!failed.mayRestart(true, AdbPhase.PAIRED, true))
        check(!failed.failed().mayRestart(true, AdbPhase.PAIRED, false))
        for (phase in AdbPhase.entries) {
            check(!failed.mayRestart(false, phase, false))
            if (phase != AdbPhase.PAIRED) check(!failed.mayRestart(true, phase, false))
        }
    }
    @Test fun oneRestartPerSessionEvenAfterAnotherOutage() {
        val recovered = CarReconnect().failed().copy(restarted = true).online()
        check(!recovered.failed().mayRestart(true, AdbPhase.PAIRED, false))
        check(CarReconnect().failed().mayRestart(true, AdbPhase.PAIRED, false))
    }
    @org.junit.Test fun staleTransportAfterSwitchingWifi() {
        check(lostTransport(IllegalStateException("connect() must be called first")))
        check(lostTransport(java.net.SocketException("closed")))
        check(!lostTransport(IllegalStateException("helper unavailable")))
        check(!lostTransport(SecurityException()))
    }

    @Test fun delaysGrowAndRetriesAreBoundedUntilTheNextConnection() {
        var retry = CarReconnect()
        val delays = mutableListOf<Long>()
        repeat(100) {
            if (!retry.exhausted) {
                retry = retry.failed()
                delays.add(retry.retryDelayMs)
            }
        }
        assertEquals(listOf(2_000L, 5_000L, 12_000L, 0L), delays)
        check(retry.exhausted)
        assertEquals(CarReconnect(), retry.online())
    }

    @org.junit.Test fun resumeRequiresSavedIdentityAndIdleWirelessSession() {
        val s = AdbBridgeState(AdbPhase.PAIRED)
        check(s.canResume(true, false, true, false))
        check(!s.canResume(false, false, true, false))
        check(!s.canResume(true, true, true, false))
        check(!s.canResume(true, false, false, false))
        check(!s.canResume(true, false, true, true))
        check(!s.connecting().connected().canResume(true, false, true, false))
        check(!s.pairingStarted().canResume(true, false, true, false))
    }
    @Test fun failedProbeIsDistinctFromPendingAndResetsOnDisconnect() {
        val e = AdbBridgeState(AdbPhase.CONNECTED).helperResult(AdbHelper.WIFI, false)
        check(e.checked == setOf(AdbHelper.WIFI) && e.helpers.isEmpty())
        check(e.disconnected().checked.isEmpty())
    }

    @Test fun pairingDoesNotImplyConnectionOrAudio() {
        val paired = AdbBridgeState().pairingStarted().pairingFinished(true)
        assertEquals(AdbPhase.PAIRED, paired.phase)
        assertFalse(paired.audioReady)
        assertFalse(paired.launcherReady)
        assertFalse(paired.helperResult(AdbHelper.AUDIO, true).audioReady)
    }

    @Test fun helpersBecomeAvailableSeparatelyAndDisconnectClearsBoth() {
        val connected = AdbBridgeState().pairingStarted().pairingFinished(true).connecting().connected()
        val audio = connected.helperResult(AdbHelper.AUDIO, true)
        assertTrue(audio.audioReady)
        assertFalse(audio.launcherReady)
        val both = audio.helperResult(AdbHelper.LAUNCHER, true)
        assertTrue(both.launcherReady)
        val disconnected = both.disconnected()
        assertEquals(AdbPhase.PAIRED, disconnected.phase)
        assertFalse(disconnected.audioReady)
        assertFalse(disconnected.launcherReady)
        assertFalse(disconnected.connecting().connected().audioReady)
    }

    @Test fun failedPairingAndForgettingDiscardReadiness() {
        assertEquals(AdbBridgeState(), AdbBridgeState().pairingStarted().pairingFinished(false))
        assertEquals(AdbBridgeState(), AdbBridgeState().pairingStarted().pairingFinished(true).forget())
        assertEquals(AdbPhase.UNPAIRED, AdbBridgeState().connected().phase)
    }

    @Test fun rejectsInvalidCodesAndPorts() {
        assertTrue(AdbPairingInput.validCode("012345"))
        for (code in listOf("12345", "1234567", "12 456", "１２３４５６")) assertFalse(AdbPairingInput.validCode(code))
        for (port in listOf("", "0", "65536", "-1", " 1234", "1234\n")) assertFalse(AdbPairingInput.validPort(port))
        assertTrue(AdbPairingInput.validPort("65535"))
    }
}
