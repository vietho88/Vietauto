package net.prototux.aare.workspace

import net.prototux.aare.dock.*
import net.prototux.aare.ui.car.paneDpi
import net.prototux.aare.ui.car.paneBuffer
import net.prototux.aare.ui.car.displayDpi
import org.junit.Assert.*
import org.junit.Test

class WorkspaceHomeTest {
    @Test fun mapsAutoUsesHostedConnectionWithoutPhoneLaunch() {
        val request = WorkspaceSwitch(WorkspaceConfig(), 0, WorkspaceConfig.MAPS_AUTO)
        assertFalse(request.needsLaunch)
        assertTrue(request.after.available(emptySet(), emptySet()))
        assertTrue(WorkspacePresetChange(request.before, request.after).ready)
        assertTrue(WorkspaceSwitch(request.after, 0, WorkspaceConfig.MAPS_MOBILE).needsLaunch)
    }

    @Test fun tiktokKeepsPhoneLayoutOnSmallAndLargePanes() {
        val pkg = "com.ss.android.ugc.trill"
        assertEquals(384 to 640, paneBuffer(252, 420, pkg))
        assertEquals(384 to 768, paneBuffer(180, 360, pkg))
        assertEquals(1080 to 1920, paneBuffer(243, 432, pkg, 450))
        assertEquals(160, displayDpi(384, 640, 240, pkg))
        assertEquals(450, displayDpi(1080, 1920, 160, pkg))
    }

    @Test fun dragMovesInsteadOfDuplicating() {
        val order = listOf("a", "b", "c")
        assertEquals(listOf("c", "a", "b"), placeShortcut(order, "c", "a"))
        assertEquals(listOf("b", "c", "a"), placeShortcut(order, "a", null))
        assertEquals(order, placeShortcut(order, "b", "b"))
        assertEquals(order + "d", placeShortcut(order, "d", null))
    }

    @Test fun recentsExcludePinnedAppsAndKeepOriginalSettings() {
        val dock = DockConfig(entries = DockConfig.defaults() + DockEntry("pin", DockKind.APP, "a.pin"))
        val expected = listOf(WorkspaceConfig.MAPS_AUTO) + (1..60).map { "a.app$it" }
        val visible = dock.recentEntries(listOf("a.pin", WorkspaceConfig.DASHBOARD) + expected + expected)
        assertEquals(expected, visible.map { it.pkg })
        assertEquals("a.pin", dock.groups.second.last().pkg)
    }

    @Test fun densityRespectsCarAndDisplayLimits() {
        assertEquals(270 to 480, paneBuffer(180, 320))
        assertEquals(1280 to 720, paneBuffer(1280, 720))
        assertEquals(200 to 400, paneBuffer(100, 200))
        assertEquals(240, paneDpi(1280, 720, 240))
        assertEquals(160, paneDpi(360, 640, 240))
        assertEquals(120, paneDpi(128, 200, 240))
        assertEquals(160, paneDpi(800, 320, 240))
    }
}
