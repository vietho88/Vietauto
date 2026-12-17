package net.prototux.aare.service

import org.junit.Assert.*
import org.junit.Test

class SmartConnectTest {
    @Test fun prefersLastSuccessfulCarStillInRange() {
        assertEquals("bb", preferredCar(listOf("new", "aa", "bb"), listOf("AA", "BB", "CC")) { true })
    }

    @Test fun blockedCarCannotWinEvenWhenKnown() {
        assertEquals("new", preferredCar(listOf("aa", "new"), listOf("aa")) { it != "aa" })
        assertNull(preferredCar(listOf("aa"), listOf("aa")) { false })
    }

    @Test fun neverDialsHistoryWhenNoCarIsConnected() {
        assertNull(preferredCar(emptyList(), listOf("aa")) { true })
        assertEquals("bb", preferredCar(listOf("bb", "cc"), emptyList()) { true })
    }
}
