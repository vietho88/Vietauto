package net.prototux.aare

import org.junit.Assert.*
import org.junit.Test

class DriveModeTest {
    @Test fun upgradeAndSelection() {
        assertEquals(DriveMode.FULL, DriveMode.restore(null))
        assertEquals(DriveMode.FULL, DriveMode.restore("invalid"))
        for (mode in DriveMode.entries) assertEquals(mode, DriveMode.restore(mode.name))
        for (ready in listOf(false, true)) {
            assertTrue(DriveMode.LITE.lite(ready))
            assertFalse(DriveMode.FULL.lite(ready))
            assertEquals(!ready, DriveMode.AUTO.lite(ready))
        }
    }

    @Test fun mirrorNeedsParkedUnlockedTubeHaus() {
        assertTrue(tubeVisible(false, false, TUBE_PACKAGE))
        assertFalse(tubeVisible(true, false, TUBE_PACKAGE))
        assertFalse(tubeVisible(false, true, TUBE_PACKAGE))
        assertFalse(tubeVisible(false, false, null))
        assertFalse(tubeVisible(false, false, "other.app"))
    }

    @Test fun serverRequiresHttpsWithoutEmbeddedCredentials() {
        assertTrue(tubeServerValid("https://tube.example.org:8443/home"))
        for (url in listOf("", "https://", "http://example.org", "https://a:b@example.org",
            "file:///tmp", "https://example.org:99999")) assertFalse(tubeServerValid(url))
    }
}
