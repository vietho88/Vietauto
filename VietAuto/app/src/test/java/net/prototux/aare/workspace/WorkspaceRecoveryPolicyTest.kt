package net.prototux.aare.workspace

import net.prototux.aare.launch.LaunchPhase

import org.junit.Assert.*
import org.junit.Test
import net.prototux.aare.workspace.WorkspaceHelperStatus.*

class WorkspaceRecoveryPolicyTest {
    @Test fun onlyLostOrFailedPanesGetTwoRetries() {
        with(WorkspaceRecoveryPolicy) {
            for (phase in listOf(null, LaunchPhase.STARTING, LaunchPhase.STARTED))
                assertNull(retryDelayMs(phase, 0, true, true, false))
            for (phase in listOf(LaunchPhase.DIED, LaunchPhase.FAILED)) {
                assertEquals(2_000L, retryDelayMs(phase, 0, true, true, false))
                assertEquals(6_000L, retryDelayMs(phase, 1, true, true, false))
                assertNull(retryDelayMs(phase, 2, true, true, false))
                assertNull(retryDelayMs(phase, 0, false, true, false))
                assertNull(retryDelayMs(phase, 0, true, false, false))
                assertNull(retryDelayMs(phase, 0, true, true, true))
            }
        }
    }

    @Test fun readinessSeparatesRootPermissionAndUnsupportedDevice() {
        assertEquals(READY, WorkspaceRecoveryPolicy.helper(true, true, true, false, false))
        assertEquals(DISABLED, WorkspaceRecoveryPolicy.helper(false, true, true, true, false))
        assertEquals(UNSUPPORTED, WorkspaceRecoveryPolicy.helper(true, false, false, true, false))
        assertEquals(START_SHIZUKU, WorkspaceRecoveryPolicy.helper(true, true, false, false, false))
        assertEquals(ALLOW_SHIZUKU, WorkspaceRecoveryPolicy.helper(true, true, false, true, true))
        assertEquals(CHECK_SHIZUKU, WorkspaceRecoveryPolicy.helper(true, true, false, true, false))
    }

    @Test fun phoneDistinguishesFailedLinkFromUnavailableHelper() {
        with(WorkspaceRecoveryPolicy) {
            assertEquals(WorkspaceRecoverySurface.CAR_LINK, phoneSurface(false, true, false, READY))
            assertEquals(WorkspaceRecoverySurface.NONE, phoneSurface(true, false, false, START_SHIZUKU))
            assertEquals(WorkspaceRecoverySurface.PHONE_HELPER, phoneSurface(true, false, true, ALLOW_SHIZUKU))
            assertEquals(WorkspaceRecoverySurface.NONE, phoneSurface(true, false, true, READY))
            assertEquals(WorkspaceRecoverySurface.NONE, phoneSurface(false, false, false, START_SHIZUKU))
            assertEquals(WorkspaceRecoverySurface.NONE, phoneSurface(true, false, true, DISABLED))
        }
    }

    @Test fun losingHelperDoesNotUnmountAPaneOrStartANewOne() {
        assertTrue(WorkspaceRecoveryPolicy.mountPhonePane(START_SHIZUKU, alreadyMounted = true))
        assertFalse(WorkspaceRecoveryPolicy.mountPhonePane(START_SHIZUKU, alreadyMounted = false))
        assertTrue(WorkspaceRecoveryPolicy.mountPhonePane(READY, alreadyMounted = false))
        assertFalse(WorkspaceRecoveryPolicy.mountPhonePane(DISABLED, alreadyMounted = true))
    }
}
