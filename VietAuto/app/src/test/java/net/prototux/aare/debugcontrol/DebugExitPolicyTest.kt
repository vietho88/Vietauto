package net.prototux.aare.debugcontrol

import org.junit.Assert.*
import org.junit.Test

class DebugExitPolicyTest {
    @org.junit.Test fun onlyRestoreOncePerOptedInSession() {
        val start = DebugExitPolicy()
        check(!start.shouldRestore(true, false))
        check(!start.shouldRestore(false, true))
        check(start.shouldRestore(true, true))
        val car = start.update(true, true, 0, 30000)
        check(!car.shouldRestore(true, true))
        check(car.update(false, true, 1, 30000).shouldRestore(true, true))
    }
    @Test fun openingTheAppAwayFromTheCarDoesNotTurnOffAdb() {
        assertEquals(0L, DebugExitPolicy().update(false, true, 1000, 60000).deadline)
    }
    @Test fun actualDisconnectStartsTheChosenCountdown() {
        val connected = DebugExitPolicy().update(true, true, 1000, 60000)
        val left = connected.update(false, true, 2000, 60000)
        assertEquals(62000L, left.deadline)
        assertFalse(left.due(61999, false, true))
        assertTrue(left.due(62000, false, true))
        assertFalse(left.due(62000, true, true))
    }
    @Test fun reconnectAndOptOutBothCancelTheCountdown() {
        val waiting = DebugExitPolicy(false, 60000)
        assertEquals(0L, waiting.update(true, true, 5000, 60000).deadline)
        assertEquals(0L, waiting.update(false, false, 5000, 60000).deadline)
        assertFalse(waiting.due(60000, false, false))
    }
    @Test fun processRestartPreservesAPendingCountdownWithoutRestartingIt() {
        val restored = DebugExitPolicy(deadline = 60000).update(false, true, 30000, 60000)
        assertEquals(60000L, restored.deadline)
    }
}
