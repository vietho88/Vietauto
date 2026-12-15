package net.prototux.aare.diagnostics

import android.view.Display
import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneDisplayPowerLogTest {
    @Test fun noHardwareDetailsOrDuplicateEventIsAddedToThePersistedLog() {
        var saved = ""
        val history = SupportHistory("", 5) { rows, _ -> saved = rows; true }
        val log = PhoneDisplayPowerLog { history.record(it) }

        repeat(3) { log.sample(Display.STATE_ON) }
        log.sample(Display.STATE_DOZE)
        log.sample(Display.STATE_DOZE_SUSPEND)
        log.sample(Display.STATE_OFF)
        log.sample(Display.STATE_UNKNOWN)
        log.sample(null)
        log.sample(Display.STATE_OFF)
        log.sample(Display.STATE_ON)

        assertEquals(listOf(
            "PHONE_SCREEN_ON", "PHONE_SCREEN_DOZING", "PHONE_SCREEN_OFF", "PHONE_SCREEN_ON",
        ), saved.lines().map { it.split('|')[2] })
        // Exactly the closed event vocabulary and existing timestamp/build, no IDs or errors.
        assertEquals(listOf("NONE||0"), saved.lines().map { it.split('|').drop(3).joinToString("|") }.distinct())
        val shared = SupportHistory(saved, 5) { _, _ -> true }.preview("0.4.1-vf6", 36)
        assertEquals(listOf(
            "PHONE_SCREEN_ON", "PHONE_SCREEN_OFF", "PHONE_SCREEN_DOZING", "PHONE_SCREEN_ON",
        ), shared.lines().drop(1).map { it.substringAfterLast(' ') })
    }

    @Test fun absentOrUnrecognizedSampleIsNotLoggedAsOff() {
        val entries = mutableListOf<SupportEvent>()
        val log = PhoneDisplayPowerLog { entries.add(it) }
        log.sample(null)
        log.sample(Display.STATE_UNKNOWN)
        log.sample(99)
        assertEquals(emptyList<SupportEvent>(), entries)
    }
}
