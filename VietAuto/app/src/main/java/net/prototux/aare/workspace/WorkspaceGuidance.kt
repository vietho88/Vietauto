package net.prototux.aare.workspace

/** Only the current maneuver text. This model is never persisted or used to launch another app. */
internal data class WorkspaceGuidance(
    val distance: String?,
    val instruction: String?,
    val maneuver: Int? = null,
) {
    companion object {
        fun current(distance: String?, instruction: String?, maneuver: Int? = null): WorkspaceGuidance? {
            val d = distance?.trim()?.takeIf { it.isNotBlank() }
            val i = instruction?.trim()?.takeIf { it.isNotBlank() && it != d }
            return if (d == null && i == null) null else WorkspaceGuidance(d, i, maneuver)
        }
    }
}

/** Never mix one app's distance/arrow with another app's instruction. */
internal fun visibleWorkspaceGuidance(hosted: WorkspaceGuidance?, phone: WorkspaceGuidance?): WorkspaceGuidance? =
    hosted ?: phone
