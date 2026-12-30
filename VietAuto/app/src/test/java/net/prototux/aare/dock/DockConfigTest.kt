package net.prototux.aare.dock

import net.prototux.aare.SettingsBackup
import net.prototux.aare.workspace.WorkspaceConfig
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class DockConfigTest {
    @Test fun musicOnlyExpandsIntoUnusedSpace() {
        assertEquals(48f, musicLimit(460f, 600f), 0f)
        assertEquals(96f, musicLimit(600f, 500f), 0f)
        assertEquals(144f, musicLimit(780f, 630f), 0f)
        assertEquals(192f, musicLimit(1200f, 400f), 0f)
        assertEquals(36f, musicLimit(36f, 0f), 0f)
    }

    @Test fun legacyRunningButtonIsDroppedWithoutChangingOtherShortcuts() {
        val custom = DockConfig().remove("trip")
        val legacy = JSONObject(custom.toJson())
        legacy.getJSONArray("entries").put(JSONObject().put("id", "running").put("kind", "RUNNING"))
        assertEquals(custom, DockConfig.parse(legacy.toString()))
        assertEquals(custom, DockConfig.parse(legacy.put("utilitiesVersion", 1).toString()))
    }

    @Test fun oldDockGetsBothUtilitiesOnceAndCanRemoveOrMoveThem() {
        val old = DockConfig(entries = DockConfig.defaults().filterNot { it.kind in listOf(DockKind.CLOCK, DockKind.AMOLED) })
        val json = JSONObject(old.toJson()).apply { remove("utilitiesVersion") }
        val upgraded = DockConfig.parse(json.toString())
        assertEquals(DockConfig(), upgraded)
        val changed = upgraded.remove("amoled").crossDivider("clock")
        assertEquals(changed, DockConfig.parse(changed.toJson()))
    }

    private val pair = WorkspaceConfig(packages = listOf("com.google.android.apps.maps", "com.google.android.youtube", null, null))

    @Test fun everyStyleAndBothGroupsSurviveRestart() {
        for (position in DockPosition.entries) for (size in DockSize.entries)
            for (background in DockBackground.entries) for (mode in DockMode.entries) {
                val c = DockConfig(position = position, size = size, background = background, mode = mode,
                    rounded = false, centered = true, floatX = .25f, floatY = .75f, musicWidget = true,
                    entries = DockConfig.defaults() + DockEntry("pair", DockKind.PRESET, title = "Maps + YouTube", snapshot = pair))
                assertEquals(c.normalized(), DockConfig.parse(c.toJson()))
            }
    }

    @Test fun draggingAnItemAcrossTheDividerMovesGroupsWithoutLosingEntries() {
        val c = DockConfig()
        val moved = c.move("apps", 3)
        assertFalse(moved.groups.first.any { it.id == "apps" })
        assertTrue(moved.groups.second.any { it.id == "apps" })
        assertEquals(c.entries.map { it.id }.toSet(), moved.entries.map { it.id }.toSet())
    }

    @Test fun draggingTheDividerReassignsTheBoundary() {
        val c = DockConfig().move("divider", -1)
        assertEquals(listOf("back", "apps"), c.groups.first.map { it.id })
        assertEquals("layout", c.groups.second.first().id)
    }

    @Test fun arrowMovesToOtherGroupAndMovesBack() {
        val moved = DockConfig().crossDivider("back")
        assertEquals("back", moved.groups.second.first().id)
        assertTrue(moved.crossDivider("back").groups.first.any { it.id == "back" })
        assertEquals(moved, moved.crossDivider("missing"))
    }

    @Test fun deletingAllButtonsKeepsOneProtectedDividerAndCanRestore() {
        var c = DockConfig()
        for (id in c.entries.map { it.id }) c = c.remove(id)
        assertEquals(listOf(DockKind.DIVIDER), c.entries.map { it.kind })
        assertTrue(c.groups.first.isEmpty() && c.groups.second.isEmpty())
        assertEquals(DockConfig(), DockConfig.parse(null))
    }

    @Test fun corruptAndOversizedStorageFallsBackSafely() {
        for (json in listOf("bad json", "[]", "x".repeat(100_000))) assertEquals(DockConfig(), DockConfig.parse(json))
        val future = JSONObject(DockConfig().toJson()).put("position", "BEYOND_SCREEN").put("size", "HUGE")
        assertEquals(DockPosition.BOTTOM, DockConfig.parse(future.toString()).position)
        assertEquals(DockSize.MEDIUM, DockConfig.parse(future.toString()).size)
    }

    @Test fun importedEntriesCannotInjectIntentsAndCannotDuplicateBuiltinControls() {
        val entries = listOf(DockEntry("a", DockKind.APP, pkg = "intent://open#Intent;end"),
            DockEntry("b", DockKind.APP, pkg = "https://evil.test"), DockEntry("c", DockKind.APP, pkg = "com.valid.app"),
            DockEntry("back1", DockKind.BACK), DockEntry("back2", DockKind.BACK), DockEntry("c", DockKind.HOME))
        val clean = DockConfig(entries = entries).normalized()
        assertEquals(1, clean.entries.count { it.kind == DockKind.APP })
        assertEquals(1, clean.entries.count { it.kind == DockKind.BACK })
        assertEquals(1, clean.entries.count { it.kind == DockKind.DIVIDER })
        assertEquals(clean.entries.size, clean.entries.map { it.id }.toSet().size)
    }

    @Test fun floatingButtonAlwaysReturnsInsideTheViewportAfterImport() {
        assertEquals(0f, DockConfig(floatX = -8f).normalized().floatX)
        assertEquals(1f, DockConfig(floatY = 8f).normalized().floatY)
        assertTrue(DockConfig(floatX = Float.NaN, floatY = Float.POSITIVE_INFINITY).normalized().floatX.isFinite())
        val c = DockConfig(floatX = Float.NaN, floatY = Float.POSITIVE_INFINITY)
        assertEquals(c.normalized(), DockConfig.parse(c.toJson()))
    }

    @Test fun hugeImportedListsAreBoundedAndStillKeepTheDivider() {
        val clean = DockConfig(entries = List(200) { DockEntry("id$it", DockKind.APP, pkg = "com.example.app$it") }).normalized()
        assertEquals(32, clean.entries.count { it.kind == DockKind.APP })
        assertEquals(1, clean.entries.count { it.kind == DockKind.DIVIDER })
        assertEquals(clean, DockConfig.parse(clean.toJson()))
    }

    @Test fun appPairKeepsItsVisibleLayoutButNotHiddenAppHistory() {
        val snapshot = pair.copy(packages = pair.packages.take(2) + listOf("com.hidden.app", null))
        val c = DockConfig(entries = listOf(DockEntry("pair", DockKind.PRESET, snapshot = snapshot))).normalized()
        assertNull(c.entries.first().snapshot!!.packages[2])
        assertEquals(2, c.entries.first().snapshot!!.panes)
    }

    @Test fun backupCarriesDockWithoutGrantingAppOrPassengerPermissions() {
        val c = DockConfig(mode = DockMode.FLOATING)
        val exported = SettingsBackup.export(mapOf(DockConfig.KEY to c.toJson(), "ignore_driving" to true,
            "standalone_apps" to true, "standalone_app_pkgs" to setOf("com.some.app")))
        val values = SettingsBackup.import(exported).values
        assertEquals(c, DockConfig.parse(values[DockConfig.KEY] as String))
        assertFalse(values.containsKey("ignore_driving"))
        assertFalse(values.containsKey("standalone_apps"))
    }
}
