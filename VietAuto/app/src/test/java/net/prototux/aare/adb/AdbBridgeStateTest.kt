package net.prototux.aare.adb

import org.junit.Assert.*
import org.junit.Test

class AdbBridgeStateTest {
    @org.junit.Test fun restartOnArrivalOnlyWithConsentAndOutsideManualPairing() {
        check(shouldRecover(true, AdbPhase.PAIRED, false, false))
        check(shouldRecover(true, AdbPhase.CONNECTED, false, false))
        check(shouldRecover(true, AdbPhase.CONNECTING, true, true))
        check(!shouldRecover(true, AdbPhase.PAIRED, true, false))
        check(!shouldRecover(true, AdbPhase.PAIRING, true, true))
        check(!shouldRecover(true, AdbPhase.CONNECTING, false, false))
        for (phase in AdbPhase.entries) check(!shouldRecover(false, phase, false, false))
    }
    @org.junit.Test fun staleTransportAfterSwitchingWifi() {
        check(lostTransport(IllegalStateException("connect() must be called first")))
        check(lostTransport(java.net.SocketException("closed")))
        check(!lostTransport(IllegalStateException("helper unavailable")))
        check(!lostTransport(SecurityException()))
    }

    @org.junit.Test fun reconnectOnlyDuringCarSessionAndBoundRetries() {
        var retry = CarReconnect()
        check(!retry.tick(false, false).shouldTry)
        val attempts = (1..100).filter {
            retry = retry.tick(true, false)
            retry.shouldTry
        }
        check(attempts == listOf(1, 4, 19, 37))
        check(retry.tick(true, true).tick(true, false).shouldTry)
        check(retry.tick(false, false).tick(true, false).shouldTry)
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
