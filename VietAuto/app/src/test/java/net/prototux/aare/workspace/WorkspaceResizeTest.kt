package net.prototux.aare.workspace

import org.junit.Assert.*
import org.junit.Test

class WorkspaceResizeTest {
    @Test fun dragChangesOnlyTheAdjacentPanesAndPreservesTotalArea() {
        val after = resizeWorkspaceWeights(listOf(1f, 1f, 1f, 1f), 1, 0.1f, 0.1f)
        assertEquals(0.25f, after[0], 0.0001f)
        assertEquals(0.35f, after[1], 0.0001f)
        assertEquals(0.15f, after[2], 0.0001f)
        assertEquals(0.25f, after[3], 0.0001f)
        assertEquals(1f, after.sum(), 0.0001f)
    }

    @Test fun longDragsRespectMinimumSizesAndCannotCollapseAnApp() {
        val right = resizeWorkspaceWeights(listOf(0.6f, 0.4f), 0, 100f, 0.2f)
        val left = resizeWorkspaceWeights(listOf(0.6f, 0.4f), 0, -100f, 0.2f)
        assertEquals(listOf(0.8f, 0.2f).sum(), right.sum(), 0.0001f)
        assertEquals(0.2f, right[1], 0.0001f)
        assertEquals(0.2f, left[0], 0.0001f)
        assertTrue((left + right).all { it > 0 })
    }

    @Test fun nestedGridHandlesHaveIndependentSavedSizes() {
        val saved = WorkspaceConfig(panes = 4, layout = "grid")
            .resize("root", listOf(0.4f, 0.6f))
            .resize("root.0", listOf(0.7f, 0.3f))
            .resize("root.1", listOf(0.55f, 0.45f))
        val restored = WorkspaceConfig.parse(saved.toJson()).tree() as WorkspaceNode.Group
        assertEquals(listOf(0.4f, 0.6f), restored.weights)
        assertEquals(listOf(0.7f, 0.3f), (restored.children[0] as WorkspaceNode.Group).weights)
        assertEquals(listOf(0.55f, 0.45f), (restored.children[1] as WorkspaceNode.Group).weights)
    }

    @Test fun changingLayoutsRetainsTheirIndividualSizes() {
        val two = WorkspaceConfig().resize("root", listOf(0.65f, 0.35f))
        val grid = two.copy(panes = 4).resize("root", listOf(0.4f, 0.6f))
        assertEquals(listOf(0.65f, 0.35f), (grid.copy(panes = 2).tree() as WorkspaceNode.Group).weights)
        val resetGrid = grid.resetSizes()
        assertEquals(listOf(0.65f, 0.35f), (resetGrid.copy(panes = 2).tree() as WorkspaceNode.Group).weights)
        assertEquals(listOf(1f, 1f), (resetGrid.tree() as WorkspaceNode.Group).weights)
    }

    @Test fun choosingAPresetReplacesTheRootDragOverride() {
        val c = WorkspaceConfig().resize("root", listOf(0.65f, 0.35f)).withRatio(0.5f)
        assertEquals(listOf(0.5f, 0.5f), (c.tree() as WorkspaceNode.Group).weights)
    }

    @Test fun malformedSavedWeightsAreIgnored() {
        val bad = WorkspaceConfig.parse("""{"panes":2,"splits":{"2:columns:root":[0,-1],"bad":[0.4,0.6]}}""")
        assertTrue(bad.splitWeights.isEmpty())
        assertTrue((bad.tree() as WorkspaceNode.Group).weights.all { it > 0 })
    }
}
