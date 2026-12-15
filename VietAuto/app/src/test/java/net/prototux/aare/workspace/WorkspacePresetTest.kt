package net.prototux.aare.workspace

import org.junit.Assert.*
import org.junit.Test

class WorkspacePresetTest {
    private val initial = WorkspaceConfig(2, 0.6f, listOf("map", "music", "hidden", null))
        .resize("root", listOf(0.63f, 0.37f))
    private val trip = initial.select(1, "traffic").withRatio(0.7f)
    private val packages = setOf("map", "music", "traffic")

    @Test fun savingBothDoesNotWriteTheActiveLayoutOrCoupleTheSnapshots() {
        val storage = mutableMapOf("vf6_workspace" to initial.toJson())
        storage[WorkspacePreset.COMMUTE.key] = initial.snapshot().toJson()
        storage[WorkspacePreset.TRIP.key] = trip.snapshot().toJson()
        assertEquals(3, storage.size)
        assertEquals(initial.toJson(), storage["vf6_workspace"])
        assertEquals(initial.snapshot(), WorkspacePreset.read(storage[WorkspacePreset.COMMUTE.key]))
        assertEquals(trip.snapshot(), WorkspacePreset.read(storage[WorkspacePreset.TRIP.key]))
        storage[WorkspacePreset.TRIP.key] = initial.snapshot().toJson()
        assertEquals(initial.snapshot(), WorkspacePreset.read(storage[WorkspacePreset.COMMUTE.key]))
    }

    @Test fun emptyCorruptOrUnselectedSnapshotsAreNotRestored() {
        for (raw in listOf(null, "{", "{}", WorkspaceConfig().toJson(),
            WorkspaceConfig(packages = listOf(null, null, "hidden", null)).toJson())) {
            assertNull(WorkspacePreset.read(raw))
        }
        assertFalse(WorkspaceConfig().available(packages, packages))
    }

    @Test fun dockRestoresNestedSplitWeightsAndPreservesOtherLayoutHistory() {
        val nested = WorkspaceConfig(3, 0.7f, listOf("music", "map", "traffic", null), "main_left")
            .resize("root", listOf(0.7f, 0.3f)).resize("root.1", listOf(0.41f, 0.59f))
        val stored = WorkspacePreset.read(nested.snapshot().toJson())!!
        val change = WorkspacePresetChange(initial, stored)
        assertEquals(nested.tree(), change.after.tree())
        assertEquals(nested.packages, change.after.packages)
        assertEquals(initial.splitWeights.values.first(), change.after.splitWeights[initial.splitKey("root")])
        val back = WorkspacePresetChange(change.after, initial.snapshot())
        assertEquals(initial.tree(), back.after.tree())
        assertEquals("traffic", back.after.packages[2])
    }

    @Test fun presetRatioReplacesCustomSplitWithoutErasingHiddenApps() {
        val change = WorkspacePresetChange(initial, trip.snapshot())
        assertEquals(listOf("map", "traffic", "hidden", null), change.after.packages)
        assertEquals(trip.tree(), change.after.tree())
        assertTrue(change.after.splitWeights.isEmpty())
    }

    @Test fun startAndCommitRequireAnActiveUnchangedAllowedAndInstalledSelection() {
        val change = WorkspacePresetChange(initial, trip)
        assertTrue(change.valid(change, initial, true, packages, packages))
        assertFalse(change.valid(change, initial, false, packages, packages))
        assertFalse(change.valid(change, trip, true, packages, packages))
        assertFalse(change.valid(change, initial, true, packages - "traffic", packages))
        assertFalse(change.valid(change, initial, true, packages, packages - "map"))
        change.started("map")
        change.started("map")
        assertFalse(change.ready)
        change.started("traffic")
        assertTrue(change.ready)
        assertFalse(change.valid(null, initial, true, packages, packages))
        assertFalse(change.valid(WorkspacePresetChange(initial, trip), initial, true, packages, packages))
        assertEquals("music", initial.packages[1])
    }

    @Test fun dashboardHasNoLaunchCallbackAndReusedAppsKeepTheirKeys() {
        val dashboard = WorkspaceConfig(packages = listOf(WorkspaceConfig.DASHBOARD, null, null, null))
        assertTrue(dashboard.available(emptySet(), emptySet()))
        assertTrue(WorkspacePresetChange(initial, dashboard).ready)
        val swap = WorkspacePresetChange(initial, initial.select(1, "map"))
        val keys = listOf("0", "1", "2", "3")
        assertEquals(listOf("1", "0", "2", "3"), swap.paneKeys(keys))
        val mixed = WorkspacePresetChange(initial, trip.select(0, "hidden"))
        assertEquals("2", mixed.paneKeys(keys).first())
        assertEquals(keys.toSet(), mixed.paneKeys(keys).toSet())
    }
}
