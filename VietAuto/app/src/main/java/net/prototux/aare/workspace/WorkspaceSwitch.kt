package net.prototux.aare.workspace

/**
 * One selection on the car. A new phone app is only a candidate until its display reports
 * STARTED. Object identity matters: a late result for A must not commit a later retry of A.
 */
internal class WorkspaceSwitch(val before: WorkspaceConfig, val slot: Int, val target: String?) {
    init { require(slot in 0 until before.panes) }

    val after = before.select(slot, target)
    private val other = target?.let { before.packages.take(before.panes).indexOf(it) } ?: -1
    val needsLaunch = target != null && target != WorkspaceConfig.DASHBOARD && other < 0

    /** A reordering of two visible panes moves their existing Compose keys, not their helpers. */
    fun paneKeys(keys: List<String>): List<String> {
        if (other < 0 || other == slot) return keys
        return keys.toMutableList().apply { this[other] = keys[slot]; this[slot] = keys[other] }
    }

    /** A pending pane must stay mounted under its replacement. No third app in another pane. */
    fun layers(index: Int): List<String?> {
        val original = before.packages[index]
        return if (needsLaunch && index == slot) listOf(original, target) else listOf(original)
    }

    fun valid(active: WorkspaceSwitch?, current: WorkspaceConfig, canEdit: Boolean): Boolean =
        active === this && current == before && canEdit

    fun commitIfReady(
        active: WorkspaceSwitch?,
        current: WorkspaceConfig,
        canEdit: Boolean,
        launched: Boolean,
    ): WorkspaceConfig? = after.takeIf { valid(active, current, canEdit) && (!needsLaunch || launched) }

    companion object {
        // Includes the app catalogue refresh and the helper's own 8 s bind timeout.
        const val TIMEOUT_MS = 12_000L
    }
}

/** A stale close action must never clear an app that has since replaced the displayed one. */
internal fun WorkspaceConfig.withoutSessions(expected: Map<Int, String>): WorkspaceConfig? {
    if (expected.isEmpty() || expected.any { (slot, pkg) -> slot !in 0 until panes || packages[slot] != pkg }) return null
    return copy(packages = packages.mapIndexed { index, pkg -> if (index in expected) null else pkg })
}
