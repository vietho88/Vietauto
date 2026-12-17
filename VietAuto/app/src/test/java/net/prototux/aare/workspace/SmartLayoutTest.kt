package net.prototux.aare.workspace

import net.prototux.aare.dock.songProgress
import org.junit.Assert.*
import org.junit.Test

class SmartLayoutTest {
    @Test fun equalizesOnlySelectedPair() {
        assertEquals(listOf(.25f, .375f, .375f), equalPair(listOf(.25f, .5f, .25f), 1))
        assertEquals(listOf(.5f,.5f), equalPair(listOf(.7f,.3f), 0))
    }

    @Test fun swapIncludesEmptySlotsAndPreservesSizes() {
        val original = WorkspaceConfig(packages = listOf("test.maps", null, null, null)).resize("root",listOf(.7f,.3f))
        val moved = original.copy(packages = original.packages.exchange(0,1))
        assertEquals(listOf(null, "test.maps", null, null), moved.packages)
        assertEquals(original, moved.copy(packages = moved.packages.exchange(1,0)))
        assertEquals(original.packages, original.packages.exchange(0,4))
    }

    @Test fun zoomChoosesExactlyOneBranchForEveryLayout() {
        for (n in 2..4) for (layout in WorkspaceConfig.layoutsFor(n)) {
            val root = WorkspaceConfig(panes=n,layout=layout).tree() as WorkspaceNode.Group
            assertFalse(root.includes(null))
            for (i in 0 until n) assertEquals(1,root.children.count { it.includes(i) })
        }
    }

    @Test fun progressHandlesPauseSpeedAndUnknownDuration() {
        assertEquals(.5f,songProgress(1000,4000,500,2f),.001f)
        assertEquals(.25f,songProgress(1000,4000,500,0f),.001f)
        assertEquals(0f,songProgress(1000,0,0,1f),.001f)
        assertEquals(1f,songProgress(1000,4000,5000,1f),.001f)
    }
}
