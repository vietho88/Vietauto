package net.prototux.aare.workspace

import org.junit.Assert.*
import org.junit.Test

class WorkspaceGuidanceTest {
    @Test fun oldLayoutRoundTripsAndDoesNotAcquireGuidanceAutomatically() {
        val old = WorkspaceConfig.parse("""{"panes":2,"ratio":0.6,"packages":["maps","music","radio",null],"layout":"columns"}""")
        assertEquals(listOf("maps", "music", "radio", null), old.packages)
        assertFalse(old.hasVisibleBuiltIn())
        assertEquals(old, WorkspaceConfig.parse(old.toJson()))
        val withGuidance = old.select(1, WorkspaceConfig.GUIDANCE)
        assertEquals(listOf("maps", WorkspaceConfig.GUIDANCE, "radio", null), withGuidance.packages)
        assertEquals(withGuidance, WorkspaceConfig.parse(withGuidance.toJson()))
        assertFalse(withGuidance.copy(panes = 1).hasVisibleBuiltIn())
        assertTrue(withGuidance.hasVisibleBuiltIn())
    }

    @Test fun builtInNeverStagesOrLaunchesEvenWhileAnotherSlotIsGated() {
        val original = WorkspaceConfig(packages = listOf("maps", "video", null, null))
        val pick = WorkspaceSwitch(original, 0, WorkspaceConfig.GUIDANCE)
        assertFalse(pick.needsLaunch)
        assertEquals(listOf("maps"), pick.layers(0))
        assertEquals(original.select(0, WorkspaceConfig.GUIDANCE), pick.commitIfReady(pick, original, true, false))
        assertNull(pick.commitIfReady(pick, original, false, false))
        assertFalse(WorkspaceConfig.mayShowPhoneApp(WorkspaceConfig.GUIDANCE, launcherReady = true))
        assertFalse(WorkspaceConfig.mayShowPhoneApp(WorkspaceConfig.DASHBOARD, launcherReady = true))
        assertFalse(WorkspaceConfig.mayShowPhoneApp("video", launcherReady = false))
        assertTrue(WorkspaceConfig.mayShowPhoneApp("maps", launcherReady = true))
    }

    @Test fun movingTheGuidancePaneReusesTheExistingSwapRules() {
        val before = WorkspaceConfig(packages = listOf(WorkspaceConfig.GUIDANCE, "maps", null, null))
        val swap = WorkspaceSwitch(before, 1, WorkspaceConfig.GUIDANCE)
        assertFalse(swap.needsLaunch)
        assertEquals(listOf("maps", WorkspaceConfig.GUIDANCE, null, null), swap.after.packages)
        assertEquals(listOf("right", "left", "bad3", "bad4"), swap.paneKeys(listOf("left", "right", "bad3", "bad4")))
    }

    @Test fun noRouteOrBlankGuidanceStaysEmptyAndNoStaleFieldsAreMerged() {
        val hosted = WorkspaceGuidance.current(" 200 m ", " ", maneuver = 3)
        val phone = WorkspaceGuidance.current("500 m", "Rẽ phải")
        assertNull(visibleWorkspaceGuidance(null, null))
        assertNull(WorkspaceGuidance.current(" ", null, maneuver = 3))
        assertEquals(WorkspaceGuidance("200 m", null, 3), visibleWorkspaceGuidance(hosted, phone))
        assertEquals(phone, visibleWorkspaceGuidance(null, phone))
        assertNull(WorkspaceGuidance.current("200 m", "200 m")!!.instruction)
    }
}
