package net.prototux.aare.diagnostics

/**
 * One bounded observation of an encoder generation while the phone display is off or suspended.
 * The caller verifies video focus, owns the timer and cancels on focus loss and display teardown.
 * "Present" means encoder callbacks, not new picture content or successful playback on the car.
 * Main thread only.
 */
internal class ProjectionOffFrameWindow {
    private var off = false
    private var baseline: Long? = null

    /** True if the caller should schedule a single delayed observation. Unknown is not off. */
    fun observe(isOff: Boolean?, frames: Long?): Boolean {
        if (isOff != true) {
            off = false
            cancel()
            return false
        }
        if (off) return false // e.g. OFF -> DOZE is still the same dark interval.
        off = true
        baseline = frames
        return frames != null
    }

    fun cancel() {
        baseline = null
    }

    fun finish(frames: Long?): SupportEvent? {
        val start = baseline
        cancel()
        if (frames == null || start == null || frames < start) return null
        return if (frames == start) SupportEvent.PROJECTION_OFF_NO_FRAMES
        else SupportEvent.PROJECTION_OFF_FRAMES_PRESENT
    }
}
