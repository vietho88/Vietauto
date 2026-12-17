package net.prototux.aare.diagnostics

import android.hardware.display.DisplayManager
import android.os.Handler
import android.view.Display
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import net.prototux.aare.launch.LaunchSession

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
    private val onRealScreenOff: (() -> Unit)? = null,
) : DisplayManager.DisplayListener {
    private var registered = false
    private var check: Job? = null
    private var token = 0L
    private var sampledOff = false
    private fun endCheck() {
        check?.cancel()
        if (check != null) LaunchSession.cancelSleepCheck(token)
        sampledOff = false
        check = null
    }

    fun checkDarkDisplay() {
        val progress = progressWhileFocused ?: return
        val state = currentState()
        if (!registered || isScreenOffOrSuspended(state) != true) {
            endCheck()
            return
        }
        if (check?.isCompleted == true && !sampledOff && state == Display.STATE_OFF) endCheck()
        if (check != null || progress() == null) return
        sampledOff = state == Display.STATE_OFF
        token = LaunchSession.beginSleepCheck()
        check = CoroutineScope(Dispatchers.Main.immediate).launch {
            LaunchSession.checkSleep(token, { if (currentState() == Display.STATE_OFF) "Tắt" else "Doze" }) {
                if (registered && isScreenOffOrSuspended(currentState()) == true) progress() else null
            }
        }
    }

    private val log = PhoneDisplayPowerLog { SupportLog.record(it) }
    private val frameWindow = ProjectionOffFrameWindow()
    private val trialEdge = onRealScreenOff?.let { PhoneOffEdge() }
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
        trialEdge?.reset()
        cancelFrameSample()
        if (!registered) return
        registered = false
        runCatching { displays.unregisterDisplayListener(this) }
    }

    fun cancelFrameSample() {
        endCheck()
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
        checkDarkDisplay()
        val progress = progressWhileFocused
        if (progress != null) {
            val off = isScreenOffOrSuspended(state)
            if (off != true) main.removeCallbacks(finishFrameSample)
            if (frameWindow.observe(off, progress())) main.postDelayed(finishFrameSample, 1_750L)
        }
        val trialLevel = when (state) {
            Display.STATE_ON -> PhoneOffEdge.Level.ON
            Display.STATE_OFF -> PhoneOffEdge.Level.OFF
            else -> PhoneOffEdge.Level.OTHER
        }
        // Record the passive sample's baseline before making the optional request.
        if (trialEdge?.observe(trialLevel) == true && currentState() == Display.STATE_OFF) {
            onRealScreenOff?.invoke()
        }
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
            trialEdge?.reset()
            cancelFrameSample()
            frameWindow.observe(null, null)
        }
    }
}
