package net.prototux.aare.workspace

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class WorkspaceGeometryTest {
    @Test fun carSurfacesStayFlushWhenEditingAndAtRest() {
        for (editing in listOf(false, true)) {
            val spacing = workspaceSpacing(0.dp, editing)
            assertEquals(0.dp, spacing)
            // At 60/40 on an 800 dp-wide workspace, the grip is centred on x=480.
            assertEquals(456.dp, workspaceHandleStart(480.dp, spacing, 48.dp, 800.dp))
        }
    }

    @Test fun nestedTargetsAreClampedToTheirOwnBounds() {
        assertEquals(0.dp, workspaceHandleStart(8.dp, 0.dp, 48.dp, 160.dp))
        assertEquals(112.dp, workspaceHandleStart(155.dp, 0.dp, 48.dp, 160.dp))
        assertEquals(0.dp, workspaceHandleStart(16.dp, 0.dp, 48.dp, 32.dp))
    }

    @Test fun sameGroupSwapPreservesSurfaceIdentityWithoutReusingGroupKeys() {
        val first = WorkspaceNode.Pane(0)
        val second = WorkspaceNode.Pane(1)
        val before = listOf("slot0", "slot1")
        val after = before.reversed()
        assertEquals(workspaceChildKey(first, 0, before), workspaceChildKey(second, 1, after))
        assertEquals(workspaceChildKey(second, 1, before), workspaceChildKey(first, 0, after))
        assertEquals(0, workspaceChildKey(WorkspaceConfig().tree(), 0, before))
        assertEquals(1, workspaceChildKey(second, 1, emptyList()))
    }

    @Test fun phonePreviewStillReservesItsGutter() {
        assertEquals(3.dp, workspaceSpacing(3.dp, false))
        assertEquals(28.dp, workspaceSpacing(8.dp, true))
        assertEquals(80.dp, workspaceHandleStart(80.dp, 28.dp, 28.dp, 160.dp))
    }
}
