package net.prototux.aare.workspace

import org.junit.Assert.*
import org.junit.Test

class WorkspaceConfigTest {
    @Test fun damagedPreferencesUseSafeDefaults() {
        assertEquals(WorkspaceConfig(), WorkspaceConfig.parse("broken"))
        val config = WorkspaceConfig.parse("""{"panes":99,"ratio":-3,"packages":["a","a","",null,"extra"]}""")
        assertEquals(4, config.panes)
        assertEquals(0.6f, config.ratio)
        assertEquals(listOf("a", null, null, null), config.packages)
    }

    @Test fun selectingAnAlreadyVisibleAppSwapsSlots() {
        val config = WorkspaceConfig(packages = listOf("maps", "music", "radio", null))
        assertEquals(listOf("music", "maps", "radio", null), config.select(0, "music").packages)
        assertEquals(listOf("maps", "music", null, "radio"), config.select(3, "radio").packages)
    }

    @Test fun changingLayoutRetainsHiddenSlotsAndSurvivesRestart() {
        val original = WorkspaceConfig(4, 0.7f, listOf("maps", null, "radio", "player"))
        val reduced = original.copy(panes = 1)
        assertEquals(reduced, WorkspaceConfig.parse(reduced.toJson()))
        assertEquals(original, WorkspaceConfig.parse(reduced.toJson()).copy(panes = 4))
    }

    @Test fun clearingASlotDoesNotMoveAnotherApp() {
        val original = WorkspaceConfig(packages = listOf("maps", "radio", null, null))
        assertEquals(listOf(null, "radio", null, null), original.select(0, null).packages)
    }

    @Test fun everyLayoutContainsEachSlotOnceWithPositiveWeights() {
        fun slots(node: WorkspaceNode): List<Int> = when (node) {
            is WorkspaceNode.Pane -> listOf(node.slot)
            is WorkspaceNode.Group -> {
                assertEquals(node.children.size, node.weights.size)
                assertTrue(node.weights.all { it > 0 && it.isFinite() })
                node.children.flatMap(::slots)
            }
        }
        for (count in 1..4) for (layout in WorkspaceConfig.layoutsFor(count)) {
            assertEquals((0 until count).toList(), slots(WorkspaceConfig(panes = count, layout = layout).tree()).sorted())
        }
    }

    @Test fun incompatibleLayoutIsResetWhenPaneCountChanges() {
        val four = WorkspaceConfig(panes = 4, layout = "grid")
        val two = four.copy(panes = 2).normalized()
        assertEquals("auto", two.layout)
        assertEquals(WorkspaceConfig(panes = 2).tree(), two.tree())
    }
}
