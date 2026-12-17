package net.prototux.aare.adb

/** Separate pairing, authenticated connection and verified helpers: none implies the next. */
enum class AdbPhase { UNPAIRED, PAIRING, PAIRED, CONNECTING, CONNECTED }
enum class AdbHelper(val label: String) {
    LAUNCHER("Mở ứng dụng"), AUDIO("Âm thanh và micro"), SETUP("Cấp quyền"),
    WIFI("Wi-Fi xe"), BLUETOOTH("Bluetooth xe")
}

data class AdbBridgeState(
    val phase: AdbPhase = AdbPhase.UNPAIRED,
    val helpers: Set<AdbHelper> = emptySet(),
    val checked: Set<AdbHelper> = emptySet(),
) {
    fun canResume(saved: Boolean, paused: Boolean, wireless: Boolean, busy: Boolean) =
        saved && !paused && wireless && !busy && (phase == AdbPhase.PAIRED || phase == AdbPhase.UNPAIRED)

    val launcherReady get() = phase == AdbPhase.CONNECTED && AdbHelper.LAUNCHER in helpers
    val audioReady get() = phase == AdbPhase.CONNECTED && AdbHelper.AUDIO in helpers
    val setupReady get() = phase == AdbPhase.CONNECTED && AdbHelper.SETUP in helpers

    fun pairingStarted() = copy(phase = AdbPhase.PAIRING, helpers = emptySet(), checked = emptySet())
    fun pairingFinished(success: Boolean) = copy(phase = if (success) AdbPhase.PAIRED else AdbPhase.UNPAIRED, helpers = emptySet(), checked = emptySet())
    fun connecting() = if (phase == AdbPhase.PAIRED) copy(phase = AdbPhase.CONNECTING, helpers = emptySet(), checked = emptySet()) else this
    fun connected() = if (phase == AdbPhase.CONNECTING) copy(phase = AdbPhase.CONNECTED, helpers = emptySet(), checked = emptySet()) else this
    fun helperResult(helper: AdbHelper, ready: Boolean): AdbBridgeState {
        if (phase != AdbPhase.CONNECTED) return this
        return copy(checked = checked + helper, helpers = if (ready) helpers + helper else helpers - helper)
    }
    /** Losing the session invalidates every Binder, not the stored pairing identity. */
    fun disconnected() = copy(phase = if (phase == AdbPhase.UNPAIRED || phase == AdbPhase.PAIRING) AdbPhase.UNPAIRED else AdbPhase.PAIRED,
        helpers = emptySet(), checked = emptySet())
    fun forget() = AdbBridgeState()
}

/** Wireless-debugging ports are distinct; codes are never retained in state or logs. */
object AdbPairingInput {
    fun validPort(value: String): Boolean = value.toIntOrNull()?.let { it in 1..65535 } == true && value.all(Char::isDigit)
    fun validCode(value: String): Boolean = value.length == 6 && value.all { it in '0'..'9' }
}

/** One budget per outage, one optional wireless restart across all outages in a car session. */
internal data class CarReconnect(val failures: Int = 0, val restarted: Boolean = false) {
    val exhausted get() = failures >= MAX_ATTEMPTS
    val retryDelayMs get() = when (failures) {
        1 -> 2_000L
        2 -> 5_000L
        3 -> 12_000L
        else -> 0L
    }
    fun failed() = copy(failures = (failures + 1).coerceAtMost(MAX_ATTEMPTS))
    fun online() = if (failures == 0) this else copy(failures = 0)
    fun mayRestart(optedIn: Boolean, phase: AdbPhase, busy: Boolean) =
        failures == 1 && !restarted && optedIn && phase == AdbPhase.PAIRED && !busy

    companion object {
        const val MAX_ATTEMPTS = 4
    }
}

internal fun lostTransport(error: Exception): Boolean =
    error is java.io.IOException ||
        (error is IllegalStateException && error.message?.contains("connect() must be called first") == true)
