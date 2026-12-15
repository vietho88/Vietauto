package net.prototux.aare.workspace

/** Independent preference keys: saving one snapshot never writes the live layout or the other preset. */
internal enum class WorkspacePreset(val key: String) {
    COMMUTE("vf6_workspace_preset_v1_commute"),
    TRIP("vf6_workspace_preset_v1_trip");

    companion object {
        fun read(json: String?): WorkspaceConfig? =
            WorkspaceConfig.parse(json).takeIf { it.packages.take(it.panes).any { pkg -> pkg != null } }
    }
}

/** Only the visible layout belongs to this snapshot. Other layouts' dividers and hidden
 * packages are workspace history, not part of a preset. */
internal fun WorkspaceConfig.snapshot(): WorkspaceConfig {
    val c = normalized()
    return c.copy(
        packages = List(4) { if (it < c.panes) c.packages[it] else null },
        splitWeights = c.splitWeights.filterKeys { it.startsWith("${c.panes}:${c.effectiveLayout}:") },
    )
}

internal fun WorkspaceConfig.available(allowed: Set<String>, installed: Set<String>): Boolean {
    val visible = packages.take(panes).filterNotNull()
    return visible.isNotEmpty() && visible.all { it == WorkspaceConfig.DASHBOARD || (it in allowed && it in installed) }
}

/** A dock tap is a transaction: render a preview, but persist only after all the
 * requested displays report STARTED. Dropping it restores the last saved workspace. */
internal class WorkspacePresetChange(
    val before: WorkspaceConfig,
    snapshot: WorkspaceConfig,
) {
    val after: WorkspaceConfig
    private val waiting = mutableSetOf<String>()

    init {
        val target = snapshot.snapshot()
        var result = before.copy(panes = target.panes, ratio = target.ratio, layout = target.layout).resetSizes()
        for (slot in 0 until target.panes) result = result.select(slot, target.packages[slot])
        after = result.copy(splitWeights = target.splitWeights + result.splitWeights).normalized()
        after.packages.take(after.panes).filterNotNull().filterTo(waiting) { it != WorkspaceConfig.DASHBOARD }
    }

    fun valid(active: WorkspacePresetChange?, current: WorkspaceConfig, canEdit: Boolean,
              allowed: Set<String>, installed: Set<String>) =
        active === this && current == before && canEdit && after.available(allowed, installed)

    fun started(pkg: String) { waiting.remove(pkg) }
    val ready get() = waiting.isEmpty()

    /** Move existing sibling displays with their apps and reuse each spare identity only once. */
    fun paneKeys(keys: List<String>): List<String> {
        val mapped = after.packages.map { pkg -> if (pkg == null) null else keys.getOrNull(before.packages.indexOf(pkg)) }
        val spare = keys.filterNot { it in mapped }.iterator()
        return mapped.map { it ?: spare.next() }
    }
}
