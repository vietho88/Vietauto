package net.prototux.aare.workspace

import android.content.Intent
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.prototux.aare.R
import net.prototux.aare.privileged.Privileged
import net.prototux.aare.privileged.PrivilegedState
import net.prototux.aare.service.ProjectionService
import net.prototux.aare.ui.rememberPrivileged
import rikka.shizuku.Shizuku

internal fun workspaceHelperStatus(enabled: Boolean, state: PrivilegedState): WorkspaceHelperStatus =
    WorkspaceRecoveryPolicy.helper(enabled, state.sdk >= Build.VERSION_CODES.S,
        state.appLauncher, state.shizukuRunning, state.shizukuNeedsPermission)

@StringRes
private fun helperHint(status: WorkspaceHelperStatus): Int = when (status) {
    WorkspaceHelperStatus.READY -> R.string.workspace_recovery_app_failed
    WorkspaceHelperStatus.DISABLED -> R.string.workspace_recovery_apps_disabled
    WorkspaceHelperStatus.UNSUPPORTED -> R.string.workspace_recovery_android_version
    WorkspaceHelperStatus.START_SHIZUKU -> R.string.workspace_recovery_start_shizuku
    WorkspaceHelperStatus.ALLOW_SHIZUKU -> R.string.workspace_recovery_allow_shizuku
    WorkspaceHelperStatus.CHECK_SHIZUKU -> R.string.workspace_recovery_check_shizuku
}

/** Only appearing in an affected pane. No launch of phone Settings from the vehicle. */
@Composable
internal fun WorkspacePaneRecovery(status: WorkspaceHelperStatus, modifier: Modifier) {
    Column(
        modifier.background(MaterialTheme.colorScheme.surfaceContainer).padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(helperHint(status)), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
    }
}

/** Render from the phone activity only. External activity and permission launches are explicit taps. */
@Composable
internal fun WorkspaceRecoveryOnPhone(
    state: ProjectionService.State,
    standaloneEnabled: Boolean,
    onConnectionSettings: () -> Unit,
) {
    val context = LocalContext.current
    val helper = workspaceHelperStatus(standaloneEnabled, rememberPrivileged(context))
    val surface = WorkspaceRecoveryPolicy.phoneSurface(state.connected, state.lastError != null && state.pendingTrust == null, state.headUnit.isNotBlank(), helper)
    if (surface == WorkspaceRecoverySurface.NONE) return
    var actionFailed by remember(helper, surface) { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (surface == WorkspaceRecoverySurface.CAR_LINK) {
            Text(stringResource(R.string.workspace_recovery_link_title), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(R.string.workspace_recovery_link_detail), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onConnectionSettings) { Text(stringResource(R.string.workspace_recovery_connection_settings)) }
        } else {
            Text(stringResource(R.string.workspace_recovery_car_connected), style = MaterialTheme.typography.titleMedium)
            Text(stringResource(helperHint(helper)), style = MaterialTheme.typography.bodyMedium)
            if (helper != WorkspaceHelperStatus.UNSUPPORTED) {
                Text(stringResource(R.string.workspace_recovery_return_after_setup), style = MaterialTheme.typography.bodySmall)
            }
            if (helper in listOf(WorkspaceHelperStatus.START_SHIZUKU, WorkspaceHelperStatus.CHECK_SHIZUKU,
                    WorkspaceHelperStatus.ALLOW_SHIZUKU)) {
                TextButton(onClick = {
                    actionFailed = runCatching {
                        val manager = context.packageManager
                        val launch = manager.getLaunchIntentForPackage(SHIZUKU_PACKAGE)
                            // Android package visibility can hide a query result without blocking an explicit launch.
                            ?: Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(SHIZUKU_PACKAGE)
                        context.startActivity(launch)
                    }.isFailure
                }) { Text(stringResource(R.string.workspace_recovery_open_shizuku)) }
            }
            if (helper == WorkspaceHelperStatus.ALLOW_SHIZUKU) {
                TextButton(onClick = {
                    actionFailed = runCatching {
                        if (Privileged.now(context).shizukuNeedsPermission) Shizuku.requestPermission(SHIZUKU_RECOVERY_REQUEST)
                    }.isFailure
                }) { Text(stringResource(R.string.workspace_recovery_request_permission)) }
            }
            if (helper == WorkspaceHelperStatus.START_SHIZUKU) {
                TextButton(onClick = {
                    actionFailed = runCatching { context.startActivity(Intent(AndroidSettings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)) }
                        .recoverCatching { context.startActivity(Intent(AndroidSettings.ACTION_SETTINGS)) }.isFailure
                }) { Text(stringResource(R.string.workspace_recovery_developer_settings)) }
            }
            if (actionFailed) Text(stringResource(R.string.workspace_recovery_action_failed),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

private const val SHIZUKU_PACKAGE = "moe.shizuku.privileged.api"
private const val SHIZUKU_RECOVERY_REQUEST = 0x5646
