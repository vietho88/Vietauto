package net.prototux.aare.updates

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import net.prototux.aare.BuildConfig
import net.prototux.aare.R
import net.prototux.aare.Settings
import net.prototux.aare.UpdateChecker
import net.prototux.aare.service.ProjectionService

@Composable
fun GitHubUpdateScreen() {
    val context = LocalContext.current
    val contextResources = androidx.compose.ui.platform.LocalResources.current
    val settings = remember { Settings(context) }
    val available by UpdateChecker.available.collectAsState()
    val transfer by AppUpdateInstaller.state.collectAsState()
    val car by ProjectionService.state.collectAsState()
    var automatic by remember { mutableStateOf(settings.checkUpdates) }
    var checking by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    fun installAllowed() = Build.VERSION.SDK_INT < 26 || context.packageManager.canRequestPackageInstalls()
    var canInstall by remember { mutableStateOf(installAllowed()) }
    val lifecycle = LocalLifecycleOwner.current
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) canInstall = installAllowed() }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
        .padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.app_update_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.app_update_installed, BuildConfig.VERSION_NAME))
        TextButton(onClick = { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(GitHubRelease.PAGE))) }) {
            Text(GitHubRelease.REPOSITORY)
        }
        Row(Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.app_update_automatic), Modifier.weight(1f))
            Switch(automatic, onCheckedChange = {
                automatic = it; settings.checkUpdates = it
                UpdateChecker.refresh(context, force = it)
            })
        }
        Button(enabled = !checking, onClick = {
            checking = true; status = null
            UpdateChecker.checkNow(context) { result ->
                checking = false
                status = result.error ?: if (result.newer) contextResources.getString(R.string.app_update_found, result.version)
                    else contextResources.getString(R.string.app_update_latest)
            }
        }) { Text(stringResource(if (checking) R.string.app_update_checking else R.string.app_update_check)) }
        status?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        available?.release?.let { release ->
            Text(stringResource(R.string.app_update_found, release.version), style = MaterialTheme.typography.titleMedium)
            if (release.notes.isNotBlank()) Text(release.notes,
                Modifier.heightIn(max = 180.dp).verticalScroll(rememberScrollState()), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(R.string.app_update_size, "%.1f".format(release.size / 1048576.0)))
            if (car.connected) Text(stringResource(R.string.app_update_disconnect), color = MaterialTheme.colorScheme.error)
            if (transfer.downloading) {
                LinearProgressIndicator(progress = { if (transfer.total > 0) (transfer.bytes.toFloat() / transfer.total).coerceIn(0f, 1f) else 0f },
                    modifier = Modifier.fillMaxWidth())
                Text(stringResource(R.string.app_update_progress, if (transfer.total > 0) (100 * transfer.bytes / transfer.total).toInt() else 0))
            } else if (transfer.ready != null && transfer.release?.version == release.version) {
                if (!canInstall && Build.VERSION.SDK_INT >= 26) Button(enabled = !car.connected, onClick = {
                    context.startActivity(Intent(AndroidSettings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
                }) { Text(stringResource(R.string.app_update_allow_install)) }
                Button(enabled = canInstall && !car.connected, onClick = { AppUpdateInstaller.install(context) }) {
                    Text(stringResource(R.string.app_update_install))
                }
            } else Button(enabled = !car.connected, onClick = { AppUpdateInstaller.start(context, release) }) {
                Text(stringResource(R.string.app_update_download))
            }
        }
        transfer.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}
