package net.prototux.aare.diagnostics

/** Ephemeral counter snapshots only: neither counts nor generation are saved in the support log. */
internal data class ProjectionOffSample(
    val encoded: Long,
    val generation: Int,
    val writes: Long,
    val acks: Int,
    val ackless: Boolean,
)

/**
 * One observation per dark episode. The caller binds the probe to one encoder generation,
 * verifies video focus, owns the timer and cancels on focus loss and display teardown.
 * Writes are local transport writes, not delivery. Acks are observations, not proof of
 * display or of a particular frame; they may acknowledge previously queued data.
 * Main thread only.
 */
internal class ProjectionOffFrameWindow {
    private var off = false
    private var baseline: ProjectionOffSample? = null

    /** True if the caller should schedule a single delayed observation. Unknown is not off. */
    fun observe(isOff: Boolean?, sample: ProjectionOffSample?): Boolean {
        if (isOff != true) {
            off = false
            cancel()
            return false
        }
        if (off) return false // e.g. OFF -> DOZE is still the same dark interval.
        off = true
        baseline = sample
        return sample != null
    }

    fun cancel() {
        baseline = null
    }

    fun finish(sample: ProjectionOffSample?): List<SupportEvent> {
        val start = baseline
        cancel()
        if (sample == null || start == null || sample.generation != start.generation ||
            sample.encoded < start.encoded || sample.writes < start.writes || sample.acks < start.acks
        ) return emptyList()
        return listOf(
            if (sample.encoded > start.encoded) SupportEvent.PROJECTION_OFF_FRAMES_PRESENT
            else SupportEvent.PROJECTION_OFF_NO_FRAMES,
            if (sample.writes > start.writes) SupportEvent.PROJECTION_OFF_WRITES_PRESENT
            else SupportEvent.PROJECTION_OFF_NO_WRITES,
            when {
                sample.acks > start.acks -> SupportEvent.PROJECTION_OFF_VIDEO_ACK_PRESENT
                start.ackless || sample.ackless || start.acks == 0 -> SupportEvent.PROJECTION_OFF_VIDEO_ACK_UNAVAILABLE
                else -> SupportEvent.PROJECTION_OFF_NO_VIDEO_ACK
            },
        )
    }
}

internal fun describeDarkStream(start: ProjectionOffSample, end: ProjectionOffSample, ms: Long): String {
    if (end.generation != start.generation || ms <= 0 || end.encoded < start.encoded ||
        end.writes < start.writes || end.acks < start.acks) return "Luồng hình đã thay đổi"
    val frames = end.encoded - start.encoded
    val ack = if (end.ackless) "không dùng ACK" else "${end.acks - start.acks} ACK"
    return "Toàn màn hình xe · $frames khung (${frames * 1000 / ms} fps) · ${end.writes - start.writes} lượt gửi · $ack"
}
