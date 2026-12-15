package net.prototux.aare.diagnostics

/** The trial is keyed only to an actual, observed ON -> OFF transition. */
internal class PhoneOffEdge {
    enum class Level { ON, OFF, OTHER }
    private var previous = Level.OTHER

    fun observe(level: Level): Boolean {
        val offEdge = previous == Level.ON && level == Level.OFF
        previous = level
        return offEdge
    }

    fun reset() { previous = Level.OTHER }
}

/** Main-thread-only gate; a full screen belonging to this app, not a hosted app or a pane. */
internal data class SettingsOffTrial(
    val exactOwnSettings: Boolean,
    val split: Boolean,
    val assistant: Boolean,
    val fullScreenMedia: Boolean,
    val shellOverlay: Boolean,
) {
    val ownSettingsOnly: Boolean
        get() = exactOwnSettings && !split && !assistant && !fullScreenMedia && !shellOverlay

    fun shouldRequest(stableSinceMs: Long?, nowMs: Long, projectionStable: Boolean, calibration: Boolean, alreadyRequested: Boolean): Boolean =
        ownSettingsOnly && stableSinceMs != null && nowMs - stableSinceMs >= SETTLE_MS &&
            projectionStable && !calibration && !alreadyRequested

    companion object {
        // The app switch animator may still be showing its outgoing app for up to 160 ms.
        const val SETTLE_MS = 500L
    }
}
