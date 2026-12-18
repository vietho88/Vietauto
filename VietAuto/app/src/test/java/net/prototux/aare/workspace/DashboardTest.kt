package net.prototux.aare.workspace

import org.junit.Assert.*
import org.junit.Test

class DashboardTest {
    @Test fun formatsElapsedIncludingPodcasts() {
        assertEquals("0:00", trackTime(-100))
        assertEquals("3:05", trackTime(185999))
        assertEquals("1:00:01", trackTime(3601000))
    }

    @Test fun ignoresStaleAndInvalidSpeeds() {
        assertNull(validSpeed(8f, 5001))
        assertNull(validSpeed(8f, -1))
        assertNull(validSpeed(-1f, 1))
        assertNull(validSpeed(Float.NaN, 1))
        assertEquals(0f, validSpeed(0f, 5000))
    }

    @Test fun mapsAndDashboardSwapWithoutDuplicates() {
        val old = WorkspaceConfig(packages = listOf(WorkspaceConfig.DASHBOARD, "test.maps", null, null))
        val next = old.select(0, "test.maps").select(1, WorkspaceConfig.DASHBOARD).withRatio(.6f)
        assertEquals(listOf("test.maps", WorkspaceConfig.DASHBOARD), next.packages.take(2))
        assertTrue(next.available(setOf("test.maps"), setOf("test.maps")))
    }
}
