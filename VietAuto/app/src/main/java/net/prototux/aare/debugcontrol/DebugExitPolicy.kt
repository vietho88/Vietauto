package net.prototux.aare.debugcontrol

data class DebugExitPolicy(val lastConnected: Boolean? = null, val deadline: Long = 0) {
    fun shouldRestore(connected: Boolean, enabled: Boolean) =
        enabled && connected && lastConnected != true

    fun update(connected: Boolean, enabled: Boolean, now: Long, delayMs: Long): DebugExitPolicy = when {
        connected || !enabled -> DebugExitPolicy(connected, 0)
        deadline > 0 -> copy(lastConnected = connected)
        lastConnected == true -> DebugExitPolicy(false, now + delayMs.coerceIn(30_000L, 300_000L))
        else -> DebugExitPolicy(false, 0)
    }

    fun due(now: Long, connected: Boolean, enabled: Boolean): Boolean = enabled && !connected && deadline > 0 && now >= deadline
}
