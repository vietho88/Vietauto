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
internal class PhoneDisplayBreadcrumbs(
    private val displays: DisplayManager,
    private val main: Handler,
    // Main projection only. Null if not focused, torn down or replaced.
    private val progressWhileFocused: (() -> ProjectionOffSample?)? = null,
) : DisplayManager.DisplayListener {
    private var registered = false
    private val log = PhoneDisplayPowerLog { SupportLog.record(it) }
    private val frameWindow = ProjectionOffFrameWindow()
    private val finishFrameSample = Runnable {
        // A delayed handler must not count the first frames after wake as screen-off frames.
        val current = if (registered && isScreenOffOrSuspended(currentState()) == true)
            progressWhileFocused?.invoke() else null
        frameWindow.finish(current).forEach { SupportLog.record(it) }
    }

    fun start() {
        if (registered) return
        registered = runCatching { displays.registerDisplayListener(this, main) }.isSuccess
        sample()
    }

    fun stop() {
        cancelFrameSample()
        if (!registered) return
        registered = false
        runCatching { displays.unregisterDisplayListener(this) }
    }

    fun cancelFrameSample() {
        main.removeCallbacks(finishFrameSample)
        frameWindow.cancel()
    }

    private fun currentState(): Int? =
        runCatching { displays.getDisplay(Display.DEFAULT_DISPLAY)?.state }.getOrNull()

    private fun sample() {
        if (!registered) return
        // Read actual display state, not isInteractive()/ACTION_SCREEN_OFF (e.g. always-on display).
        val state = currentState()
        log.sample(state)
        val progress = progressWhileFocused ?: return
        val off = isScreenOffOrSuspended(state)
        if (off != true) main.removeCallbacks(finishFrameSample)
        if (frameWindow.observe(off, progress())) main.postDelayed(finishFrameSample, 1_750L)
    }

    private fun isScreenOffOrSuspended(state: Int?): Boolean? = when (state) {
        Display.STATE_ON, Display.STATE_VR -> false
        Display.STATE_OFF, Display.STATE_DOZE, Display.STATE_DOZE_SUSPEND, Display.STATE_ON_SUSPEND -> true
        else -> null
    }

    override fun onDisplayChanged(displayId: Int) {
        if (displayId == Display.DEFAULT_DISPLAY) sample()
    }

    override fun onDisplayAdded(displayId: Int) {
        if (displayId == Display.DEFAULT_DISPLAY) sample()
    }

    override fun onDisplayRemoved(displayId: Int) {
        if (displayId == Display.DEFAULT_DISPLAY) {
            cancelFrameSample()
            frameWindow.observe(null, null)
        }
    }
}
