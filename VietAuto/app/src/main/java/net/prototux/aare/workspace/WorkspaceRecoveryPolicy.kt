package net.prototux.aare.workspace

import net.prototux.aare.launch.LaunchPhase

internal enum class WorkspaceHelperStatus { READY, DISABLED, UNSUPPORTED, START_SHIZUKU, ALLOW_SHIZUKU, CHECK_SHIZUKU }
internal enum class WorkspaceRecoverySurface { NONE, CAR_LINK, PHONE_HELPER }

internal object WorkspaceRecoveryPolicy {
    /** Per mounted pane. Never interrupt a switch, a preset preview or a restricted surface. */
    fun retryDelayMs(phase: LaunchPhase?, attempts: Int, ready: Boolean, visible: Boolean,
        busy: Boolean): Long? {
        if (!ready || !visible || busy || (phase != LaunchPhase.DIED && phase != LaunchPhase.FAILED)) return null
        return when (attempts) {
            0 -> 2_000L
            1 -> 6_000L
            else -> null
        }
    }

    fun helper(enabled: Boolean, androidSupported: Boolean, launcherReady: Boolean,
        shizukuRunning: Boolean, shizukuNeedsPermission: Boolean): WorkspaceHelperStatus = when {
        !enabled -> WorkspaceHelperStatus.DISABLED
        launcherReady -> WorkspaceHelperStatus.READY // includes the existing root alternative
        !androidSupported -> WorkspaceHelperStatus.UNSUPPORTED
        !shizukuRunning -> WorkspaceHelperStatus.START_SHIZUKU
        shizukuNeedsPermission -> WorkspaceHelperStatus.ALLOW_SHIZUKU
        else -> WorkspaceHelperStatus.CHECK_SHIZUKU
    }

    fun phoneSurface(projecting: Boolean, failedLink: Boolean, hasHeadUnit: Boolean,
        helper: WorkspaceHelperStatus): WorkspaceRecoverySurface = when {
        !projecting && failedLink -> WorkspaceRecoverySurface.CAR_LINK
        projecting && hasHeadUnit && helper != WorkspaceHelperStatus.DISABLED && helper != WorkspaceHelperStatus.READY ->
            WorkspaceRecoverySurface.PHONE_HELPER
        else -> WorkspaceRecoverySurface.NONE
    }

    fun mountPhonePane(helper: WorkspaceHelperStatus, alreadyMounted: Boolean): Boolean =
        helper != WorkspaceHelperStatus.DISABLED && (alreadyMounted || helper == WorkspaceHelperStatus.READY)
}
