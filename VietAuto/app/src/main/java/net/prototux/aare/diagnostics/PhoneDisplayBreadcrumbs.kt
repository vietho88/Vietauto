package net.prototux.aare.diagnostics

import android.hardware.display.DisplayManager
import android.os.Handler
import android.view.Display

/** Logs only changes in the default display's reported state, never its ID or contents. */
internal class PhoneDisplayPowerLog(private val record: (SupportEvent) -> Unit) {
    private var previous: SupportEvent? = null

    fun sample(state: Int?) {
        val event = when (state) {
            Display.STATE_ON, Display.STATE_VR -> SupportEvent.PHONE_SCREEN_ON
            Display.STATE_OFF -> SupportEvent.PHONE_SCREEN_OFF
            Display.STATE_DOZE, Display.STATE_DOZE_SUSPEND, Display.STATE_ON_SUSPEND -> SupportEvent.PHONE_SCREEN_DOZING
            else -> return // An absent/unknown display is not evidence it is off.
        }
        if (event != previous) {
            previous = event
            record(event)
        }
    }
}

/** Passive observer scoped to an active car Presentation. All callbacks run on [main]. */
internal class PhoneDisplayBreadcrumbs(private val displays: DisplayManager, private val main: Handler) :
    DisplayManager.DisplayListener {
    private var registered = false
    private val log = PhoneDisplayPowerLog { SupportLog.record(it) }

    fun start() {
        if (registered) return
        registered = runCatching { displays.registerDisplayListener(this, main) }.isSuccess
        sample()
    }

    fun stop() {
        if (!registered) return
        registered = false
        runCatching { displays.unregisterDisplayListener(this) }
    }

    private fun sample() {
        if (!registered) return
        // Read actual display state. isInteractive()/ACTION_SCREEN_OFF report device
        // interactivity, which is not the same as the screen state (e.g. always-on display).
        val state = runCatching { displays.getDisplay(Display.DEFAULT_DISPLAY)?.state }.getOrNull()
        log.sample(state)
    }

    override fun onDisplayChanged(displayId: Int) {
        if (displayId == Display.DEFAULT_DISPLAY) sample()
    }

    override fun onDisplayAdded(displayId: Int) {
        if (displayId == Display.DEFAULT_DISPLAY) sample()
    }

    override fun onDisplayRemoved(displayId: Int) = Unit
}
