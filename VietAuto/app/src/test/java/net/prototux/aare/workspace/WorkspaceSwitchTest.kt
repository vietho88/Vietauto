package net.prototux.aare.workspace

import org.junit.Assert.*
import org.junit.Test

class WorkspaceSwitchTest {
    @Test fun topControlsAvoidHorizontalDividers() {
        val rows = WorkspaceConfig(panes = 3, layout = "rows").tree()
        org.junit.Assert.assertEquals(listOf(false, true, true), (0..2).map { rows.hasDividerAbove(it) })
        val columns = WorkspaceConfig(panes = 3, layout = "columns").tree()
        org.junit.Assert.assertFalse((0..2).any { columns.hasDividerAbove(it) })
    }

    @Test fun closeOnlyMatchingVisibleSessions() {
        val config = WorkspaceConfig(panes = 2, packages = listOf("one", "two", "hidden", null))
        org.junit.Assert.assertNull(config.withoutSessions(mapOf(0 to "old", 1 to "two")))
        org.junit.Assert.assertNull(config.withoutSessions(mapOf(2 to "hidden")))
        val next = config.withoutSessions(mapOf(0 to "one", 1 to "two"))!!
        org.junit.Assert.assertEquals(listOf(null, null, "hidden", null), WorkspaceConfig.parse(next.toJson()).packages)
        org.junit.Assert.assertEquals("two", config.withoutSessions(mapOf(0 to "one"))!!.packages[1])
    }

    private val original = WorkspaceConfig(packages = listOf("left", "right", "hidden", null))
    private val keys = List(4) { "slot$it" }

    @Test fun failedOrTimedOutLaunchDoesNotReplaceTheOriginalOrTouchItsNeighbour() {
        val attempt = WorkspaceSwitch(original, 1, "candidate")
        assertTrue(attempt.needsLaunch)
        assertEquals(listOf("left"), attempt.layers(0))
        assertEquals(listOf("right", "candidate"), attempt.layers(1))
        assertNull(attempt.commitIfReady(attempt, original, true, false))
        assertNull(attempt.commitIfReady(null, original, true, true))
        assertEquals(listOf("left", "right", "hidden", null), original.packages)
        assertEquals(keys, attempt.paneKeys(keys))
    }

    @Test fun onlyTheActiveLaunchCanCommitWhileParkedAndOnTheSameLayout() {
        val first = WorkspaceSwitch(original, 0, "candidate")
        val retry = WorkspaceSwitch(original, 0, "candidate")
        assertNull(first.commitIfReady(retry, original, true, true))
        assertNull(retry.commitIfReady(retry, original, false, true))
        assertNull(retry.commitIfReady(retry, original.copy(panes = 1), true, true))
        assertNull(retry.commitIfReady(retry, original.select(0, "phone-edit"), true, true))
        assertEquals(listOf("candidate", "right", "hidden", null),
            retry.commitIfReady(retry, original, true, true)?.packages)
    }

    @Test fun swappingTwoVisibleAppsReusesTheirKeysWithoutStagingDuplicates() {
        val exchange = WorkspaceSwitch(original, 1, "left")
        assertFalse(exchange.needsLaunch)
        assertEquals(listOf("right"), exchange.layers(1))
        assertEquals(listOf("slot1", "slot0", "slot2", "slot3"), exchange.paneKeys(keys))
        assertEquals(listOf("right", "left", "hidden", null),
            exchange.commitIfReady(exchange, original, true, false)?.packages)
    }

    @Test fun movingFromAHiddenSlotMustActuallyStartTheAppFirst() {
        val reveal = WorkspaceSwitch(original, 0, "hidden")
        assertTrue(reveal.needsLaunch)
        assertNull(reveal.commitIfReady(reveal, original, true, false))
        assertEquals(listOf("hidden", "right", "left", null),
            reveal.commitIfReady(reveal, original, true, true)?.packages)
        assertEquals(keys, reveal.paneKeys(keys))
    }

    @Test fun sameAppDashboardAndClearingAreNotExternalLaunches() {
        for (target in listOf("left", WorkspaceConfig.DASHBOARD, null)) {
            val pick = WorkspaceSwitch(original, 0, target)
            assertFalse(pick.needsLaunch)
            assertEquals(keys, pick.paneKeys(keys))
            assertEquals(original.select(0, target), pick.commitIfReady(pick, original, true, false))
        }
    }
}
